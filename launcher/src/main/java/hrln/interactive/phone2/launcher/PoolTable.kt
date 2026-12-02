package hrln.interactive.phone2.launcher

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.lerp
import hrln.interactive.phone2.designsystem.Haptic
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.GlassPill
import hrln.interactive.phone2.designsystem.components.Glyph
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.PoolBall
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.glass
import hrln.interactive.phone2.designsystem.rememberHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A game of pool with the apps that were on screen (design/specs/pool.md). [home] is where each
 * app's bubble sits on Home (root px, at full size), in the same order as [apps].
 */
@Stable
class PoolSession(
    val apps: List<LaunchableApp>,
    val home: List<Offset>,
    /** Where each ball starts: the bubbles pulled together into a rack by the pinch. */
    val start: List<Offset>,
    startScale: Float,
) {
    /** The scale the balls and the home card come from, or go back to: the pinch's, then 1 on the way out. */
    var anchorScale by mutableFloatStateOf(startScale)

    /** 0 on Home → 1 on the table. */
    val shown = Animatable(0f)

    /** On the way back to Home: the balls stop where they are. */
    var leaving by mutableStateOf(false)
}

/**
 * The pool table over Home: felt, cushions and six pockets, the apps as balls, the cue ball and
 * cue, the aim guide and the power meter. Long-press for Leave / Rack again.
 */
