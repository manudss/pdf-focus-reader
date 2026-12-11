package com.pdffocus.reader

import org.junit.Assert.*
import org.junit.Test

class ComicBubblesTest {
    private val w=300;private val h=200
    private val dark=0xff397287.toInt()
    private fun box(l:Int,t:Int,r:Int,b:Int)=Box(l.toFloat()/w,t.toFloat()/h,r.toFloat()/w,b.toFloat()/h)
    private fun fill(p:IntArray,b:Box,color:Int){
        for(y in kotlin.math.round(b.top*h).toInt() until kotlin.math.round(b.bottom*h).toInt())
            for(x in kotlin.math.round(b.left*w).toInt() until kotlin.math.round(b.right*w).toInt())p[y*w+x]=color
    }
    @Test fun separateTextRegionsAndIgnoreBlankArtAndPaper(){
        val p=IntArray(w*h){dark}
        val a=box(35,25,119,74);val second=box(125,28,199,78);val blank=box(220,24,266,77)
        for(b in listOf(a,second,blank,box(0,110,w,h)))fill(p,b,-1)
        val words=listOf(OcrWord("bonjour",box(47,41,106,57),a),OcrWord("ici",box(142,42,170,56),second),OcrWord("folio",box(150,147,185,167),box(140,142,190,173)))
        val detected=ComicBubbles.detect(p,w,h,listOf(box(15,15,290,105)),words)
        assertEquals(2,detected.size)
        assertTrue(detected.all{it.box.right<blank.left})
        assertTrue(detected[0].box.right<detected[1].box.left)
        assertTrue(ComicBubbles.detect(p,w,h,listOf(box(15,15,290,105)),words){true}.isEmpty())
    }
    @Test fun textWithoutClosedContourIsMarkedAndCentred(){
        val p=IntArray(w*h){dark}
        val panel=box(8,8,292,192)
        val line1=box(60,40,150,54);val line2=box(64,58,146,72)
        val words=listOf(
            OcrWord("IL",box(60,40,76,54),line1),OcrWord("FAUT",box(80,40,110,54),line1),OcrWord("PARTIR",box(114,40,150,54),line1),
            OcrWord("MAINTENANT",line2,line2))
        val detected=ComicBubbles.detect(p,w,h,listOf(panel),words)
        assertEquals(1,detected.size)
        val mark=detected.single().box
        assertTrue(mark.left<line1.left&&mark.right>line1.right&&mark.top<line1.top&&mark.bottom>line2.bottom)
        assertEquals((line1.left+line1.right)/2,(mark.left+mark.right)/2,.02f)
        assertEquals((line1.top+line2.bottom)/2,(mark.top+mark.bottom)/2,.02f)
        assertTrue(panel.contains((mark.left+mark.right)/2,(mark.top+mark.bottom)/2))
    }
    @Test fun isolatedTinyOrCoveredTextGetsNoExtraMark(){
        val p=IntArray(w*h){dark}
        val a=box(35,25,119,74);fill(p,a,-1)
        val words=listOf(
            OcrWord("bonjour",box(47,41,106,57),a),
            OcrWord("III",box(140,120,158,132),box(140,120,158,132)),
            OcrWord("oui",box(160,150,178,162),box(160,150,178,162)))
        val detected=ComicBubbles.detect(p,w,h,listOf(box(15,15,110,105),box(120,110,290,195)),words)
        assertEquals("Covered words add nothing and a lone 3-letter fragment is not a caption",1,detected.size)
        assertTrue(detected.single().box.contains(.25f,.24f))
    }
}
