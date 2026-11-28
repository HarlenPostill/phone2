package hrln.interactive.phone2.launcher

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.Bubble
import hrln.interactive.phone2.designsystem.components.GlassPill
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** An open app space: the app, where its bubble was (root px), and its shortcuts. */
data class OpenSpace(val app: LaunchableApp, val anchor: Rect?, val shortcuts: List<AppShortcut>)

/** Where the shortcuts sit around the centre, in dp, for 1–4 shortcuts (app-space.md › Orbit layout). */
private fun spots(n: Int): List<Pair<Dp, Dp>> = when (n) {
    1 -> listOf(-Size.orbitSpread to -Size.orbitRise)
    2 -> listOf(-Size.orbitSpread to -Size.orbitRise, Size.orbitSpread to -Size.orbitRise)
    3 -> listOf(-Size.orbitSpread to -Size.orbitRise, Size.orbitSpread to -Size.orbitRise, Dp.Hairline to Size.orbitDrop + Spacing.s32)
    else -> listOf(
        -Size.orbitSpread to -Size.orbitRise, Size.orbitSpread to -Size.orbitRise,
        -Size.orbitSpread to Size.orbitDrop, Size.orbitSpread to Size.orbitDrop,
    )
}

/**
 * App space · Orbit (design/specs/app-space.md): over a veil, the tapped bubble moves to the
 * cluster centre and grows to `size/orbitBubble`; its shortcuts fly out around it one after another
 * on the bouncy spring, each with a name pill. Tapping the bubble again opens the app; tapping a
 * shortcut opens that; tapping outside closes. [top] / [bottom] keep the cluster clear of the
 * category bar and the navigation bar. [onClosed] runs once the close animation has finished.
 */