@Composable
fun PoolTable(session: PoolSession, onLeave: () -> Unit) {
    val pool = Phone2.pool
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // White status and navigation icons over the felt, put back on the way out
    val view = androidx.compose.ui.platform.LocalView.current
    var restoreBars by remember { mutableStateOf({}) }
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val bars = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val status = bars?.isAppearanceLightStatusBars
        val nav = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        val restore: () -> Unit = {
            status?.let { bars.isAppearanceLightStatusBars = it }
            nav?.let { bars.isAppearanceLightNavigationBars = it }
            Unit
        }
        restoreBars = restore
        onDispose { restore() }
    }
    LaunchedEffect(session) {
        androidx.compose.runtime.snapshotFlow { session.leaving }.collect { if (it) restoreBars() }
    }

    val sounds = remember { PoolSounds(context.applicationContext) }
    LaunchedEffect(sounds) { withContext(Dispatchers.Default) { sounds.load() } }
    DisposableEffect(sounds) { onDispose { sounds.release() } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val table = rememberPoolTable(w, h)
        val sim = remember(session, table) { PoolSim(table, rackFor(session, table), density.density) }

        // Redraws: [frame] ticks when anything moved, so the balls' layers re-read their positions
        var frame by remember { mutableIntStateOf(0) }
        var moving by remember { mutableStateOf(false) }
        var shots by remember { mutableIntStateOf(0) }
        val potted = remember(sim) { mutableStateListOf<PoolBall>() }
        var aim by remember { mutableFloatStateOf(-PI.toFloat() / 2) }
        var power by remember { mutableFloatStateOf(0f) }
        val cleared = session.apps.isNotEmpty() && potted.size == session.apps.size && !moving

        LaunchedEffect(sim) {
            var last = 0L
            val heard = ArrayList<Triple<PoolSound, Float, Float>>()
            while (isActive) {
                androidx.compose.runtime.withFrameNanos { now ->
                    val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(1f / 30f)
                    last = now
                    if (session.leaving || dt == 0f || !sim.moving) return@withFrameNanos
                    heard.clear()
                    val dropped = sim.step(dt) { s, k, x -> heard += Triple(s, k, x) }
                    heard.sortedByDescending { it.second }.take(MAX_SOUNDS_PER_FRAME).forEach { (s, k, x) -> sounds.play(s, k, x / w * 2 - 1) }
                    for (b in dropped) {
                        if (b !== sim.cue) potted += b
                        haptics.perform(Haptic.Tick)
                    }
                    moving = sim.moving
                    frame++
                }
            }
        }

        fun shoot(p: Float) {
            sim.shoot(cos(aim), sin(aim), p) { s, k, x -> sounds.play(s, k, x / w * 2 - 1) }
            haptics.perform(Haptic.Confirm)
            shots++
            moving = true
            frame++
        }
        fun rack() {
            sim.rack()
            potted.clear()
            shots = 0
            aim = -PI.toFloat() / 2
            moving = false
            frame++
        }

        val shown: () -> Float = { session.shown.value }
        // The cue ball and the cue arrive last, and the cue hides while anything rolls
        val cueIn: () -> Float = { ((shown() - 0.5f) / 0.5f).coerceIn(0f, 1f) }
        val cueAlpha by animateFloatAsState(if (moving || cleared) 0f else 1f, motion.tween(motion.duration.short), label = "cue")

        // ── The table: wooden rails, cushions, felt, pockets, diamonds
        PoolTableArt(shown)

        // ── Aim + long-press: anywhere on the table that isn't the meter
        var menu by remember { mutableStateOf<Rect?>(null) }
        var menuOpen by remember { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(sim) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val slop = viewConfiguration.touchSlop
                        // true: let go; false: moved (a drag); null: held still (a long-press)
                        val outcome = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            var result = true
                            while (true) {
                                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                if (c == null || !c.pressed) break
                                if ((c.position - down.position).getDistance() > slop) { result = false; break }
                            }
                            result
                        }
                        when (outcome) {
                            null -> {
                                haptics.perform(Haptic.LongPress)
                                val r = (Size.bubble / 2).roundToPx()
                                val x = down.position.x.toInt()
                                val y = down.position.y.toInt()
                                menu = Rect(x - r, y - r, x + r, y + r)
                                menuOpen = true
                                do {
                                    val e = awaitPointerEvent()
                                    e.changes.forEach { it.consume() }
                                } while (e.changes.any { it.pressed })
                            }
                            false -> {
                                // Turn the cue by the change in the finger's angle around the cue ball
                                var prev = down.position
                                drag(down.id) { change ->
                                    if (!sim.moving && !session.leaving && session.shown.value >= 1f) {
                                        val c = Offset(sim.cue.x, sim.cue.y)
                                        val a0 = atan2(prev.y - c.y, prev.x - c.x)
                                        val a1 = atan2(change.position.y - c.y, change.position.x - c.x)
                                        var d = a1 - a0
                                        if (d > PI) d -= 2 * PI.toFloat()
                                        if (d < -PI) d += 2 * PI.toFloat()
                                        aim += d
                                    }
                                    prev = change.position
                                    change.consume()
                                }
                            }
                            true -> Unit
                        }
                    }
                },
        )

        // ── The balls: the bubbles shrink from where they were on Home to their spots on the table
        val cueFace = remember(pool) { SphereFace.Solid(pool.cueBall.brush) }
        val half = with(density) { (Size.bubble / 2).toPx() }
        // Where each ball is drawn right now: centre, scale and alpha
        val look = FloatArray(4)
        fun place(b: PoolBall): FloatArray {
            val p = shown()
            // Sinking: slides to the pocket's centre, shrinks and fades
            val f = if (b.potted) b.fall else 0f
            val x = if (b.potted) lerp(b.dropX, b.pocketX, f) else b.x
            val y = if (b.potted) lerp(b.dropY, b.pocketY, f) else b.y
            val onTable = Size.poolZoom * (1f - 0.55f * f)
            if (b === sim.cue) {
                val k = cueIn()
                look[0] = x; look[1] = y
                look[2] = onTable * motion.easing.emphasized.transform(k)
                look[3] = k * (1f - f)
            } else {
                val s = session.anchorScale
                // Coming in it's already on its rack spot; going out it heads home with its bubble
                val from = if (session.leaving) session.home[b.id - 1] else session.start[b.id - 1]
                look[0] = lerp(from.x, x, p)
                look[1] = lerp(from.y, y, p)
                look[2] = lerp(s, onTable, p)
                look[3] = p * (1f - f)
            }
            return look
        }
        // Their shadows on the cloth, under the lamp: soft, a little below each ball
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION") frame
            val p = shown()
            if (p <= 0f) return@Canvas
            for (b in sim.balls) {
                val (x, y, sc, a) = place(b)
                if (a <= 0f) continue
                val r = half * sc
                val c = Offset(x + r * 0.12f, y + r * 0.38f)
                drawOval(
                    Brush.radialGradient(0f to pool.shadow, 0.55f to pool.shadow.copy(alpha = pool.shadow.alpha * 0.55f), 1f to Color.Transparent, center = c, radius = r * 1.2f),
                    topLeft = Offset(c.x - r * 1.2f, c.y - r * 0.95f),
                    size = androidx.compose.ui.geometry.Size(r * 2.4f, r * 1.9f),
                    alpha = a * p,
                )
            }
        }
        sim.balls.forEach { b ->
            key(b.id) {
                val face = if (b === sim.cue) cueFace else remember(b.id) { SphereFace.Icon(session.apps[b.id - 1].icon) }
                PoolBall(
                    face,
                    Modifier.graphicsLayer {
                        @Suppress("UNUSED_EXPRESSION") frame
                        val (x, y, sc, a) = place(b)
                        translationX = x - half
                        translationY = y - half
                        scaleX = sc
                        scaleY = sc
                        alpha = a
                    },
                )
            }
        }

        // ── Aim guide and cue, over the balls
        val guideDash = with(density) { PathEffect.dashPathEffect(floatArrayOf(Spacing.s6.toPx(), Spacing.s6.toPx())) }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = cueIn() * cueAlpha }) {
            @Suppress("UNUSED_EXPRESSION") frame
            if (sim.cue.potted) return@Canvas
            val dir = Offset(cos(aim), sin(aim))
            drawGuide(sim, dir, pool.guide, guideDash)
            drawCue(Offset(sim.cue.x, sim.cue.y), dir, table.ballR, power, pool)
        }

        // ── Top rail: the potted apps and the shot count
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = statusTop)
                .height(Size.poolTopRail - Size.poolCushion)
                // Clear of the top corner pockets
                .padding(horizontal = Size.poolRail + Size.poolPocket / 2 + Spacing.s4)
                .graphicsLayer { alpha = shown() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).height(Size.sphereSmall)) {
                potted.forEachIndexed { i, b ->
                    key(b.id) {
                        val pop = remember { Animatable(0f) }
                        LaunchedEffect(Unit) { pop.animateTo(1f, motion.spring.bouncy.spec()) }
                        Box(
                            Modifier
                                .offset(x = (Size.sphereSmall - Spacing.s8) * i)
                                .size(Size.sphereSmall)
                                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                                .drawBehind {
                                    val r = size.width / 2
                                    drawOval(
                                        Brush.radialGradient(0f to pool.shadow, 1f to Color.Transparent, center = Offset(r, r * 1.45f), radius = r * 1.1f),
                                        topLeft = Offset(-r * 0.1f, r * 0.75f), size = androidx.compose.ui.geometry.Size(r * 2.2f, r * 1.4f),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            PoolBall(
                                SphereFace.Icon(session.apps[b.id - 1].icon),
                                Modifier.graphicsLayer { scaleX = Size.sphereSmall / Size.bubble; scaleY = scaleX },
                            )
                        }
                    }
                }
            }
            // An engraved brass plate on the rail
            Box(
                Modifier
                    .clip(RoundedCornerShape(Spacing.s4))
                    .background(Brush.verticalGradient(listOf(pool.brass.start, pool.brass.end)))
                    .border(Size.rimThin, pool.ebony.copy(alpha = 0.6f), RoundedCornerShape(Spacing.s4))
                    .padding(horizontal = Spacing.s10, vertical = Spacing.s4),
            ) {
                BasicText(
                    "SHOTS $shots",
                    style = type.label.copy(
                        color = pool.ebony,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                        shadow = androidx.compose.ui.graphics.Shadow(pool.brass.start, Offset(0f, 1.5f), 0f),
                    ),
                )
            }
        }

        // ── Power meter: drag down to pull the cue back, let go to shoot
        val quarter = remember { intArrayOf(0) }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Size.poolRail + Size.poolCushion + Spacing.s8, bottom = navBottom + Size.poolRail + Size.poolCushion + Size.poolPocket / 2 + Spacing.s16)
                .size(Size.poolMeter, Size.poolMeterHeight)
                .graphicsLayer { alpha = shown() * lerp(0.55f, 1f, cueAlpha) }
                .drawBehind { drawMeter(power, pool) }
                .pointerInput(sim) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val ready = !sim.moving && !session.leaving && !sim.cue.potted
                        quarter[0] = 0
                        drag(down.id) { c ->
                            c.consume()
                            if (!ready) return@drag
                            power = ((c.position.y - down.position.y) / size.height).coerceIn(0f, 1f)
                            val q = (power * 4).toInt()
                            if (q != quarter[0]) { haptics.perform(Haptic.Tick); quarter[0] = q }
                        }
                        if (ready && power > MIN_POWER) shoot(power)
                        power = 0f
                    }
                },
        )

        // ── Cleared: every app potted
        if (cleared && !session.leaving) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s16),
            ) {
                BasicText("Cleared in $shots shots", style = type.title.copy(color = pool.sight))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                    GlassPill(onClick = ::rack) {
                        Box(Modifier.padding(start = Spacing.s4)) { Glyph(Mdi.refresh, vita.accent, Size.iconSmall) }
                        BasicText("Rack again", style = type.body.copy(color = vita.accent, fontWeight = type.label.fontWeight))
                    }
                    GlassPill(onClick = onLeave) {
                        Box(Modifier.padding(start = Spacing.s4)) { Glyph(Mdi.home, vita.accent, Size.iconSmall) }
                        BasicText("Leave", style = type.body.copy(color = vita.accent, fontWeight = type.label.fontWeight))
                    }
                }
            }
        }

        // ── Long-press: the orbit, round the cue ball, with Leave and Rack again
        val actions = remember(vita) {
            listOf(
                AppShortcut("leave", "Leave", SphereFace.Glyph(Mdi.home, vita.badge.brush)) { onLeave() },
                AppShortcut("rack", "Rack again", SphereFace.Glyph(Mdi.refresh, vita.badge.brush)) { rack() },
            )
        }
        BackHandler(enabled = menuOpen) { menuOpen = false }
        menu?.let { anchor ->
            OrbitSpace(
                face = cueFace,
                label = "Back to the table",
                anchor = anchor,
                shortcuts = actions,
                open = menuOpen,
                badge = 0,
                top = statusTop,
                bottom = navBottom,
                onOpenApp = { menuOpen = false },
                onShortcut = { sc, r -> menuOpen = false; sc.open(r) },
                onClose = { menuOpen = false },
                onClosed = { if (!menuOpen) menu = null },
            )
        }
    }
}

