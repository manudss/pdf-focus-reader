package com.pdffocus.reader

import kotlin.math.*

/** The reading fallback is still comic art. Do not require a successfully framed panel. */
internal fun bubbleRegions(mode:PageMode,zones:List<Zone>):List<Box> = when(mode){
    PageMode.COMIC,PageMode.MANGA->zones.filter{it.kind==Kind.IMAGE}.map{it.box}
    PageMode.AUTO->if(zones.any{it.panel||it.complement})zones.filter{it.kind==Kind.IMAGE&&(it.panel||it.complement)}.map{it.box}else emptyList()
    else->emptyList()
}

/** Local OCR confirms text; enclosed light regions separate neighbouring bubbles. */
internal object ComicBubbles {
    data class Mark(val box:Box)
    private data class Region(val id:Int,val left:Int,val top:Int,val right:Int,val bottom:Int,val area:Int)

    private data class LightRegions(val labels:IntArray,val regions:List<Region>)
    private fun lightRegions(pixels:IntArray,w:Int,h:Int,cancelled:()->Boolean):LightRegions?{
        val labels=IntArray(pixels.size)
        val queue=IntArray(pixels.size)
        val regions=mutableListOf<Region>()
        fun light(p:Int):Boolean{
            val min=minOf(p and 255,(p shr 8)and 255,(p shr 16)and 255)
            val max=maxOf(p and 255,(p shr 8)and 255,(p shr 16)and 255)
            return min>=222&&max-min<=34
        }
        for(index in pixels.indices){
            if(index%w==0&&cancelled())return null
            if(labels[index]!=0||!light(pixels[index]))continue
            val id=regions.size+1;var read=0;var count=1
            queue[0]=index;labels[index]=id
            var left=w;var top=h;var right=0;var bottom=0
            fun add(i:Int){if(labels[i]==0&&light(pixels[i])){labels[i]=id;queue[count++]=i}}
            while(read<count){
                if(read%4096==0&&cancelled())return null
                val i=queue[read++];val x=i%w;val y=i/w
                left=min(left,x);right=max(right,x+1);top=min(top,y);bottom=max(bottom,y+1)
                if(x>0)add(i-1);if(x+1<w)add(i+1);if(y>0)add(i-w);if(y+1<h)add(i+w)
            }
            regions+=Region(id,left,top,right,bottom,count)
        }
        return LightRegions(labels,regions)
    }

    internal fun captionCandidates(pixels:IntArray,w:Int,h:Int,panels:List<Box>,known:List<Mark>,cancelled:()->Boolean):List<Box>{
        if(w<4||h<4||panels.isEmpty()||cancelled())return emptyList()
        val (labels,regions)=lightRegions(pixels,w,h,cancelled)?:return emptyList()
        val out=mutableListOf<Box>()
        for(r in regions){
            if(cancelled())return emptyList()
            if(r.left==0||r.top==0||r.right==w||r.bottom==h)continue
            val b=Box(r.left.toFloat()/w,r.top.toFloat()/h,r.right.toFloat()/w,r.bottom.toFloat()/h)
            if(b.width !in .045f.. .40f||b.height !in .016f.. .22f||b.area>.055f)continue
            if(r.area<.55f*(r.right-r.left)*(r.bottom-r.top)||panels.none{it.intersect(b)>=.65f*b.area})continue
            if(known.any{it.box.intersect(b)>.5f*min(it.box.area,b.area)})continue
            // Count short dark runs inside the light wall, excluding its borders and tails.
            val dx=max(2,(r.right-r.left)/10);val dy=max(2,(r.bottom-r.top)/8)
            var rows=0
            for(y in r.top+dy until r.bottom-dy step 2){
                var x=r.left+dx;var runs=0
                while(x<r.right-dx){
                    val start=x
                    while(x<r.right-dx&&labels[y*w+x]!=r.id)x++
                    val len=x-start
                    if(len in 1..max(2,(r.right-r.left)/12)&&start>r.left+dx&&x<r.right-dx){
                        val c=pixels[y*w+(x+start)/2];if(minOf(c and 255,(c shr 8)and 255,(c shr 16)and 255)<145)runs++
                    }
                    x++
                }
                if(runs>=3)rows++
            }
            if(rows>=2)out+=b
        }
        return out.sortedByDescending{it.area}.take(12)
    }

