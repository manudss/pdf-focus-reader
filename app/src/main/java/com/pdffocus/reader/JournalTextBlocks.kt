package com.pdffocus.reader

import kotlin.math.*

/** Refine new automatic newspaper detections without altering photos or handmade frames. */
internal object JournalTextBlocks {
    internal data class Line(val box: Box, val text: String)

    private fun horizontal(a: Box, b: Box) = max(0f, min(a.right,b.right)-max(a.left,b.left))
    private fun vertical(a: Box, b: Box) = max(0f, min(a.bottom,b.bottom)-max(a.top,b.top))
    private fun Box.cx() = (left+right)/2f
    private fun Box.cy() = (top+bottom)/2f
    private fun text(z: Zone) = z.kind==Kind.TEXT && !z.manual && !z.panel && !z.complement
    private fun tiny(b: Box) = b.width<.045f || (b.height<.032f && b.width<.125f)
    private fun edge(b: Box) = b.bottom<=.080f || b.top>=.938f

    // Edge restrictions are intentionally tighter for actual content than for a plain folio.
    // A wide headline near the top and a real paragraph near the bottom stay selectable.
    private fun margin(z: Zone, lines: List<Line>): Boolean {
        val b=z.box
        if(!edge(b))return false
        val own=lines.filter { b.contains(it.box.cx(),it.box.cy()) }
        val label=own.joinToString(" "){it.text.trim()}.trim()
        val number=Regex("(?i)(?:p(?:age)?\\.?\\s*)?\\d{1,4}")
        return (b.width<.22f && b.height<.046f && number.matches(label)) ||
            (b.height<.045f && b.width<.40f && own.size<=2 && (own.isNotEmpty() || tiny(b)))
    }

    fun refine(zones: List<Zone>, lines: List<Line>, findSeam: (Box,Box,Float,Float)->Float? = {_,_,_,_->null}): List<Zone> {
        val out=zones.filterNot{ text(it) && margin(it,lines) }.toMutableList()
        val joinable=out.filter(::text).map{it.box.width}.filter{it in .145f..0.46f}.sorted()
        val columnWidth=if(joinable.isEmpty()) .26f else (joinable[joinable.size/2]*1.22f).coerceIn(.18f,.37f)
        val pictures=zones.filter{it.kind==Kind.IMAGE}.map{it.box}
        while(true){
            var best:Triple<Int,Int,Float>?=null
            for(i in out.indices)for(j in i+1 until out.size){
                val a=out[i];val b=out[j]
                if(!text(a)||!text(b))continue
                val x=a.box;val y=b.box;val union=x.union(y)
                val w=horizontal(x,y);val h=vertical(x,y);val coverage=x.intersect(y)/min(x.area,y.area).coerceAtLeast(.000001f)
                val gx=max(x.left,y.left)-min(x.right,y.right)
                val gy=max(x.top,y.top)-min(x.bottom,y.bottom)
                val sameColumn=w>=.74f*min(x.width,y.width) &&
                    (abs(x.left-y.left)<.035f || abs(x.right-y.right)<.035f || abs(x.cx()-y.cx())<.035f)
                val comparableWidth=min(x.width,y.width)>.62f*max(x.width,y.width)
                val blankImageBarrier=gy>0 && pictures.any{pic->pic.intersect(Box(union.left,min(x.bottom,y.bottom),union.right,max(x.top,y.top)))>.00008f}
                val score=when{
                    coverage>.94f -> -1f
                    // A meaningful shared vertical strip: merge fragments or fix the seam below.
                    !blankImageBarrier && sameColumn && union.width<=columnWidth &&
                        (gy in -.038f..0.014f && (tiny(x)||tiny(y)) ||
                            gy in -.038f..0.024f && comparableWidth && (x.height<.052f||y.height<.052f)) -> max(0f,gy)+.02f
                    // Same-line fragments: do not cross a newspaper gutter or bridge into a second column.
                    (tiny(x)||tiny(y)) && x.height<.036f && y.height<.036f &&
                        h>=.70f*min(x.height,y.height) && gx in -.025f..0.009f && union.width<=columnWidth &&
                        pictures.none{pic->pic.intersect(union)>.8f*union.area && pic.intersect(x)==0f} -> max(0f,gx)+.04f
                    // The title was split into consecutive lines. Keep it separate from the article columns.
                    !blankImageBarrier && sameColumn && comparableWidth && min(x.width,y.width)>.38f &&
                        x.height<.052f && y.height<.052f && gy in -.013f..0.008f && abs(x.left-y.left)<.025f -> max(0f,gy)+.01f
                    else -> continue
                }
                if(score>=(best?.third?:Float.MAX_VALUE))continue
                val obscuresOther=out.any { other ->
                    other.id!=a.id && other.id!=b.id && other.kind==Kind.TEXT &&
                    union.intersect(other.box)-x.intersect(other.box)-y.intersect(other.box)>.25f*other.box.area
                }
                if(coverage>.94f||!obscuresOther)best=Triple(i,j,score)
            }
            val (i,j)=best?:break
            val a=out[i];val b=out[j]
            out[i]=a.copy(box=a.box.union(b.box),lineBottoms=(a.lineBottoms+b.lineBottoms).distinct().sorted())
            out.removeAt(j)
        }
        // A real short heading or caption can be as tall as a line of body text; keep it if
        // its width makes it selectable or it could be combined with neighbours above.
        return alignVertical(out.filterNot { text(it) && tiny(it.box) },lines,findSeam)
    }

    /** Change top/bottom only. Keep the overlap if no line-safe division is known. */
    fun alignVertical(zones: List<Zone>, lines: List<Line>, findSeam: (Box,Box,Float,Float)->Float?): List<Zone> {
        val out=zones.toMutableList()
        val ordered=out.indices.sortedBy{out[it].box.top}
        for(i in ordered)for(j in ordered){
            val a=out[i];val b=out[j];val x=a.box;val y=b.box
            if(!text(a)||!text(b)||x.top>=y.top||x.bottom>=y.bottom||x.bottom<=y.top)continue
            val shared=horizontal(x,y)
            if(shared<.78f*min(x.width,y.width))continue
            val low=max(y.top,x.top+.012f);val high=min(x.bottom,y.bottom-.012f)
            if(high<=low)continue
            val seam=findSeam(x,y,low,high) ?: continue
            if(seam !in low..high)continue
            if(lines.any{it.box.top<seam&&it.box.bottom>seam && max(horizontal(x,it.box),horizontal(y,it.box))>.35f*it.box.width})continue
            val upper=x.copy(bottom=seam);val lower=y.copy(top=seam)
            // Even at a blank row, unequal widths can lose ink in a side strip above or
            // below the join. Retain each complete OCR line that either frame covered.
            if(lines.any { line ->
                    val area=line.box.area
                    area>0f && max(x.intersect(line.box),y.intersect(line.box))>=area*.97f &&
                        max(upper.intersect(line.box),lower.intersect(line.box))<area*.97f
                })continue
            out[i]=a.copy(box=upper,lineBottoms=a.lineBottoms.filter{it<=seam})
            out[j]=b.copy(box=lower,lineBottoms=b.lineBottoms.filter{it>seam})
        }
        return out
    }
}