/** The table's geometry for a screen of [w] × [h] px. */
@Composable
private fun rememberPoolTable(w: Float, h: Float): PoolTableGeometry {
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(w, h, statusTop, navBottom, density) {
        with(density) {
            PoolTableGeometry(
                left = (Size.poolRail + Size.poolCushion).toPx(),
                top = (statusTop + Size.poolTopRail).toPx(),
                right = w - (Size.poolRail + Size.poolCushion).toPx(),
                bottom = h - (navBottom + Size.poolRail + Size.poolCushion).toPx(),
                ballR = (Size.bubble * Size.poolZoom / 2).toPx(),
                cornerR = (Size.poolPocket / 2).toPx(),
                sideR = (Size.poolPocketSide / 2).toPx(),
                pocketBack = Size.poolCushion.toPx() * 0.6f,
            )
        }
    }
}

/**
 * The table itself, without balls or controls: rails, cushions, felt, pockets and diamonds, drawn
 * once and cached, at [alpha]. Home draws it under the bubbles as a pinch fades it in.
 */
@Composable
fun PoolTableArt(alpha: () -> Float) {
    val pool = Phone2.pool
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val table = rememberPoolTable(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha() }
                .drawWithCache {
                    val look = TableLook(this, table, pool)
                    onDrawBehind { drawTable(table, pool, look) }
                },
        )
    }
}

