package com.pdffocus.reader

import org.junit.Assert.*
import org.junit.Test

class JournalTextBlocksTest {
    private fun block(id:Int,l:Float,t:Float,r:Float,b:Float)=Zone(id,Box(l,t,r,b),Kind.TEXT)

    @Test fun skipsFoliosAndRunningLabelsButKeepsWideHeadingsAndBottomBody(){
        val folio=block(1,.94f,.018f,.98f,.035f)
        val footer=block(2,.41f,.953f,.60f,.974f)
        val headline=block(3,.09f,.041f,.82f,.069f)
        val body=block(4,.10f,.88f,.31f,.957f)
        val narrow=block(5,.80f,.44f,.86f,.46f)
        val lines=listOf(folio to "12",footer to "Notre bulletin local",headline to "Un grand titre de journal",body to "Un dernier paragraphe").map{JournalTextBlocks.Line(it.first.box,it.second)}
        val manual=folio.copy(id=6,manual=true)
        val result=JournalTextBlocks.refine(listOf(folio,footer,headline,body,narrow,manual),lines)
        assertEquals(listOf(headline,body,manual),result)
    }
    @Test fun joinsNearbyFragmentsWithoutCrossingGuttersOrConsumingAPhoto(){
        val fragment1=block(1,.10f,.30f,.152f,.322f)
        val fragment2=block(2,.158f,.300f,.228f,.322f)
        val sameColumn=block(3,.10f,.327f,.253f,.345f)
        val nextColumn=block(4,.28f,.30f,.44f,.43f)
        val photo=Zone(5,Box(.08f,.275f,.26f,.322f),Kind.IMAGE)
        val result=JournalTextBlocks.refine(listOf(fragment1,fragment2,sameColumn,nextColumn,photo),emptyList())
        assertEquals(3,result.size)
        assertEquals(fragment1.box.union(fragment2.box).union(sameColumn.box),result.first().box)
        assertTrue(result.contains(nextColumn));assertTrue(result.contains(photo))
    }
    @Test fun trimsTopAndBottomOnlyAtALineSafeCut(){
        val upper=block(1,.10f,.20f,.37f,.51f)
        val lower=block(2,.12f,.46f,.39f,.68f)
        val photo=Zone(3,Box(.08f,.32f,.32f,.59f),Kind.IMAGE)
        val line=JournalTextBlocks.Line(Box(.13f,.47f,.30f,.48f),"Un texte à préserver")
        val fixed=JournalTextBlocks.alignVertical(listOf(upper,lower,photo),listOf(line)){_,_,_,_->.49f}
        assertEquals(listOf(upper.copy(box=upper.box.copy(bottom=.49f)),lower.copy(box=lower.box.copy(top=.49f)),photo),fixed)
        assertEquals(0f,fixed[0].box.intersect(fixed[1].box),.00001f)
        val unsafe=JournalTextBlocks.alignVertical(listOf(upper,lower),listOf(line)){_,_,_,_->.475f}
        assertEquals(listOf(upper,lower),unsafe)
        val side=JournalTextBlocks.Line(Box(.101f,.495f,.115f,.504f),"abc")
        val losesSide=JournalTextBlocks.alignVertical(listOf(upper,lower),listOf(side)){_,_,_,_->.49f}
        assertEquals(listOf(upper,lower),losesSide)
        assertEquals(listOf(upper,lower),JournalTextBlocks.alignVertical(listOf(upper,lower),emptyList()){_,_,_,_->null})
    }
    @Test fun adjacentColumnsAndManualFramesAreNotCropped(){
        val a=block(1,.04f,.30f,.31f,.52f)
        val b=block(2,.28f,.36f,.55f,.61f)
        val manual=block(3,.05f,.40f,.32f,.70f).copy(manual=true)
        val input=listOf(a,b,manual)
        assertEquals(input,JournalTextBlocks.alignVertical(input,emptyList()){_,_,_,_->.45f})
    }
}
