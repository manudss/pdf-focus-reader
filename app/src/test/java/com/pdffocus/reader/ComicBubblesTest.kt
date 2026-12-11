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
    @Test fun bubbleEnlargesToWidthUnlessItMustFitHeight(){
        val (w,h)=ComicBubbles.fitted(Box(0f,0f,.5f,.5f),600,300,320f,620f)
        assertEquals(320f,w,.001f);assertEquals(160f,h,.001f)
        val (narrow,tall)=ComicBubbles.fitted(Box(0f,0f,.25f,1f),400,500,320f,600f)
        assertEquals(120f,narrow,.001f);assertEquals(600f,tall,.001f)
    }
}