/**
 * How tightly the pinch packs the honeycomb into a rack: neighbours end a ball width apart plus 4%
 * (the honeycomb's neighbours are a column pitch apart).
 */
val PoolRackPack: Float = Size.bubble.value * Size.poolZoom * 1.04f / Size.bubbleColumnPitch.value

private const val MAX_SOUNDS_PER_FRAME = 6
private const val MIN_POWER = 0.04f

/**
 * The balls for a new game: each app where its bubble is on Home (kept inside the cushions), and
 * the cue ball on the head spot, or the nearest spot to it that's clear of them.
 */
private fun rackFor(session: PoolSession, t: PoolTableGeometry): List<PoolBall> {
    val r = t.ballR
    val apps = session.start.mapIndexed { i, p ->
        PoolBall(i + 1, p.x.coerceIn(t.left + r, t.right - r), p.y.coerceIn(t.top + r, t.bottom - r))
    }
    fun clear(x: Float, y: Float) = apps.none { hypot(it.x - x, it.y - y) < r * 2.2f }
    var best = Offset(t.headX, t.headY)
    if (!clear(best.x, best.y)) {
        var bestD = Float.MAX_VALUE
        var y = t.top + r
        while (y <= t.bottom - r) {
            var x = t.left + r
            while (x <= t.right - r) {
                val d = hypot(x - t.headX, (y - t.headY) * 0.7f)
                if (d < bestD && clear(x, y)) { bestD = d; best = Offset(x, y) }
                x += r / 2
            }
            y += r / 2
        }
    }
    return listOf(PoolBall(0, best.x, best.y)) + apps
}

/**
 * The table's fixed art, built once per size (drawWithCache): wood grain paths per rail, the
 * cushions as jawed trapezoids, and a tiled cloth texture for the felt.
 */
private class TableLook(d: androidx.compose.ui.unit.Density, t: PoolTableGeometry, pool: hrln.interactive.phone2.designsystem.PoolColors) {
    val cushionPx = with(d) { Size.poolCushion.toPx() }
    val railPx = with(d) { Size.poolRail.toPx() }
    val unit = with(d) { Spacing.s2.toPx() } / 2 // 1 dp

    /** Rails, each as (its rect, horizontal?) — top and bottom run across, the sides run down. */
    val rails: List<Pair<androidx.compose.ui.geometry.Rect, Boolean>>

    /** Grain lines for each rail, with their alphas. */
    val grain: List<List<Pair<Path, Float>>>

    /** Cushion segments: (polygon, nose start, nose end, outward normal). */
    val cushions: List<Cushion>

    val cloth: Brush

    class Cushion(val shape: Path, val a: Offset, val b: Offset, val out: Offset)

