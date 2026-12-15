package com.pdffocus.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** AutoOrder geometry is entirely fictional: invented blocks, never real documents. */
class AutoOrderTest {
    private fun zone(id:Int,l:Float,t:Float,r:Float,b:Float,kind:Kind=Kind.TEXT)=Zone(id,Box(l,t,r,b),kind)

    @Test fun emptyPageProposesNothing(){
        assertEquals(emptyList<Int>(),AutoOrder.propose(emptyList()))
    }

    @Test fun singleColumnReadsTopDown(){
        val zones=listOf(zone(1,.08f,.05f,.92f,.07f),zone(2,.08f,.10f,.92f,.50f),zone(3,.08f,.55f,.92f,.90f))
        assertEquals(listOf(1,2,3),AutoOrder.propose(zones))
    }

    @Test fun wideShortTitleReadsBeforeItsThreeColumns(){
        // Fictional magazine: a wide short title above three tall columns.
        val zones=listOf(
            zone(1,.06f,.12f,.82f,.16f),              // title, short and spanning all columns
            zone(2,.06f,.20f,.33f,.60f),zone(3,.37f,.20f,.64f,.60f),zone(4,.68f,.20f,.95f,.60f),
            zone(5,.06f,.65f,.33f,.92f),zone(6,.37f,.65f,.64f,.92f),zone(7,.68f,.65f,.95f,.92f))
        assertEquals(listOf(1,2,5,3,6,4,7),AutoOrder.propose(zones))
    }

    @Test fun narrowColumnUnderWideTitleKeepsItsPlace(){
        // Fictional asymmetric layout: narrow left column, wide right column, wide short title on top.
        val zones=listOf(
            zone(1,.06f,.12f,.82f,.24f),              // two-line title, still short overall
            zone(2,.06f,.25f,.33f,.60f),zone(3,.37f,.25f,.93f,.60f),
            zone(4,.06f,.62f,.33f,.91f),zone(5,.37f,.62f,.93f,.91f))
        assertEquals(listOf(1,2,4,3,5),AutoOrder.propose(zones))
    }

    @Test fun titleBetweenSectionsSeparatesTheBands(){
        val zones=listOf(
            zone(1,.06f,.05f,.50f,.30f),zone(2,.54f,.05f,.95f,.30f),   // first band, two columns
            zone(3,.06f,.34f,.95f,.38f),                                // mid-page wide short title
            zone(4,.06f,.42f,.50f,.80f),zone(5,.54f,.42f,.95f,.80f))   // second band
        assertEquals(listOf(1,2,3,4,5),AutoOrder.propose(zones))
    }

    @Test fun shortFolioIsProposedNeverExcluded(){
        // A tiny page-number block at the bottom must stay in the proposal, attached to the nearest column.
        val zones=listOf(
            zone(1,.06f,.12f,.82f,.16f),
            zone(2,.06f,.20f,.50f,.80f),zone(3,.54f,.20f,.95f,.80f),
            zone(4,.48f,.95f,.55f,.97f))
        val proposal=AutoOrder.propose(zones)
        assertEquals(4,proposal.size)
        assertTrue(4 in proposal)
        assertEquals(listOf(1,2,3,4),proposal)
    }

    @Test fun labelStripsDoNotInterleaveColumns(){
        // Fictional magazine where detection split each column into a narrow full-height
        // label strip and stacked text chunks, with a left-aligned title that is not wide
        // enough to span the page. Chained overlap would glue title, strips and chunks of
        // two columns into one pseudo-column and interleave them; columns must stay contiguous.
        val zones=listOf(
            zone(1,.0573f,.1235f,.4078f,.1785f),                          // left-aligned title, 35% wide
            zone(2,.0557f,.1998f,.1284f,.9203f),zone(3,.1224f,.1998f,.3046f,.3457f),  // left strip + upper chunk
            zone(4,.3557f,.1998f,.4332f,.9203f),zone(5,.4272f,.1998f,.6093f,.3457f),  // centre strip + upper chunk
            zone(6,.6557f,.1998f,.7268f,.9203f),zone(7,.7264f,.1998f,.9117f,.9237f),  // right strip + text
            zone(8,.1176f,.3098f,.3078f,.8137f),zone(9,.4224f,.3098f,.6125f,.8137f),  // middle chunks
            zone(10,.1176f,.7778f,.3078f,.9237f),zone(11,.4224f,.7778f,.6125f,.9237f))// bottom chunks
        assertEquals(listOf(1,2,3,8,10,4,5,9,11,6,7),AutoOrder.propose(zones))
    }

