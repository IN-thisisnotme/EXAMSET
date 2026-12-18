package com.example.ui.screens.pdfstudio

import com.example.model.NormalizedPoint
import com.example.model.NormalizedRect
import com.example.model.ShapeKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal data class RecognizedShapeGeometry(
    val shapeKind: ShapeKind,
    val rect: NormalizedRect,
    val start: NormalizedPoint,
    val end: NormalizedPoint,
    val controlPoint: NormalizedPoint? = null
)

internal object PdfStudioCanvasMath {

    fun snapToStraightLine(points: List<NormalizedPoint>): List<NormalizedPoint> {
        if (points.size <= 2) return points
        return listOf(points.first(), points.last())
    }

    /**
     * Snaps the vector [start -> end] to the nearest 45-degree axis when [enabled] is true
     * and the deviation from that 45-degree increment is within [thresholdDeg].
     */
    fun snapEndpointAngle(
        start: NormalizedPoint,
        end: NormalizedPoint,
        enabled: Boolean,
        thresholdDeg: Float = 7f
    ): NormalizedPoint {
        if (!enabled) return end
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx, dy)
        if (len < 0.008f) return end
        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val snappedDeg = (kotlin.math.round(angleDeg / 45f) * 45f)
        if (abs(angleDeg - snappedDeg) > thresholdDeg) return end
        val rad = Math.toRadians(snappedDeg.toDouble())
        return NormalizedPoint(
            x = (start.x + (len * cos(rad)).toFloat()).coerceIn(0f, 1f),
            y = (start.y + (len * sin(rad)).toFloat()).coerceIn(0f, 1f)
        )
    }

    /**
     * Detects a rapid zig-zag / back-and-forth scribble gesture in Pen Mode so users can erase
     * strokes without switching tools when "Eraser Gesture in Pen Mode" is enabled.
     */
    fun isScribbleEraseGesture(points: List<NormalizedPoint>): Boolean {
        if (points.size < 8) return false
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f
        for (i in points.indices) {
            val p = points[i]
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
            if (i > 0) {
                pathLen += hypot(p.x - points[i - 1].x, p.y - points[i - 1].y)
            }
        }
        val diag = hypot(maxX - minX, maxY - minY)
        if (diag !in 0.03f..0.28f) return false
        if (pathLen / diag < 2.2f) return false

        var prevVx = 0f
        var prevVy = 0f
        var reversals = 0
        for (i in 1 until points.size) {
            val vx = points[i].x - points[i - 1].x
            val vy = points[i].y - points[i - 1].y
            val segLen = hypot(vx, vy)
            if (segLen < 0.004f) continue
            val nx = vx / segLen
            val ny = vy / segLen
            if (prevVx != 0f || prevVy != 0f) {
                val dot = prevVx * nx + prevVy * ny
                if (dot < -0.25f) {
                    reversals++
                }
            }
            prevVx = nx
            prevVy = ny
        }
        return reversals >= 3
    }

    /**
     * Exact circle-segment intersection partial eraser: splits an ink or freehand highlight
     * polyline around the circular eraser footprint, returning 0, 1, or 2+ surviving polylines.
     */
    fun partialErasePolyline(
        points: List<NormalizedPoint>,
        center: NormalizedPoint,
        radiusNorm: Float
    ): List<List<NormalizedPoint>> {
        if (points.size < 2) {
            return if (points.isEmpty() || hypot(points[0].x - center.x, points[0].y - center.y) <= radiusNorm) {
                emptyList()
            } else {
                listOf(points)
            }
        }
        val rSq = radiusNorm * radiusNorm
        val pieces = mutableListOf<MutableList<NormalizedPoint>>()
        var currentPiece = mutableListOf<NormalizedPoint>()

        fun appendPt(pt: NormalizedPoint) {
            val last = currentPiece.lastOrNull()
            if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 1e-5f) {
                currentPiece.add(pt)
            }
        }

        fun flushPiece() {
            if (currentPiece.size >= 2) {
                pieces.add(currentPiece)
            }
            currentPiece = mutableListOf()
        }

        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val segLenSq = dx * dx + dy * dy
            if (segLenSq <= 1e-10f) continue

            val fx = a.x - center.x
            val fy = a.y - center.y
            val bCoef = 2f * (fx * dx + fy * dy)
            val cCoef = (fx * fx + fy * fy) - rSq
            val disc = bCoef * bCoef - 4f * segLenSq * cCoef

            if (disc <= 0f) {
                // Entire line never intersects circle; either completely outside or inside at midpoint
                val midDistSq = (fx + dx * 0.5f) * (fx + dx * 0.5f) + (fy + dy * 0.5f) * (fy + dy * 0.5f)
                if (midDistSq > rSq) {
                    appendPt(a)
                    appendPt(b)
                } else {
                    flushPiece()
                }
                continue
            }

            val sqrtDisc = sqrt(disc)
            val tEnter = (-bCoef - sqrtDisc) / (2f * segLenSq)
            val tExit = (-bCoef + sqrtDisc) / (2f * segLenSq)

            val clEnter = tEnter.coerceIn(0f, 1f)
            val clExit = tExit.coerceIn(0f, 1f)

            if (tExit <= 0f || tEnter >= 1f) {
                // Segment completely outside eraser
                appendPt(a)
                appendPt(b)
            } else if (tEnter <= 0f && tExit >= 1f) {
                // Segment completely inside eraser
                flushPiece()
            } else if (tEnter > 0f && tExit < 1f) {
                // Segment passes completely through eraser -> split!
                appendPt(a)
                appendPt(NormalizedPoint(a.x + dx * clEnter, a.y + dy * clEnter))
                flushPiece()
                appendPt(NormalizedPoint(a.x + dx * clExit, a.y + dy * clExit))
                appendPt(b)
            } else if (tEnter > 0f) {
                // Enters circle inside segment and ends inside
                appendPt(a)
                appendPt(NormalizedPoint(a.x + dx * clEnter, a.y + dy * clEnter))
                flushPiece()
            } else {
                // Starts inside circle and exits at clExit
                flushPiece()
                appendPt(NormalizedPoint(a.x + dx * clExit, a.y + dy * clExit))
                appendPt(b)
            }
        }
        flushPiece()
        return pieces
    }

    /**
     * Recognizes a geometric shape from a freehand stroke when ShapeKind.AUTO is active.
     */
    fun recognizeAutoShape(points: List<NormalizedPoint>): RecognizedShapeGeometry {
        val clean = if (points.size >= 2) points else listOf(
            NormalizedPoint(0.2f, 0.2f),
            NormalizedPoint(0.3f, 0.3f)
        )
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f

        for (i in clean.indices) {
            val p = clean[i]
            minX = min(minX, p.x)
            minY = min(minY, p.y)
            maxX = max(maxX, p.x)
            maxY = max(maxY, p.y)
            if (i > 0) {
                pathLen += hypot(p.x - clean[i - 1].x, p.y - clean[i - 1].y)
            }
        }
        val boxW = max(0.012f, maxX - minX)
        val boxH = max(0.012f, maxY - minY)
        val bbox = NormalizedRect(minX.coerceIn(0f, 1f), minY.coerceIn(0f, 1f), boxW, boxH)
        val diag = hypot(boxW, boxH).coerceAtLeast(0.02f)

        val pStart = clean.first()
        val pEnd = clean.last()
        val endGap = hypot(pEnd.x - pStart.x, pEnd.y - pStart.y)
        val isClosed = clean.size >= 5 && endGap <= max(0.045f, diag * 0.42f) && pathLen >= diag * 1.4f

        if (!isClosed) {
            val chordLen = endGap.coerceAtLeast(0.001f)
            // Arrow: a straight shaft followed by a short hook/barbs back around the tip.
            detectArrow(clean)?.let { (tip, tail) ->
                val arrowRect = NormalizedRect(
                    minOf(pStart.x, tip.x).coerceIn(0f, 1f),
                    minOf(pStart.y, tip.y).coerceIn(0f, 1f),
                    max(0.012f, abs(tip.x - pStart.x)),
                    max(0.012f, abs(tip.y - pStart.y))
                )
                return RecognizedShapeGeometry(
                    shapeKind = ShapeKind.ARROW,
                    rect = arrowRect,
                    start = pStart,
                    end = tip
                ).also { tail.size }
            }
            var maxPerp = 0f
            var maxPerpPt = clean[clean.size / 2]
            for (pt in clean) {
                val perp = abs((pEnd.y - pStart.y) * pt.x - (pEnd.x - pStart.x) * pt.y + pEnd.x * pStart.y - pEnd.y * pStart.x) / chordLen
                if (perp > maxPerp) {
                    maxPerp = perp
                    maxPerpPt = pt
                }
            }
            val straightness = chordLen / max(pathLen, chordLen)
            return if (straightness >= 0.88f && maxPerp <= diag * 0.09f) {
                val dx = abs(pEnd.x - pStart.x)
                val dy = abs(pEnd.y - pStart.y)
                if (dx >= 0.05f && dy <= dx * 0.105f) {
                    // Flat, wide stroke: Underline (snapped to a single baseline).
                    val baseY = ((pStart.y + pEnd.y) * 0.5f).coerceIn(0f, 1f)
                    RecognizedShapeGeometry(
                        shapeKind = ShapeKind.UNDERLINE,
                        rect = bbox,
                        start = NormalizedPoint(pStart.x, baseY),
                        end = NormalizedPoint(pEnd.x, baseY)
                    )
                } else {
                    RecognizedShapeGeometry(
                        shapeKind = ShapeKind.STRAIGHT_LINE,
                        rect = bbox,
                        start = pStart,
                        end = pEnd
                    )
                }
            } else {
                // Quadratic Bezier control point from peak deflection
                val midX = (pStart.x + pEnd.x) * 0.5f
                val midY = (pStart.y + pEnd.y) * 0.5f
                val ctrlX = (midX + (maxPerpPt.x - midX) * 2f).coerceIn(0f, 1f)
                val ctrlY = (midY + (maxPerpPt.y - midY) * 2f).coerceIn(0f, 1f)
                RecognizedShapeGeometry(
                    shapeKind = ShapeKind.CURVE_LINE,
                    rect = bbox,
                    start = pStart,
                    end = pEnd,
                    controlPoint = NormalizedPoint(ctrlX, ctrlY)
                )
            }
        }

        // Closed stroke: classify by counting real corners on an arc-length resampled contour.
        // Circle ~ 0 corners, Triangle 3, Rectangle 4, Pentagon 5. (The old RDP vertex count was
        // unreliable on closed strokes because start and end nearly coincide, so rectangles with a
        // duplicated closing vertex were read as pentagons.)
        // The stroke is first trimmed to the true closed loop (users usually overshoot the start point,
        // which previously added a phantom corner and turned rectangles into pentagons), then each
        // corner-based guess is verified against the contour so rounded strokes stay circles.
        val kind = classifyClosedStroke(clean)
        return RecognizedShapeGeometry(
            shapeKind = kind,
            rect = bbox,
            start = NormalizedPoint(bbox.x, bbox.y),
            end = NormalizedPoint(bbox.x + bbox.width, bbox.y + bbox.height)
        )
    }

    /** Returns (tip, tailPoints) when the open stroke is a straight shaft plus a short hook around its tip. */
    private fun detectArrow(clean: List<NormalizedPoint>): Pair<NormalizedPoint, List<NormalizedPoint>>? {
        if (clean.size < 6) return null
        val start = clean.first()
        var tipIdx = 0
        var tipDist = 0f
        clean.forEachIndexed { i, p ->
            val d = hypot(p.x - start.x, p.y - start.y)
            if (d > tipDist) {
                tipDist = d
                tipIdx = i
            }
        }
        if (tipDist < 0.06f || tipIdx < 2 || tipIdx > clean.size - 3) return null
        var shaftLen = 0f
        for (i in 1..tipIdx) shaftLen += hypot(clean[i].x - clean[i - 1].x, clean[i].y - clean[i - 1].y)
        if (tipDist / max(shaftLen, 1e-4f) < 0.85f) return null
        val tip = clean[tipIdx]
        val tail = clean.subList(tipIdx, clean.size)
        var tailLen = 0f
        for (i in 1 until tail.size) tailLen += hypot(tail[i].x - tail[i - 1].x, tail[i].y - tail[i - 1].y)
        if (tailLen < tipDist * 0.2f || tailLen > tipDist * 1.8f) return null
        if (tail.any { hypot(it.x - tip.x, it.y - tip.y) > tipDist * 0.5f }) return null
        // The hook must actually double back (not a gentle continuation of the shaft).
        val last = clean.last()
        val shaftDirX = tip.x - start.x
        val shaftDirY = tip.y - start.y
        val hookDirX = last.x - tip.x
        val hookDirY = last.y - tip.y
        val dot = shaftDirX * hookDirX + shaftDirY * hookDirY
        if (dot > 0f) return null
        return tip to tail
    }

    /**
     * Cuts the overshoot tail of a closed stroke: when a late segment crosses an early one, only the
     * loop between the crossing points is kept. Returns the input unchanged when nothing crosses.
     */
    internal fun trimClosedStrokeOvershoot(points: List<NormalizedPoint>): List<NormalizedPoint> {
        val n = points.size
        if (n < 8) return points
        val maxLate = max(3, (n * 0.35f).toInt())
        val maxEarly = (n * 0.35f).toInt()
        var i = n - 2
        val lastI = n - 2 - maxLate
        while (i > lastI && i >= 1) {
            for (j in 0 until maxEarly) {
                if (j + 1 >= i) continue
                val u = segmentCrossingParamOnSecond(points[i], points[i + 1], points[j], points[j + 1]) ?: continue
                val a = points[j]
                val b = points[j + 1]
                val ip = NormalizedPoint(a.x + (b.x - a.x) * u, a.y + (b.y - a.y) * u)
                return listOf(ip) + points.subList(j + 1, i + 1) + ip
            }
            i--
        }
        return points
    }

    /** Returns the parameter along segment c->d where it crosses segment a->b, or null if they do not cross. */
    private fun segmentCrossingParamOnSecond(
        a: NormalizedPoint,
        b: NormalizedPoint,
        c: NormalizedPoint,
        d: NormalizedPoint
    ): Float? {
        val rx = b.x - a.x
        val ry = b.y - a.y
        val sx = d.x - c.x
        val sy = d.y - c.y
        val den = rx * sy - ry * sx
        if (abs(den) < 1e-12f) return null
        val t = ((c.x - a.x) * sy - (c.y - a.y) * sx) / den
        val u = ((c.x - a.x) * ry - (c.y - a.y) * rx) / den
        return if (t in 0f..1f && u in 0f..1f) u else null
    }

    /**
     * Classifies a closed stroke as Circle / Triangle / Rectangle / Pentagon.
     * Corner counting proposes a polygon; the proposal is accepted only when the contour hugs the polygon
     * edges (mean deviation <= 5% of the diagonal), otherwise the stroke is a rounded shape: Circle.
     */
    internal fun classifyClosedStroke(points: List<NormalizedPoint>): ShapeKind {
        val loop = trimClosedStrokeOvershoot(points)
        if (loop.size < 3) return ShapeKind.CIRCLE
        val n = 72
        val ring = loop + loop.first()
        val cum = FloatArray(ring.size)
        for (i in 1 until ring.size) {
            cum[i] = cum[i - 1] + hypot(ring[i].x - ring[i - 1].x, ring[i].y - ring[i - 1].y)
        }
        val total = cum.last()
        if (total < 1e-4f) return ShapeKind.CIRCLE
        val sx = FloatArray(n)
        val sy = FloatArray(n)
        var seg = 1
        for (i in 0 until n) {
            val target = total * i / n
            while (seg < ring.size - 1 && cum[seg] < target) seg++
            val segLen = (cum[seg] - cum[seg - 1]).coerceAtLeast(1e-6f)
            val t = ((target - cum[seg - 1]) / segLen).coerceIn(0f, 1f)
            sx[i] = ring[seg - 1].x + (ring[seg].x - ring[seg - 1].x) * t
            sy[i] = ring[seg - 1].y + (ring[seg].y - ring[seg - 1].y) * t
        }
        val k = 5
        val turn = FloatArray(n)
        for (i in 0 until n) {
            val a = (i - k + n) % n
            val c = (i + k) % n
            val v1x = sx[i] - sx[a]
            val v1y = sy[i] - sy[a]
            val v2x = sx[c] - sx[i]
            val v2y = sy[c] - sy[i]
            val cross = v1x * v2y - v1y * v2x
            val dot = v1x * v2x + v1y * v2y
            turn[i] = abs(Math.toDegrees(kotlin.math.atan2(cross.toDouble(), dot.toDouble())).toFloat())
        }
        val accepted = mutableListOf<Int>()
        turn.indices.filter { turn[it] >= 52f }.sortedByDescending { turn[it] }.forEach { idx ->
            val farEnough = accepted.all { other ->
                val d = abs(idx - other)
                minOf(d, n - d) >= 8
            }
            if (farEnough) accepted += idx
        }
        val corners = accepted.sorted()
        if (corners.size !in 3..5) return ShapeKind.CIRCLE

        val diag = hypot((sx.maxOrNull() ?: 0f) - (sx.minOrNull() ?: 0f), (sy.maxOrNull() ?: 0f) - (sy.minOrNull() ?: 0f)).coerceAtLeast(1e-4f)
        var devSum = 0f
        for (i in 0 until n) {
            var best = Float.MAX_VALUE
            for (e in corners.indices) {
                val a = corners[e]
                val b = corners[(e + 1) % corners.size]
                val dx = sx[b] - sx[a]
                val dy = sy[b] - sy[a]
                val l2 = dx * dx + dy * dy
                val t = if (l2 <= 0f) 0f else (((sx[i] - sx[a]) * dx + (sy[i] - sy[a]) * dy) / l2).coerceIn(0f, 1f)
                best = min(best, hypot(sx[i] - (sx[a] + dx * t), sy[i] - (sy[a] + dy * t)))
            }
            devSum += best
        }
        if (devSum / n / diag > 0.05f) return ShapeKind.CIRCLE
        return when (corners.size) {
            3 -> ShapeKind.TRIANGLE
            4 -> ShapeKind.RECT
            else -> ShapeKind.PENTAGON
        }
    }

    /** Counts sharp corners on a closed stroke via turning angle over an evenly resampled contour. */
    internal fun countClosedStrokeCorners(points: List<NormalizedPoint>): Int {
        if (points.size < 3) return 0
        val ring = points + points.first()
        val cum = FloatArray(ring.size)
        for (i in 1 until ring.size) {
            cum[i] = cum[i - 1] + hypot(ring[i].x - ring[i - 1].x, ring[i].y - ring[i - 1].y)
        }
        val total = cum.last()
        if (total < 1e-4f) return 0
        val n = 72
        val k = 5
        val sx = FloatArray(n)
        val sy = FloatArray(n)
        var seg = 1
        for (i in 0 until n) {
            val target = total * i / n
            while (seg < ring.size - 1 && cum[seg] < target) seg++
            val segLen = (cum[seg] - cum[seg - 1]).coerceAtLeast(1e-6f)
            val t = ((target - cum[seg - 1]) / segLen).coerceIn(0f, 1f)
            sx[i] = ring[seg - 1].x + (ring[seg].x - ring[seg - 1].x) * t
            sy[i] = ring[seg - 1].y + (ring[seg].y - ring[seg - 1].y) * t
        }
        val turn = FloatArray(n)
        for (i in 0 until n) {
            val a = (i - k + n) % n
            val c = (i + k) % n
            val v1x = sx[i] - sx[a]
            val v1y = sy[i] - sy[a]
            val v2x = sx[c] - sx[i]
            val v2y = sy[c] - sy[i]
            val cross = v1x * v2y - v1y * v2x
            val dot = v1x * v2x + v1y * v2y
            turn[i] = abs(Math.toDegrees(kotlin.math.atan2(cross.toDouble(), dot.toDouble())).toFloat())
        }
        val thresholdDeg = 52f
        val minSeparation = 8
        val accepted = mutableListOf<Int>()
        turn.indices.filter { turn[it] >= thresholdDeg }.sortedByDescending { turn[it] }.forEach { idx ->
            val farEnough = accepted.all { other ->
                val d = abs(idx - other)
                minOf(d, n - d) >= minSeparation
            }
            if (farEnough) accepted += idx
        }
        return accepted.size
    }

    private fun rdpSimplify(points: List<NormalizedPoint>, epsilon: Float): List<NormalizedPoint> {
        if (points.size < 3) return points
        var maxDist = 0f
        var index = 0
        val start = points.first()
        val end = points.last()
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx, dy).coerceAtLeast(1e-6f)
        for (i in 1 until points.size - 1) {
            val pt = points[i]
            val d = abs(dy * pt.x - dx * pt.y + end.x * start.y - end.y * start.x) / len
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilon) {
            val left = rdpSimplify(points.subList(0, index + 1), epsilon)
            val right = rdpSimplify(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    fun pointInPolygon(pt: NormalizedPoint, poly: List<NormalizedPoint>): Boolean {
        if (poly.size < 3) return false
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = ((yi > pt.y) != (yj > pt.y)) &&
                (pt.x < (xj - xi) * (pt.y - yi) / ((yj - yi).let { if (abs(it) < 1e-7f) 1e-7f else it }) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun polylineIntersectsPolygon(points: List<NormalizedPoint>, poly: List<NormalizedPoint>): Boolean {
        if (poly.size < 3 || points.isEmpty()) return false
        return points.any { pointInPolygon(it, poly) }
    }

    fun rectIntersectsPolygon(rect: NormalizedRect, poly: List<NormalizedPoint>): Boolean {
        if (poly.size < 3) return false
        val corners = listOf(
            NormalizedPoint(rect.x, rect.y),
            NormalizedPoint(rect.x + rect.width, rect.y),
            NormalizedPoint(rect.x, rect.y + rect.height),
            NormalizedPoint(rect.x + rect.width, rect.y + rect.height),
            NormalizedPoint(rect.x + rect.width * 0.5f, rect.y + rect.height * 0.5f)
        )
        if (corners.any { pointInPolygon(it, poly) }) return true
        return poly.any { p ->
            p.x in rect.x..(rect.x + rect.width) && p.y in rect.y..(rect.y + rect.height)
        }
    }
}