    init {
        val outerL = t.left - cushionPx
        val outerR = t.right + cushionPx
        val outerT = t.top - cushionPx
        val outerB = t.bottom + cushionPx
        rails = listOf(
            androidx.compose.ui.geometry.Rect(0f, 0f, outerR + railPx * 4, outerT) to true,
            androidx.compose.ui.geometry.Rect(0f, outerB, outerR + railPx * 4, outerB + railPx * 6) to true,
            androidx.compose.ui.geometry.Rect(0f, 0f, outerL, outerB + railPx * 6) to false,
            androidx.compose.ui.geometry.Rect(outerR, 0f, outerR + railPx * 4, outerB + railPx * 6) to false,
        )
        val rnd = kotlin.random.Random(42)
        grain = rails.map { (r, across) ->
            val length = if (across) r.width else r.height
            val depth = if (across) r.height else r.width
            val lines = (depth / (unit * 2.6f)).toInt().coerceAtLeast(4)
            (0 until lines).map { i ->
                val base = depth * (i + rnd.nextFloat() * 0.6f) / lines
                val amp = unit * (0.6f + rnd.nextFloat() * 2.2f)
                val freq = 0.004f + rnd.nextFloat() * 0.01f
                val phase = rnd.nextFloat() * 6.28f
                val path = Path()
                var u = 0f
                val step = unit * 10
                while (u <= length + step) {
                    // Gentle waves with an occasional knot-like swell
                    val v = base + sin(u * freq + phase) * amp + sin(u * freq * 3.7f + phase * 2) * amp * 0.35f
                    val p = if (across) Offset(r.left + u, r.top + v) else Offset(r.left + v, r.top + u)
                    if (u == 0f) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    u += step
                }
                path to (0.08f + rnd.nextFloat() * 0.22f)
            }
        }
        // Cushions: the nose runs along the play area between pocket mouths; the base along the
        // rail reaches further towards each pocket, so the ends slant into jaws
        val jaw = cushionPx * 1.25f
        fun cushion(a: Offset, b: Offset, out: Offset): Cushion {
            val along = Offset(b.x - a.x, b.y - a.y).let { it / it.getDistance() }
            val shape = Path().apply {
                moveTo(a.x, a.y); lineTo(b.x, b.y)
                val bb = b + out * cushionPx + along * jaw
                val ab = a + out * cushionPx - along * jaw
                lineTo(bb.x, bb.y); lineTo(ab.x, ab.y); close()
            }
            return Cushion(shape, a, b, out)
        }
        val cg = t.cornerGap
        val sg = t.sideGap
        cushions = listOf(
            cushion(Offset(t.left + cg, t.top), Offset(t.right - cg, t.top), Offset(0f, -1f)),
            cushion(Offset(t.left + cg, t.bottom), Offset(t.right - cg, t.bottom), Offset(0f, 1f)),
            cushion(Offset(t.left, t.top + cg), Offset(t.left, t.midY - sg), Offset(-1f, 0f)),
            cushion(Offset(t.left, t.midY + sg), Offset(t.left, t.bottom - cg), Offset(-1f, 0f)),
            cushion(Offset(t.right, t.top + cg), Offset(t.right, t.midY - sg), Offset(1f, 0f)),
            cushion(Offset(t.right, t.midY + sg), Offset(t.right, t.bottom - cg), Offset(1f, 0f)),
        )
        // Cloth: fine speckle, lighter and darker fibres, tiled
        val n = 96
        val px = IntArray(n * n)
        for (i in px.indices) {
            val v = rnd.nextFloat()
            px[i] = when {
                v < 0.18f -> android.graphics.Color.argb((rnd.nextFloat() * 26).toInt(), 255, 255, 255)
                v < 0.40f -> android.graphics.Color.argb((rnd.nextFloat() * 34).toInt(), 0, 0, 0)
                else -> 0
            }
        }
        val bmp = android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888)
        cloth = androidx.compose.ui.graphics.ShaderBrush(
            androidx.compose.ui.graphics.ImageShader(bmp.asImageBitmap(), androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated),
        )
    }
}