    fun detect(pixels:IntArray,w:Int,h:Int,panels:List<Box>,words:List<OcrWord>,cancelled:()->Boolean={false}):List<Mark>{
        if(w<4||h<4||panels.isEmpty()||words.isEmpty())return emptyList()
        val (labels,regions)=lightRegions(pixels,w,h,cancelled)?:return emptyList()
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
        val marks=wordsByRegion.mapNotNull{(id,text)->
            val r=regions[id-1];val b=Box(r.left.toFloat()/w,r.top.toFloat()/h,r.right.toFloat()/w,r.bottom.toFloat()/h)
            if(r.left==0||r.top==0||r.right==w||r.bottom==h||b.width<.035f||b.height<.012f)return@mapNotNull null
            if(r.area<.38f*(r.right-r.left)*(r.bottom-r.top))return@mapNotNull null
            val panel=panels.maxByOrNull{it.intersect(b)}?:return@mapNotNull null
            if(panel.intersect(b)<b.area*.70f||b.area>panel.area*.74f)return@mapNotNull null
            if(text.sumOf{it.text.count(Char::isLetterOrDigit)}<3)return@mapNotNull null
            val padded=b.pad((min(b.width,b.height)*.05f).coerceIn(.002f,.008f))
            Mark(padded)
        }
        if(cancelled())return emptyList()
        return (marks+textMarks(words,panels,marks)).sortedWith(compareBy<Mark>{it.box.top}.thenBy{it.box.left})
    }

    /** Words outside every enclosed region still form a mark when they line up as comic text:
     *  an open caption, a broken contour or text drawn straight on the art keeps its own
     *  dashed marker, centred on the words instead of a contour that was never found. */
    private data class Cluster(var box:Box,var lineHeight:Float,var lines:Int,val words:MutableList<OcrWord>)

    private fun textMarks(words:List<OcrWord>,panels:List<Box>,contourMarks:List<Mark>):List<Mark>{
        val spare=words.filter{w->
            w.confidence>=30f&&w.text.count{it.isLetterOrDigit()}>=2&&
                contourMarks.none{it.box.intersect(w.box)>w.box.area*.35f}
        }
        if(spare.isEmpty())return emptyList()
        val lines=mutableListOf<Cluster>()
        for(word in spare.sortedWith(compareBy({(it.box.top+it.box.bottom)/2},{it.box.left}))){
            var target:Cluster?=null;var best=0f
            for(line in lines){
                val overlap=min(line.box.bottom,word.box.bottom)-max(line.box.top,word.box.top)
                val gap=max(word.box.left-line.box.right,line.box.left-word.box.right)
                if(overlap>=min(line.box.height,word.box.height)*.45f&&overlap>best&&gap<=max(line.lineHeight,word.box.height)*2.5f){target=line;best=overlap}
            }
            if(target==null)lines+=Cluster(word.box,word.box.height,1,mutableListOf(word))
            else{target.words+=word;target.box=target.box.union(word.box);target.lineHeight=max(target.lineHeight,word.box.height)}
        }
        val groups=mutableListOf<Cluster>()
        for(line in lines.sortedBy{it.box.top}){
            var target:Cluster?=null
            for(group in groups){
                val gap=line.box.top-group.box.bottom
                val side=min(group.box.right,line.box.right)-max(group.box.left,line.box.left)
                val centred=abs((group.box.left+group.box.right)-(line.box.left+line.box.right))<=max(group.box.width,line.box.width)*.4f
                if(gap>=-group.lineHeight*.5f&&gap<=group.lineHeight*1.15f&&(side>=min(group.box.width,line.box.width)*.3f||centred)){target=group;break}
            }
            if(target==null)groups+=Cluster(line.box,line.lineHeight,line.lines,line.words)
            else{target.words+=line.words;target.box=target.box.union(line.box);target.lineHeight=max(target.lineHeight,line.lineHeight);target.lines+=line.lines}
        }
        val out=mutableListOf<Mark>()
        for(group in groups){
            if(group.words.sumOf{it.text.count(Char::isLetterOrDigit)}<4)continue
            val b=group.box
            val mark=Box(b.left-group.lineHeight*.75f,b.top-group.lineHeight*.55f,b.right+group.lineHeight*.75f,b.bottom+group.lineHeight*.55f).clamp()
            if(mark.width<.02f||mark.height<.012f)continue
            val panel=panels.maxByOrNull{it.intersect(mark)}?:continue
            if(panel.intersect(mark)<mark.area*.55f||mark.area>panel.area*.6f)continue
            if(contourMarks.any{it.box.intersect(mark)>mark.area*.5f}||out.any{it.box.intersect(mark)>mark.area*.5f})continue
            out+=Mark(mark)
        }
        return out
    }
}
