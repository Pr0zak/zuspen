package io.github.pr0zak.zuspen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.pr0zak.zuspen.suspension.Adj
import io.github.pr0zak.zuspen.suspension.Drawing
import io.github.pr0zak.zuspen.suspension.Part

/*
 * Where a dial sits on the fork or shock: a small drawing of the part with that dial lit and
 * the rest dimmed, shown inside an open dial.
 *
 * The drawings are Zuspen's own, simplified from the shapes in FOX's manuals, with no maker's
 * logo. Each is drawn in a space 300 wide and 556 high and scaled to fit. The fork is seen
 * from the saddle, so its right leg is on the right.
 */

private const val DRAW_W = 300f
private const val DRAW_H = 556f

private val DialBlue = Color(0xFF2F6FE0)
private val DialRed = Color(0xFFD6352F)
private val DialRedEdge = Color(0xFF7E1512)
private val ValveMetal = Color(0xFFB9C0C9)
private val Rubber = Color(0xFF14161B)

/** The metal and body greys, one set per theme, and the colour of the ring round the lit dial. */
private class PartInk(
    val body: Color, val body2: Color, val edge: Color, val metal: Color, val shine: Color, val cap: Color, val capEdge: Color, val hole: Color,
    val compression: Color, val rebound: Color,
)

private val DarkInk = PartInk(
    body = Color(0xFF515A68), body2 = Color(0xFF414956), edge = Color(0xFF8590A0), metal = Color(0xFF8E97A3), shine = Color(0xFFB9C0C9),
    cap = Color(0xFF15181C), capEdge = Color(0xFF6B7482), hole = Color(0xFF171A1F), compression = Color(0xFF5B9BFF), rebound = Color(0xFFFF6B62),
)
private val LightInk = PartInk(
    body = Color(0xFF59616C), body2 = Color(0xFF454C56), edge = Color(0xFF2F353D), metal = Color(0xFFB4BBC3), shine = Color(0xFFDDE1E5),
    cap = Color(0xFF22262C), capEdge = Color(0xFF22262C), hole = Color(0xFFFFFFFF), compression = Color(0xFF1F57BD), rebound = Color(0xFFB4231E),
)

/**
 * The drawing of [part] with [adj] lit, or with every dial shown alike when it is null. Nothing when the
 * catalog names no drawing for the part.
 */
@Composable
fun DialLocator(part: Part, adj: Adj?, modifier: Modifier = Modifier) {
    val drawing = part.drawing ?: return
    val c = Avx.c
    val ink = if (c.dark) DarkInk else LightInk
    // Decoration for TalkBack: the text above it already says where the dial is.
    Column(
        modifier.clearAndSetSemantics {}.clip(RoundedCornerShape(14.dp)).background(c.panel2).border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(DRAW_W / DRAW_H)) {
            val k = size.width / DRAW_W
            withTransform({ scale(k, k, Offset.Zero) }) {
                val pen = Pen(this, ink, reboundLit = adj?.rebound)
                fun hue(rebound: Boolean) = part.adjusters.map { Adj(part.fork, it) }.firstOrNull { it.rebound == rebound }?.hue
                val lever = part.lever != null
                val compression = part.adjusters.any { it.id == "lsc" || it.id == "hsc" }
                when (drawing) {
                    Drawing.Fork -> pen.fork(compression, hue(false) ?: DialHue.Black, hue(true) ?: DialHue.Red, hueOf(part.airHue), hueOf(part.lever?.hue ?: "black"))
                    Drawing.FloatX -> pen.floatX(compression, lever)
                    Drawing.FloatX2 -> pen.floatX2()
                    Drawing.Float -> pen.float(lever)
                }
            }
        }
        if (drawing == Drawing.Fork) Text("From the saddle", fontSize = 10.5.sp, lineHeight = 13.sp, color = c.ink2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
    }
}

/** Outlines already parsed, by their path data; only touched while drawing, on the main thread. */
private val PATHS = HashMap<String, Path>()

/** Shape helpers in the drawing's own space. [reboundLit]: the rebound dial is the lit one, or the compression dial, or (null) neither. */
private class Pen(val s: DrawScope, val ink: PartInk, val reboundLit: Boolean?) {
    /** Opacity of the shapes drawn next: the body is a little dim, the dials not in use more so. */
    private var alpha = 1f