/** Mahogany rails with grain and a rounded bevel, the felt under its lamp, jawed cushions, leather-lined pockets and pearl diamonds. */
private fun DrawScope.drawTable(t: PoolTableGeometry, pool: hrln.interactive.phone2.designsystem.PoolColors, look: TableLook) {
    val black = Color.Black
    val white = Color.White
    val u = look.unit
    // ── Wood: each rail rounded across its width (dark edges, lit crown), then its grain
    look.rails.forEachIndexed { i, (r, across) ->
        val inner = when (i) { 0 -> r.bottom; 1 -> r.top; 2 -> r.right; else -> r.left }
        val outer = when (i) { 0 -> r.top; 1 -> r.bottom; 2 -> r.left; else -> r.right }
        // The crown sits nearer the inside edge, as on a real rail
        val crown = lerp(outer, inner, 0.62f)
        val stops = arrayOf(0f to pool.wood.end, 0.55f to pool.wood.start, 0.85f to lerp(pool.wood.start, pool.wood.end, 0.35f), 1f to pool.wood.end)
        val brush = if (across) Brush.verticalGradient(*stops, startY = outer, endY = inner) else Brush.horizontalGradient(*stops, startX = outer, endX = inner)
        drawRect(brush, r.topLeft, r.size)
        clipRect(r.left, r.top, r.right, r.bottom) {
            look.grain[i].forEach { (path, a) -> drawPath(path, pool.woodGrain, alpha = a, style = Stroke(u * 0.8f)) }
            // A soft sheen along the crown
            val sheen = if (across) Brush.verticalGradient(0f to white.copy(alpha = 0f), 0.5f to white.copy(alpha = 0.16f), 1f to white.copy(alpha = 0f), startY = crown - u * 6, endY = crown + u * 6)
            else Brush.horizontalGradient(0f to white.copy(alpha = 0f), 0.5f to white.copy(alpha = 0.16f), 1f to white.copy(alpha = 0f), startX = crown - u * 6, endX = crown + u * 6)
            drawRect(sheen, r.topLeft, r.size)
        }
    }
    // Bevel where the wood meets the cushions: a lit lip, then shadow
    val edge = androidx.compose.ui.geometry.Rect(t.left - look.cushionPx, t.top - look.cushionPx, t.right + look.cushionPx, t.bottom + look.cushionPx)
    drawRect(pool.woodEdge.copy(alpha = 0.55f), edge.topLeft - Offset(u, u), androidx.compose.ui.geometry.Size(edge.width + u * 2, edge.height + u * 2), style = Stroke(u * 1.2f))
    drawRect(black.copy(alpha = 0.5f), edge.topLeft, edge.size, style = Stroke(u))

    // ── Felt, running under the cushions into the pocket mouths: lamp-lit, clothy, vignetted
    val feltTopLeft = edge.topLeft
    val feltSize = edge.size
    val c = Offset((t.left + t.right) / 2, (t.top + t.bottom) / 2 - (t.bottom - t.top) * 0.08f)
    val reach = hypot(t.right - t.left, t.bottom - t.top) / 2
    drawRect(Brush.radialGradient(0f to lerp(pool.felt.start, white, 0.06f), 0.55f to pool.felt.start, 1f to pool.felt.end, center = c, radius = reach), feltTopLeft, feltSize)
    drawRect(look.cloth, feltTopLeft, feltSize)
    drawRect(Brush.radialGradient(0.6f to black.copy(alpha = 0f), 1f to black.copy(alpha = 0.28f), center = c, radius = reach * 1.05f), feltTopLeft, feltSize)

    // ── Pocket throats darken the cloth and cushions around each pocket
    for (p in t.pockets) drawCircle(Brush.radialGradient(0.5f to black.copy(alpha = 0.6f), 1f to black.copy(alpha = 0f), center = Offset(p.x, p.y), radius = p.r * 1.9f), p.r * 1.9f, Offset(p.x, p.y))

    // ── Cushions: rubber under cloth, lit along the nose, with their shadow on the bed
    for (k in look.cushions) {
        // Shadow cast inwards onto the felt
        val inward = Offset(-k.out.x, -k.out.y)
        val sA = k.a; val sB = k.b
        val shadowW = u * 7
        val sPath = Path().apply {
            moveTo(sA.x, sA.y); lineTo(sB.x, sB.y)
            val b2 = sB + inward * shadowW; val a2 = sA + inward * shadowW
            lineTo(b2.x, b2.y); lineTo(a2.x, a2.y); close()
        }
        drawPath(sPath, Brush.linearGradient(0f to black.copy(alpha = 0.38f), 1f to black.copy(alpha = 0f), start = sA, end = sA + inward * shadowW))
        drawPath(k.shape, Brush.linearGradient(0f to pool.cushion.start, 0.35f to lerp(pool.cushion.start, pool.cushion.end, 0.4f), 1f to pool.cushion.end, start = k.a, end = k.a + k.out * look.cushionPx))
        drawPath(k.shape, look.cloth)
        drawLine(pool.cushionEdge.copy(alpha = 0.75f), k.a + k.out * u, k.b + k.out * u, u * 1.2f)
    }

    // ── Pockets: a leather liner on the rail, then the hole, deeper towards its far side
    for (p in t.pockets) {
        val o = Offset(p.x, p.y)
        val liner = p.r + u * 4
        drawCircle(Brush.radialGradient(0f to lerp(pool.leather, white, 0.18f), 1f to pool.leather, center = o - Offset(liner, liner) * 0.35f, radius = liner * 1.6f), liner, o)
        drawCircle(pool.woodEdge.copy(alpha = 0.25f), liner, o, style = Stroke(u))
        drawCircle(pool.pocket, p.r, o)
        // Depth: the inner wall catches a little light on the near (lower) side
        drawCircle(Brush.radialGradient(0.55f to Color.Transparent, 1f to lerp(pool.leather, white, 0.12f).copy(alpha = 0.7f), center = o - Offset(0f, p.r * 0.18f), radius = p.r * 1.05f), p.r, o)
        drawCircle(Brush.radialGradient(0f to black, 0.7f to black.copy(alpha = 0.6f), 1f to Color.Transparent, center = o - Offset(0f, p.r * 0.12f), radius = p.r * 0.85f), p.r, o)
    }

    // ── Diamonds: mother-of-pearl, three between each pair of pockets on the side and bottom rails
    val railMid = look.cushionPx + look.railPx / 2
    fun diamond(at: Offset, across: Boolean) {
        val a = u * 3.2f
        val b = u * 5.5f
        val (dx, dy) = if (across) a to b else b to a
        val path = Path().apply { moveTo(at.x, at.y - dy); lineTo(at.x + dx, at.y); lineTo(at.x, at.y + dy); lineTo(at.x - dx, at.y); close() }
        translate(0f, u) { drawPath(path, black.copy(alpha = 0.35f)) }
        drawPath(path, Brush.linearGradient(listOf(pool.diamond.start, pool.diamond.end), start = Offset(at.x - dx, at.y - dy), end = Offset(at.x + dx, at.y + dy)))
        drawPath(path, black.copy(alpha = 0.35f), style = Stroke(u * 0.5f))
    }
    for (k in 1..3) {
        val f = k / 4f
        for (x in listOf(t.left - railMid, t.right + railMid)) {
            diamond(Offset(x, lerp(t.top, t.midY, f)), across = false)
            diamond(Offset(x, lerp(t.midY, t.bottom, f)), across = false)
        }
        diamond(Offset(lerp(t.left, t.right, f), t.bottom + railMid), across = true)
    }
}