@Composable
fun OrbitSpace(
    space: OpenSpace,
    open: Boolean,
    badge: Int,
    top: Dp,
    bottom: Dp,
    onOpenApp: (Rect?) -> Unit,
    onShortcut: (AppShortcut, Rect?) -> Unit,
    onClose: () -> Unit,
    onClosed: () -> Unit,
) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    val density = LocalDensity.current
    val p = remember(space) { Animatable(0f) }
    val outs = remember(space) { space.shortcuts.map { Animatable(0f) } }
    LaunchedEffect(space, open) {
        coroutineScope {
            if (open) {
                launch { p.animateTo(1f, motion.spring.firm.spec()) }
                outs.forEachIndexed { i, a -> launch { delay(i * STAGGER_MS); a.animateTo(1f, motion.spring.bouncy.spec()) } }
            } else {
                launch { p.animateTo(0f, motion.spring.firm.spec()) }
                outs.forEach { a -> launch { a.animateTo(0f, motion.spring.firm.spec()) } }
            }
        }
        if (!open) onClosed()
    }

    val spots = remember(space) { spots(space.shortcuts.size) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // Cluster centre: the bubble's centre, moved inwards so every shortcut, label and the hint fit
        val center = with(density) {
            val anchor = space.anchor?.let { Offset(it.exactCenterX(), it.exactCenterY()) } ?: Offset(w / 2, h / 2)
            val margin = (Size.orbitSphere / 2 + Spacing.s24 + Spacing.s8).toPx()
            val left = maxOf(0f, -spots.minOf { it.first }.toPx()) + margin
            val right = maxOf(0f, spots.maxOf { it.first }.toPx()) + margin
            val maxUp = maxOf(0f, -spots.minOf { it.second }.toPx(), Size.orbitBubble.toPx() / 2)
            val maxDown = maxOf(spots.maxOf { it.second }.toPx(), Size.orbitBubble.toPx() / 2)
            val above = maxUp + (Size.orbitSphere / 2 + Spacing.s8).toPx() + top.toPx()
            val below = maxDown + (Size.orbitSphere / 2 + Size.pill + Size.pill + Spacing.s24).toPx() + bottom.toPx()
            Offset(
                if (left + right >= w) w / 2 else anchor.x.coerceIn(left, w - right),
                if (above + below >= h) h / 2 else anchor.y.coerceIn(above, h - below),
            )
        }
        val from = space.anchor?.let { Offset(it.exactCenterX(), it.exactCenterY()) } ?: center
        fun bubbleRect(d: Density): Rect = with(d) {
            val r = (Size.orbitBubble / 2).toPx()
            Rect((center.x - r).roundToInt(), (center.y - r).roundToInt(), (center.x + r).roundToInt(), (center.y + r).roundToInt())
        }

        // Veil over the home; tapping it closes the space
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p.value.coerceIn(0f, 1f) * 0.85f }
                .background(vita.veil)
                .clickable(remember { MutableInteractionSource() }, null, enabled = open, onClick = onClose),
        )

        // Shortcuts fly out from the centre
        space.shortcuts.forEachIndexed { i, sc ->
            val (dx, dy) = spots[i]
            val a = outs[i]
            Column(
                Modifier
                    .placeAt { Offset(center.x + dx.toPx() * a.value, center.y + dy.toPx() * a.value) }
                    .graphicsLayer {
                        val v = a.value
                        alpha = v.coerceIn(0f, 1f)
                        scaleX = lerp(0.3f, 1f, v.coerceAtLeast(0f)); scaleY = scaleX
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s6),
            ) {
                val rect = with(density) {
                    val r = (Size.orbitSphere / 2).toPx()
                    val x = center.x + dx.toPx()
                    val y = center.y + dy.toPx()
                    Rect((x - r).roundToInt(), (y - r).roundToInt(), (x + r).roundToInt(), (y + r).roundToInt())
                }
                Sphere(
                    SphereFace.Icon(sc.icon ?: space.app.icon),
                    Size.orbitSphere,
                    Modifier.clip(CircleShape).clickable(enabled = open) { onShortcut(sc, rect) },
                )
                GlassPill(onClick = { onShortcut(sc, rect) }, modifier = Modifier.widthIn(max = Size.orbitSpread)) {
                    BasicText(
                        sc.label, style = type.body.copy(color = vita.ink, fontWeight = type.label.fontWeight),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Spacing.s8),
                    )
                }
            }
        }

        // The bubble lifts to the centre and grows; tap it again to open
        Box(
            Modifier
                .placeAt(sphereCentred = false) { Offset(lerp(from.x, center.x, p.value), lerp(from.y, center.y, p.value)) }
                .graphicsLayer { val s = lerp(1f, Size.orbitBubble / Size.bubble, p.value); scaleX = s; scaleY = s },
        ) {
            Bubble(
                face = SphereFace.Icon(space.app.icon),
                badge = badge,
                selected = open,
                contentDescription = "Open ${space.app.label}",
                onClick = { onOpenApp(bubbleRect(density)) },
            )
        }

        // "Tap Instagram again to open"
        val hintY = with(density) {
            center.y + maxOf(spots.maxOf { it.second }.toPx(), (Size.orbitBubble / 2).toPx()) +
                (Size.orbitSphere / 2 + Size.pill + Spacing.s24).toPx()
        }
        GlassPill(
            onClick = { onOpenApp(bubbleRect(density)) },
            modifier = Modifier
                .placeAt(sphereCentred = false) { Offset(w / 2, hintY) }
                .graphicsLayer {
                    alpha = ((p.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    translationY = (1f - p.value) * Spacing.s14.toPx()
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
        ) {
            Sphere(SphereFace.Icon(space.app.icon), Size.sphereSmall)
            BasicText(
                buildAnnotatedString {
                    append("Tap ")
                    withStyle(SpanStyle(color = vita.ink, fontWeight = type.label.fontWeight)) { append(space.app.label) }
                    append(" again to open")
                },
                style = type.body.copy(color = vita.mute), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Places the content so its centre (or, for a column, its first child's centre: the sphere sits on
 * the point and the label hangs below) lands on [point], read at placement so animating it only
 * re-places. Takes the parent's full size so it can sit anywhere.
 */
private fun Modifier.placeAt(sphereCentred: Boolean = true, point: Density.() -> Offset): Modifier = layout { m, c ->
    val pl = m.measure(Constraints())
    layout(c.maxWidth, c.maxHeight) {
        val o = point()
        val y = if (sphereCentred) o.y - Size.orbitSphere.toPx() / 2 else o.y - pl.height / 2f
        pl.place((o.x - pl.width / 2f).roundToInt(), y.roundToInt())
    }
}

private const val STAGGER_MS = 40L