    @Test fun twoByTwoNewspaperReadsLeftColumnFirst(){
        // Fictional two-page-column layout: title above two columns split mid-page.
        val zones=listOf(
            zone(1,.06f,.10f,.75f,.18f),
            zone(2,.06f,.22f,.47f,.55f),zone(3,.53f,.22f,.94f,.55f),
            zone(4,.06f,.60f,.47f,.93f),zone(5,.53f,.60f,.94f,.93f))
        assertEquals(listOf(1,2,4,3,5),AutoOrder.propose(zones))
    }

    @Test fun indentedFragmentReadsWithItsColumn(){
        // A short fragment flush left of its column's text must not become its own column.
        val zones=listOf(
            zone(1,.06f,.10f,.70f,.16f),
            zone(2,.06f,.20f,.15f,.45f),zone(3,.16f,.20f,.33f,.90f),
            zone(4,.40f,.20f,.67f,.90f))
        val proposal=AutoOrder.propose(zones)
        assertEquals(listOf(1,2,3,4),proposal)
    }

    @Test fun continuousColumnsWithGapsReadContiguously(){
        // Fictional continuous prose: columns of uneven height, a mid-column paragraph gap
        // that splits the centre column into stacked pieces, and a one-line fragment at the
        // left column's right edge. No piece may be pulled into a neighbouring column.
        val zones=listOf(
            zone(1,.0573f,.1235f,.4078f,.1785f),                          // left-aligned title, 35% wide
            zone(2,.0557f,.1770f,.3141f,.7621f),                          // left column, tall
            zone(3,.3557f,.1998f,.6355f,.5993f),                          // centre column, upper piece
            zone(4,.6557f,.1998f,.9355f,.9237f),                          // right column, full height
            zone(5,.2764f,.3805f,.3355f,.4018f),                          // one-line fragment at the left column's edge
            zone(6,.3557f,.5978f,.5911f,.7262f),zone(7,.3557f,.7217f,.6355f,.9203f),  // centre column, lower pieces
            zone(8,.0557f,.7576f,.3355f,.9237f))                          // left column, lower piece
        assertEquals(listOf(1,2,5,8,3,6,7,4),AutoOrder.propose(zones))
    }

    @Test fun columnSplitIntoShortPiecesStillReadsContiguously(){
        // A column whose blocks are all short must still form its own column: attaching its
        // pieces to the nearest anchored column would interleave the page.
        val zones=listOf(
            zone(1,.06f,.10f,.33f,.50f),                                  // left column, one tall block
            zone(2,.37f,.10f,.64f,.28f),zone(3,.37f,.30f,.64f,.48f),      // centre column, four
            zone(4,.37f,.50f,.64f,.68f),zone(5,.37f,.70f,.64f,.93f),      // stacked short pieces
            zone(6,.68f,.10f,.95f,.93f))                                  // right column, full height
        assertEquals(listOf(1,2,3,4,5,6),AutoOrder.propose(zones))
    }