/** The power meter: a groove cut in the rail, the power glowing in it, and a brass knob you pull down. */
private fun DrawScope.drawMeter(power: Float, pool: hrln.interactive.phone2.designsystem.PoolColors) {
    val black = Color.Black
    val white = Color.White
    val w = size.width
    val h = size.height
    val u = Spacing.s2.toPx() / 2
    val r = CornerRadius(w / 2)
    // Housing: a wooden surround with a lit lower lip, the groove sunk into it
    drawRoundRect(Brush.horizontalGradient(listOf(pool.wood.end, pool.wood.start, pool.wood.end)), cornerRadius = r)
    drawRoundRect(pool.woodEdge.copy(alpha = 0.5f), cornerRadius = r, style = Stroke(u))
    val inset = u * 6
    val gw = w - inset * 2
    val gr = CornerRadius(gw / 2)
    val gTop = Offset(inset, inset)
    val gSize = androidx.compose.ui.geometry.Size(gw, h - inset * 2)
    drawRoundRect(pool.groove, gTop, gSize, gr)
    // Inner shadow: dark from the top and the sides
    drawRoundRect(Brush.verticalGradient(0f to black.copy(alpha = 0.7f), 0.18f to black.copy(alpha = 0f), startY = gTop.y, endY = gTop.y + gSize.height), gTop, gSize, gr)
    drawRoundRect(Brush.horizontalGradient(0f to black.copy(alpha = 0.5f), 0.3f to black.copy(alpha = 0f), 0.7f to black.copy(alpha = 0f), 1f to black.copy(alpha = 0.5f), startX = gTop.x, endX = gTop.x + gw), gTop, gSize, gr)
    // The knob's travel and the power filling the groove behind it
    val kr = gw / 2 + u * 3
    val travel = gSize.height - gw
    val ky = gTop.y + gw / 2 + travel * power
    if (power > 0f) {
        val fillTop = gTop + Offset(u * 2, u * 2)
        val fillSize = androidx.compose.ui.geometry.Size(gw - u * 4, ky - fillTop.y)
        drawRoundRect(Brush.verticalGradient(listOf(pool.power.start, pool.power.end), startY = gTop.y, endY = gTop.y + gSize.height), fillTop, fillSize, CornerRadius(fillSize.width / 2))
        drawRoundRect(Brush.horizontalGradient(0f to white.copy(alpha = 0f), 0.35f to white.copy(alpha = 0.45f), 0.6f to white.copy(alpha = 0f)), fillTop, fillSize, CornerRadius(fillSize.width / 2))
    }
    // Quarter marks engraved beside the groove
    for (q in 1..3) {
        val y = gTop.y + gw / 2 + travel * q / 4f
        drawLine(black.copy(alpha = 0.55f), Offset(u * 1.5f, y), Offset(inset - u * 1.5f, y), u)
        drawLine(pool.woodEdge.copy(alpha = 0.4f), Offset(u * 1.5f, y + u), Offset(inset - u * 1.5f, y + u), u)
    }
    // Brass knob: its shadow, then a domed, polished cap
    val k = Offset(w / 2, ky)
    drawCircle(Brush.radialGradient(0f to black.copy(alpha = 0.55f), 1f to Color.Transparent, center = k + Offset(0f, kr * 0.35f), radius = kr * 1.35f), kr * 1.35f, k + Offset(0f, kr * 0.35f))
    drawCircle(Brush.radialGradient(0f to pool.brass.start, 0.6f to lerp(pool.brass.start, pool.brass.end, 0.55f), 1f to pool.brass.end, center = k - Offset(kr * 0.3f, kr * 0.35f), radius = kr * 1.4f), kr, k)
    drawCircle(black.copy(alpha = 0.45f), kr, k, style = Stroke(u))
    // Knurled ring and a hot spot
    drawCircle(black.copy(alpha = 0.18f), kr * 0.62f, k, style = Stroke(u * 1.2f))
    val spot = k - Offset(kr * 0.32f, kr * 0.38f)
    drawCircle(Brush.radialGradient(0f to white, 1f to white.copy(alpha = 0f), center = spot, radius = kr * 0.32f), kr * 0.32f, spot)
}

/** The dashed line to the first thing the cue ball would touch, a ghost ball there, and the object ball's line. */
private fun DrawScope.drawGuide(sim: PoolSim, dir: Offset, color: Color, dash: PathEffect) {
    val a = sim.aim(dir.x, dir.y)
    val r = sim.table.ballR
    val from = Offset(sim.cue.x, sim.cue.y) + dir * r
    val contact = Offset(a.contactX, a.contactY)
    val stroke = Size.rimThin.toPx() * 1.5f
    if ((contact - from).getDistance() > 0f && (contact - Offset(sim.cue.x, sim.cue.y)).getDistance() > r) {
        drawLine(color, from, contact - dir * r, stroke, pathEffect = dash)
    }
    drawCircle(color, r, contact, style = Stroke(stroke))
    val target = a.target ?: return
    val o = Offset(target.x, target.y)
    val td = Offset(a.targetDirX, a.targetDirY)
    drawLine(color, o + td * (r * 1.15f), o + td * (r * 3.5f), stroke * 1.5f, pathEffect = dash)
}