    private fun body(draw: () -> Unit) { alpha = 0.85f; draw() }
    private fun compression(draw: () -> Unit) { alpha = if (reboundLit == true) 0.45f else 1f; draw() }
    private fun rebound(draw: () -> Unit) { alpha = if (reboundLit == false) 0.45f else 1f; draw() }
    private fun other(draw: () -> Unit) { alpha = if (reboundLit == null) 1f else 0.45f; draw() }

    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color, edge: Color? = null, edgeW: Float = 1.5f) {
        s.drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)
        if (edge != null) s.drawRoundRect(edge, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha, style = Stroke(edgeW))
    }

    private fun circle(x: Float, y: Float, r: Float, fill: Color, edge: Color? = null) {
        s.drawCircle(fill, r, Offset(x, y), alpha = alpha)
        if (edge != null) s.drawCircle(edge, r, Offset(x, y), alpha = alpha, style = Stroke(1.5f))
    }

    /** A filled outline from SVG path data. */
    private fun shape(d: String, fill: Color) {
        val p = path(d)
        s.drawPath(p, fill, alpha = alpha)
        s.drawPath(p, ink.edge, alpha = alpha, style = Stroke(1.5f, join = StrokeJoin.Round))
    }

    private fun stroke(d: String, color: Color, w: Float) =
        s.drawPath(path(d), color, alpha = alpha, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))

    private fun path(d: String): Path = PATHS.getOrPut(d) { PathParser().parsePathString(d).toPath() }

    /** The ridges of a knob seen from the side; [down] for a knob whose axis lies across the drawing. */
    private fun ridges(x: Float, y: Float, w: Float, h: Float, n: Int, down: Boolean = false) {
        for (i in 0 until n) {
            val t = (i + 0.5f) / n
            val a = if (down) Offset(x + 2, y + h * t) else Offset(x + w * t, y + 2)
            val b = if (down) Offset(x + w - 2, y + h * t) else Offset(x + w * t, y + h - 2)
            s.drawLine(Color.White, a, b, strokeWidth = 1.4f, alpha = alpha * 0.35f)
        }
    }

    /** A bright strip along a tube. */
    private fun gloss(x: Float, y: Float, w: Float, h: Float) = rect(x, y, w, h, w / 2, Color.White.copy(alpha = 0.10f))

    private fun tube(cx: Float, y: Float, w: Float, h: Float) {
        rect(cx - w / 2, y, w, h, 2f, ink.metal, ink.edge)
        rect(cx - w * 0.3f, y + 6, w * 0.2f, h - 12, 3f, ink.shine)
    }

    /** The rings round the lit dial. */
    private fun halo(cx: Float, cy: Float, rx: Float, ry: Float) {
        val col = if (reboundLit ?: return) ink.rebound else ink.compression
        for ((k, a, w) in listOf(Triple(0f, 1f, 5f), Triple(8f, 0.4f, 7f), Triple(17f, 0.16f, 9f))) {
            s.drawOval(col, Offset(cx - rx - k, cy - ry - k), Size(2 * (rx + k), 2 * (ry + k)), alpha = a, style = Stroke(w))
        }
    }

    /** [outer]: the HSC ring; the LSC knob in it is black on every fork so far. [cap]: over the air valve. */
    fun fork(dials: Boolean, outer: DialHue, rebound: DialHue, cap: DialHue, lever: DialHue) {
        val arm = if (lever == DialHue.Black) ink.cap else lever.fill
        val armEdge = if (lever == DialHue.Black) ink.capEdge else lever.edge ?: ink.capEdge
        val capEdge = cap.edge ?: ink.capEdge
        val l = 70f; val r = 230f
        body {
            shape("M78 338 C84 262 216 262 222 338 L222 366 C196 296 104 296 78 366 Z", ink.body2) // arch
            rect(137f, 8f, 26f, 72f, 4f, ink.metal, ink.edge) // steerer
            for (x in listOf(l, r)) {
                tube(x, 104f, 32f, 206f)
                rect(x - 18, 272f, 36f, 5f, 2.5f, Rubber) // sag ring
            }
            shape("M40 84 Q40 74 52 74 L122 74 Q132 60 150 60 Q168 60 178 74 L248 74 Q260 74 260 84 L257 116 Q255 126 242 126 L216 126 Q204 126 196 114 Q150 92 104 114 Q96 126 84 126 L58 126 Q45 126 43 116 Z", ink.body) // crown
            for (x in listOf(l, r)) {
                rect(x - 22, 300f, 44f, 13f, 4f, ink.cap, ink.capEdge)
                shape("M${x - 23} 313 L${x + 23} 313 L${x + 20} 486 Q${x + 20} 500 ${x + 16} 512 L${x - 16} 512 Q${x - 20} 500 ${x - 20} 486 Z", ink.body)
                gloss(x - 13, 322f, 5f, 162f)
                circle(x, 488f, 10f, ink.body2, ink.edge); circle(x, 488f, 4f, ink.hole) // axle
            }
            shape("M48 408 L35 413 L35 427 L48 430 M49 448 L35 453 L35 467 L49 469", ink.body) // brake mounts
        }
        other {
            rect(l - 17, 60f, 34f, 15f, 4f, cap.fill, capEdge); rect(l - 8, 53f, 16f, 8f, 3f, cap.fill, capEdge)
            if (!dials) { rect(r - 19, 60f, 38f, 15f, 4f, arm, armEdge); rect(r - 9, 50f, 40f, 10f, 5f, arm, armEdge) } // lever
        }
        if (dials) compression {
            rect(r - 19, 58f, 38f, 17f, 4f, outer.fill, outer.edge); ridges(r - 19, 58f, 38f, 17f, 8)
            rect(r - 12, 44f, 24f, 15f, 4f, ink.cap, ink.capEdge); ridges(r - 12, 44f, 24f, 15f, 5)
        }
        rebound {
            rect(r - 14, 512f, 28f, 14f, 3f, rebound.fill, rebound.edge); ridges(r - 14, 512f, 28f, 14f, 6)
            rect(r - 9, 526f, 18f, 12f, 3f, rebound.fill, rebound.edge ?: DialRedEdge); ridges(r - 9, 526f, 18f, 12f, 4)
        }
        if (reboundLit == true) halo(r, 525f, 27f, 23f) else halo(r, 59f, 32f, 26f)
    }

    fun floatX(dial: Boolean, lever: Boolean) {
        val cx = 95f; val rx = 227f; val kx = 151f; val ky = 134f
        body {
            tube(cx, 372f, 30f, 104f)
            rect(cx - 18, 428f, 36f, 6f, 3f, Rubber) // sag ring
            shape("M65 470 L125 470 L125 486 Q125 540 95 540 Q65 540 65 486 Z", ink.body)
            circle(cx, 508f, 13f, ink.hole, ink.edge)
            shape("M135 118 Q183 128 193 150 L193 200 L145 206 Z", ink.body2) // bridge
            shape("M189 214 L265 214 L265 372 Q265 392 245 392 L209 392 Q189 392 189 372 Z", ink.body2) // reservoir
            gloss(rx - 29, 226f, 7f, 146f)
            shape("M205 116 L249 116 L251 146 Q271 156 271 178 L271 208 Q271 218 261 218 L193 218 Q183 218 183 208 L183 178 Q183 156 203 146 Z", ink.body)
            rect(cx - 72, 198f, 144f, 178f, 14f, ink.body2, ink.edge) // air can
            gloss(cx - 60, 214f, 9f, 146f)
            shape("M63 58 Q63 22 95 22 Q127 22 127 58 L131 92 Q175 112 175 150 L175 194 Q175 206 163 206 L27 206 Q15 206 15 194 L15 150 Q15 112 59 92 Z", ink.body)
            circle(cx, 54f, 14f, ink.hole, ink.edge)
        }
        other {
            if (lever) stroke("M249 134 L261 132 Q271 150 289 172", DialBlue, 11f)
            circle(kx, 180f, 11f, ink.cap, ink.capEdge); circle(kx, 180f, 4f, ValveMetal)
            if (!dial) rect(rx - 27, 100f, 54f, 17f, 5f, ink.cap, ink.capEdge)
        }
        if (dial) compression { rect(rx - 31, 90f, 62f, 27f, 6f, DialBlue); ridges(rx - 31, 90f, 62f, 27f, 11) }
        rebound { faceKnob(kx, ky, 20f) }
        if (reboundLit == true) halo(kx, ky, 28f, 28f) else halo(rx, 103f, 42f, 24f)
    }

    fun floatX2() {
        val cx = 110f
        body {
            tube(cx, 108f, 66f, 146f)
            rect(cx - 36, 206f, 72f, 6f, 3f, Rubber) // sag ring
            shape("M130 58 L176 44 L190 104 L146 108 Z", ink.body2) // bridge
            shape("M158 78 Q176 104 175 138 A42 42 0 1 0 246 108 Q228 98 227 72 Z", ink.body2) // reservoir
            circle(192f, 72f, 35f, ink.body, ink.edge)
            shape("M86 34 Q86 10 110 10 Q134 10 134 34 L137 58 Q154 62 154 78 L154 98 Q154 112 142 112 L78 112 Q66 112 66 98 L64 76 Q66 62 83 58 Z", ink.body)
            circle(cx, 33f, 10f, ink.hole, ink.edge)
            shape("M86 468 L134 468 L134 522 Q134 546 110 546 Q86 546 86 522 Z", ink.body)
            circle(cx, 520f, 11f, ink.hole, ink.edge)
            shape("M46 440 L174 440 L170 458 Q160 474 146 476 L74 476 Q60 474 50 458 Z", ink.body)
            rect(cx - 60, 250f, 120f, 24f, 6f, ink.body, ink.edge)
            rect(cx - 66, 268f, 132f, 178f, 10f, ink.body2, ink.edge) // air can
            gloss(cx - 54, 282f, 9f, 150f)
        }
        other { rect(154f, 254f, 16f, 26f, 5f, ink.cap, ink.capEdge) } // air valve
        compression {
            circle(192f, 72f, 23f, DialBlue)
            circle(192f, 72f, 14f, Rubber)
            circle(192f, 72f, 8f, ink.shine)
        }
        rebound {
            rect(135f, 476f, 18f, 36f, 4f, DialRed, DialRedEdge); ridges(135f, 476f, 18f, 36f, 6, down = true)
            rect(153f, 480f, 18f, 28f, 4f, DialRed, DialRedEdge); ridges(153f, 480f, 18f, 28f, 5, down = true)
        }
        if (reboundLit == true) halo(153f, 494f, 28f, 28f) else halo(192f, 72f, 32f, 32f)
    }

    fun float(lever: Boolean) {
        val cx = 150f
        body {
            tube(cx, 340f, 66f, 160f)
            rect(cx - 36, 404f, 72f, 6f, 3f, Rubber) // sag ring
            rect(cx - 34, 494f, 68f, 8f, 3f, ink.metal, ink.edge)
            shape("M130 502 L170 502 L168 546 L132 546 Z", ink.metal)
            rect(cx - 27, 512f, 9f, 34f, 2f, Rubber); rect(cx + 18, 512f, 9f, 34f, 2f, Rubber)
            shape("M94 318 L206 318 L196 332 L192 346 L108 346 L104 332 Z", ink.body)
            rect(cx - 50, 108f, 100f, 176f, 4f, ink.body2, ink.edge) // air can
            gloss(cx - 40, 120f, 8f, 152f)
            rect(cx - 57, 280f, 114f, 40f, 5f, ink.body, ink.edge)
            rect(cx - 24, 10f, 48f, 40f, 6f, ink.metal, ink.edge) // eyelet, seen from its side
            shape("M100 34 Q102 28 112 28 L188 28 Q198 28 201 34 Q209 40 209 60 L211 98 Q211 114 196 114 L104 114 Q89 114 89 98 L91 60 Q91 40 100 34 Z", ink.body)
        }
        other {
            rect(70f, 44f, 26f, 18f, 5f, ink.cap, ink.capEdge) // air valve
            if (lever) { stroke("M156 62 L188 100", ink.capEdge, 13f); stroke("M156 62 L188 100", DialBlue, 10f) }
            circle(cx, 54f, 31f, ink.cap, ink.capEdge)
        }
        rebound { faceKnob(cx, 54f, 23f) }
        halo(cx, 54f, 33f, 33f)
    }

    /** A red knob seen from the front, with its dots and pointer. */
    private fun faceKnob(x: Float, y: Float, r: Float) {
        circle(x, y, r, DialRed, DialRedEdge)
        for (i in 0 until 12) s.rotate(i * 30f, Offset(x, y)) { drawCircle(Color.White, 1.7f, Offset(x, y - r * 0.75f), alpha = alpha * 0.6f) }
        s.rotate(35f, Offset(x, y)) { drawRoundRect(Color.White, Offset(x - 2, y - r * 0.6f), Size(4f, r * 0.55f), CornerRadius(2f), alpha = alpha) }
    }
}