    @Test fun imageStaysWithItsColumn(){
        val zones=listOf(
            zone(1,.06f,.12f,.82f,.16f),
            zone(2,.06f,.20f,.50f,.45f),zone(3,.06f,.47f,.50f,.75f,Kind.IMAGE),zone(4,.54f,.20f,.95f,.75f))
        assertEquals(listOf(1,2,3,4),AutoOrder.propose(zones))
    }
    @Test fun partialWidthHeadlinesStartANewArticleRowWithoutInterruptingPreviousColumns(){
        // Fictional newspaper: opening story across five columns, then two separate articles.
        val zones=listOf(
            zone(1,.07f,.12f,.93f,.19f),
            zone(2,.07f,.20f,.22f,.45f),zone(3,.25f,.20f,.40f,.45f),zone(4,.43f,.20f,.58f,.45f),
            zone(5,.61f,.20f,.76f,.45f),zone(6,.79f,.20f,.94f,.45f),
            zone(7,.07f,.47f,.58f,.52f),zone(8,.61f,.475f,.94f,.53f),
            zone(9,.07f,.53f,.22f,.88f),zone(10,.25f,.53f,.40f,.88f),zone(11,.43f,.53f,.58f,.88f),
            zone(12,.61f,.54f,.76f,.88f),zone(13,.79f,.54f,.94f,.88f))
        assertEquals(listOf(1,2,3,4,5,6,7,9,10,11,8,12,13),PageReadingOrder.propose(zones,PageMode.JOURNAL))
    }

    @Test fun articlePhotoAndTitleDoNotCollapseColumnsBelowThem(){
        // Fictional feature with a lead photo, three fragmented text columns and a sidebar.
        val zones=listOf(
            zone(1,.06f,.15f,.56f,.20f),zone(2,.06f,.204f,.56f,.41f,Kind.IMAGE),
            zone(3,.06f,.41f,.22f,.55f),zone(4,.06f,.57f,.22f,.72f),zone(5,.06f,.74f,.22f,.88f),
            zone(6,.215f,.42f,.39f,.59f),zone(7,.22f,.60f,.39f,.88f),
            zone(8,.389f,.42f,.56f,.70f),zone(9,.39f,.71f,.56f,.89f),
            zone(10,.60f,.14f,.93f,.20f),zone(11,.60f,.21f,.93f,.86f))
        assertEquals((1..11).toList(),PageReadingOrder.propose(zones,PageMode.JOURNAL))
    }
    @Test fun captionTouchingItsPhotoDoesNotPullTheProseOutOfOrder(){
        val zones=listOf(
            zone(1,.08f,.12f,.57f,.18f),zone(2,.08f,.18f,.57f,.45f,Kind.IMAGE),
            zone(3,.08f,.438f,.23f,.56f),zone(4,.08f,.57f,.23f,.76f),
            zone(5,.235f,.46f,.39f,.61f),zone(6,.235f,.615f,.39f,.76f),
            zone(7,.394f,.46f,.57f,.65f),zone(8,.398f,.66f,.57f,.76f),
            zone(9,.08f,.79f,.57f,.90f,Kind.IMAGE),zone(10,.37f,.80f,.55f,.86f),
            zone(11,.62f,.13f,.92f,.21f),zone(12,.62f,.22f,.92f,.91f))
        val shuffled = zones.shuffled(java.util.Random(42))
        assertEquals((1..12).toList(), PageReadingOrder.propose(shuffled,PageMode.JOURNAL))
        assertEquals((1..12).toList(), PageReadingOrder.propose(shuffled,PageMode.AUTO))
    }
    @Test fun autoKeepsTheLeftArticleTogetherBetweenTheMastheadAndTheFooter(){
        val zones=listOf(
            zone(1,.07f,.09f,.74f,.17f),zone(2,.07f,.18f,.63f,.22f),
            zone(3,.07f,.22f,.42f,.46f),zone(4,.07f,.47f,.41f,.54f),zone(5,.07f,.56f,.43f,.65f),
            zone(6,.52f,.25f,.88f,.38f),zone(7,.52f,.40f,.85f,.48f),zone(8,.52f,.51f,.89f,.70f),
            zone(9,.09f,.84f,.75f,.88f),zone(10,.09f,.874f,.48f,.93f))
        assertEquals((1..10).toList(), PageReadingOrder.propose(zones,PageMode.AUTO))
    }
}