/**
 * The cue, tip to butt: leather tip (chalked), ivory ferrule, maple shaft, steel joint, a maple
 * forearm with an ebony point, linen wrap between steel rings, ebony sleeve and a rubber bumper.
 * Every part is shaded round like a cylinder under the lamp, and the whole cue casts a soft
 * shadow on the cloth. It's pulled back from the ball by [power].
 */
private fun DrawScope.drawCue(ball: Offset, dir: Offset, r: Float, power: Float, pool: hrln.interactive.phone2.designsystem.PoolColors) {
    val u = Spacing.s2.toPx() / 2
    val length = Size.poolCue.toPx()
    val tip = ball - dir * (r + u * 4 + power * length * 0.2f)
    val n = Offset(-dir.y, dir.x)
    val tw = Size.poolCueTip.toPx() / 2
    val bw = Size.poolCueButt.toPx() / 2
    fun at(d: Float) = tip - dir * d
    fun half(d: Float) = lerp(tw, bw, (d / length).coerceIn(0f, 1f))
    fun quad(d0: Float, d1: Float): Path = Path().apply {
        val a = at(d0); val b = at(d1); val ha = half(d0); val hb = half(d1)
        moveTo(a.x + n.x * ha, a.y + n.y * ha)
        lineTo(b.x + n.x * hb, b.y + n.y * hb)
        lineTo(b.x - n.x * hb, b.y - n.y * hb)
        lineTo(a.x - n.x * ha, a.y - n.y * ha)
        close()
    }
    // Shadow on the cloth: the whole cue, blurred, offset away from the lamp
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = pool.shadow.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(u * 5, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val path = quad(0f, length).asAndroidPath()
        path.offset(u * 4, u * 9)
        canvas.nativeCanvas.drawPath(path, paint)
    }
    val black = Color.Black
    val white = Color.White
    /** One part: its colour, then round shading across it (dark edges, a lamp highlight off-centre). */
    fun part(d0: Float, d1: Float, fill: Brush) {
        val p = quad(d0, d1)
        drawPath(p, fill)
        val mid = at((d0 + d1) / 2)
        val hw = (half(d0) + half(d1)) / 2
        drawPath(
            p,
            Brush.linearGradient(
                0f to black.copy(alpha = 0.5f), 0.22f to black.copy(alpha = 0.05f), 0.34f to white.copy(alpha = 0.55f),
                0.46f to white.copy(alpha = 0f), 0.78f to black.copy(alpha = 0.12f), 1f to black.copy(alpha = 0.55f),
                start = mid + n * hw, end = mid - n * hw,
            ),
        )
    }
    fun solid(c: Color) = androidx.compose.ui.graphics.SolidColor(c)
    val joint = length * 0.52f
    val forearmEnd = length * 0.78f
    val wrapEnd = length * 0.92f
    val ring = u * 2
    part(0f, u * 4, solid(pool.chalk))
    part(u * 4, u * 13, solid(pool.ferrule))
    part(u * 13, joint, Brush.linearGradient(listOf(pool.cue.start, lerp(pool.cue.start, pool.cue.end, 0.4f)), start = at(u * 13), end = at(joint)))
    part(joint, joint + u * 6, Brush.linearGradient(listOf(pool.metal.start, pool.metal.end, pool.metal.start), start = at(joint), end = at(joint + u * 6)))
    part(joint + u * 6, forearmEnd, solid(pool.cue.end))
    // Ebony point: a long triangle from the sleeve towards the joint, edged in a lighter veneer
    val pointTip = lerp(joint + u * 6, forearmEnd, 0.18f)
    val point = Path().apply {
        val a = at(pointTip); val b = at(forearmEnd); val hb = half(forearmEnd)
        moveTo(a.x, a.y)
        lineTo(b.x + n.x * hb, b.y + n.y * hb)
        lineTo(b.x - n.x * hb, b.y - n.y * hb)
        close()
    }
    drawPath(point, pool.ebony)
    drawPath(point, pool.ferrule.copy(alpha = 0.55f), style = Stroke(u * 0.8f))
    part(forearmEnd, forearmEnd + ring, Brush.linearGradient(listOf(pool.metal.start, pool.metal.end), start = at(forearmEnd), end = at(forearmEnd + ring)))
    part(forearmEnd + ring, wrapEnd, solid(pool.wrap))
    // Linen wrap: fine cross-hatching
    var d = forearmEnd + ring + u * 1.5f
    var odd = false
    while (d < wrapEnd - u) {
        val hw = half(d)
        val a = at(d) + n * hw
        val b = at(d + u * 1.2f) - n * hw
        drawLine(if (odd) white.copy(alpha = 0.10f) else black.copy(alpha = 0.25f), a, b, u * 0.7f)
        d += u * 1.6f
        odd = !odd
    }
    part(wrapEnd, wrapEnd + ring, Brush.linearGradient(listOf(pool.metal.start, pool.metal.end), start = at(wrapEnd), end = at(wrapEnd + ring)))
    part(wrapEnd + ring, length - u * 4, solid(pool.ebony))
    part(length - u * 4, length, solid(pool.pocket))
}

