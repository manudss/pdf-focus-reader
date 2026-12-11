package com.pdffocus.reader

import kotlin.math.*

/** Local OCR confirms text; enclosed light regions separate neighbouring bubbles. */
internal object ComicBubbles {
    data class Mark(val box:Box)
    private data class Region(val id:Int,val left:Int,val top:Int,val right:Int,val bottom:Int,val area:Int)

    fun detect(pixels:IntArray,w:Int,h:Int,panels:List<Box>,words:List<OcrWord>,cancelled:()->Boolean={false}):List<Mark>{
        if(w<4||h<4||panels.isEmpty()||words.isEmpty())return emptyList()
        val labels=IntArray(pixels.size)
        val queue=IntArray(pixels.size)
        val regions=mutableListOf<Region>()
        fun light(p:Int):Boolean{
            val min=minOf(p and 255,(p shr 8)and 255,(p shr 16)and 255)
            val max=maxOf(p and 255,(p shr 8)and 255,(p shr 16)and 255)
            return min>=222&&max-min<=34
        }
        for(index in pixels.indices){
            if(index%w==0&&cancelled())return emptyList()
            if(labels[index]!=0||!light(pixels[index]))continue
            val id=regions.size+1;var read=0;var count=1
            queue[0]=index;labels[index]=id
            var left=w;var top=h;var right=0;var bottom=0
            fun add(i:Int){if(labels[i]==0&&light(pixels[i])){labels[i]=id;queue[count++]=i}}
            while(read<count){
                if(read%4096==0&&cancelled())return emptyList()
                val i=queue[read++];val x=i%w;val y=i/w
                left=min(left,x);right=max(right,x+1);top=min(top,y);bottom=max(bottom,y+1)
                if(x>0)add(i-1);if(x+1<w)add(i+1);if(y>0)add(i-w);if(y+1<h)add(i+w)
            }
            regions+=Region(id,left,top,right,bottom,count)
        }
        // Small detached white letter counters do not qualify. Require an enclosed region that
        // fits its panel and OCR evidence spatially inside it, not merely a light patch of art.
        val wordsByRegion=mutableMapOf<Int,MutableList<OcrWord>>()
        for(word in words){
            if(word.confidence<30f||word.text.count{it.isLetterOrDigit()}<2)continue
            val b=word.box;val l=floor(b.left*w).toInt().coerceIn(0,w-1);val r=ceil(b.right*w).toInt().coerceIn(l+1,w)
            val t=floor(b.top*h).toInt().coerceIn(0,h-1);val d=ceil(b.bottom*h).toInt().coerceIn(t+1,h)
            val votes=mutableMapOf<Int,Int>()
            for(y in t until d step max(1,(d-t)/9))for(x in l until r step max(1,(r-l)/16)){
                val k=labels[y*w+x];if(k>0)votes[k]=(votes[k]?:0)+1
            }
            val id=votes.maxByOrNull{it.value}?.key?:continue
            wordsByRegion.getOrPut(id){mutableListOf()}+=word
        }
        return wordsByRegion.mapNotNull{(id,text)->
            val r=regions[id-1];val b=Box(r.left.toFloat()/w,r.top.toFloat()/h,r.right.toFloat()/w,r.bottom.toFloat()/h)
            if(r.left==0||r.top==0||r.right==w||r.bottom==h||b.width<.035f||b.height<.018f)return@mapNotNull null
            if(r.area<.38f*(r.right-r.left)*(r.bottom-r.top))return@mapNotNull null
            val panel=panels.maxByOrNull{it.intersect(b)}?:return@mapNotNull null
            if(panel.intersect(b)<b.area*.70f||b.area>panel.area*.74f)return@mapNotNull null
            if(text.sumOf{it.text.count(Char::isLetterOrDigit)}<3)return@mapNotNull null
            val padded=b.pad((min(b.width,b.height)*.05f).coerceIn(.002f,.008f))
            Mark(padded)
        }.sortedWith(compareBy<Mark>{it.box.top}.thenBy{it.box.left})
    }

    /** Full width for ordinary bubbles; an unusually tall one fits wholly on screen. */
    fun fitted(source:Box,pw:Int,ph:Int,availableWidth:Float,availableHeight:Float):Pair<Float,Float>{
        val w=source.width*pw;val h=source.height*ph
        val scale=min(availableWidth/w,availableHeight/h)
        return w*scale to h*scale
    }
}
