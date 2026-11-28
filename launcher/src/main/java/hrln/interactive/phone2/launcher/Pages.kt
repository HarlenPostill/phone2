package hrln.interactive.phone2.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.Glyph
import hrln.interactive.phone2.designsystem.components.GlassPill
import hrln.interactive.phone2.designsystem.components.LiveStrip
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.RollingCount
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace

/** All: every app, with the pull-down hint under the bar and a fade into the bottom edge. */
@Composable
fun AllPage(apps: List<LaunchableApp>, host: BubbleHost, navBottom: Dp) {
    val vita = Phone2.vita
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(top = Spacing.s6).graphicsLayer { alpha = 0.55f },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s4, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(Mdi.chevronDown, vita.ink, Size.iconSmall - Spacing.s2)
            BasicText("Pull down to search", style = Phone2.type.vita.hint.copy(color = vita.ink))
        }
        HoneycombPager(apps, host, top = Size.gridTop, bottom = navBottom)
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(Size.liveStrip)
                .background(Brush.verticalGradient(listOf(vita.wallpaper.end.copy(alpha = 0f), vita.wallpaper.end))),
        )
    }
}

/**
 * Unread: "12 unread" and Mark all read, the apps with notifications, above the reverse sheet.
 * When everything is read it crossfades to "All caught up".
 */
@Composable
fun UnreadPage(apps: List<LaunchableApp>, unread: Int, host: BubbleHost, reserved: Dp, onMarkAllRead: () -> Unit) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    AnimatedContent(
        targetState = unread == 0,
        transitionSpec = { fadeIn(motion.tween(motion.duration.medium)) togetherWith fadeOut(motion.tween(motion.duration.short)) },
        label = "unread",
    ) { caughtUp ->
        if (caughtUp) {
            CaughtUp()
        } else {
            Box(Modifier.fillMaxSize()) {
                // The grid fills the page, so the summary row goes on top of it to stay tappable
                HoneycombPager(apps, host, top = Size.gridTopUnread, bottom = reserved + Spacing.s20)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.s24).padding(top = Spacing.s14).height(Size.pillSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RollingCount(unread, type.heading.copy(color = vita.ink))
                    BasicText(" unread", style = type.heading.copy(color = vita.ink), modifier = Modifier.weight(1f))
                    GlassPill(onClick = onMarkAllRead) {
                        Box(Modifier.padding(start = Spacing.s4)) { Glyph(Mdi.checkAll, vita.accent, Size.iconSmall) }
                        BasicText("Mark all read", style = type.body.copy(color = vita.accent, fontWeight = type.label.fontWeight))
                    }
                }
            }
        }
    }
}

/** "All caught up": the green check sphere (112) springs in. Scrollable so pull-to-search works. */
@Composable
private fun CaughtUp() {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, motion.spring.bouncy.spec()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = Size.sphereHero + Spacing.s32 + Spacing.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s14),
    ) {
        Sphere(
            SphereFace.Glyph(Mdi.checkBold, vita.success.brush),
            Size.sphereHero,
            Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
            drop = vita.success.end.copy(alpha = 0.35f),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            BasicText("All caught up", style = type.emptyTitle.copy(color = vita.ink))
            BasicText("New notifications show up here.", style = type.item.copy(color = vita.mute, fontSize = type.body.fontSize))
        }
    }
}

/**
 * A space (Talk, Listen, Go, Work, Play): its apps, a live strip on Listen, and edge hints naming
 * the neighbouring categories.
 */
@Composable
fun SpacePage(space: Space, apps: List<LaunchableApp>, host: BubbleHost, navBottom: Dp, index: Int, onJump: (Int) -> Unit) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    Box(Modifier.fillMaxSize()) {
        val strip = if (space == Space.Listen) apps.firstOrNull() else null
        if (apps.isEmpty()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = Size.sphereHero * 2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText("Nothing in ${space.label} yet", style = type.label.copy(color = vita.mute))
            }
        } else {
            HoneycombPager(apps, host, top = if (strip != null) Size.gridTopSpace else Size.gridTop, bottom = navBottom + Size.pill + Spacing.s24)
        }
        if (strip != null) {
            // Sample live item for this first pass (no media session access yet)
            LiveStrip(
                face = SphereFace.Icon(strip.icon),
                caption = "Now playing",
                title = "Dinner mix",
                detail = "${strip.label} · paused at 1:12",
                onClick = { host.onOpen(strip, null) },
                onPlay = { host.onOpen(strip, null) },
                modifier = Modifier.padding(horizontal = Spacing.s16).padding(top = Spacing.s14),
            )
        }
        val prev = Category.pages.getOrNull(index - 1)
        val next = Category.pages.getOrNull(index + 1)
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = navBottom + Spacing.s24 + Spacing.s4)
                .padding(horizontal = Spacing.s16)
                .graphicsLayer { alpha = 0.6f },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (prev != null) EdgeHint(prev.label, left = true) { onJump(index - 1) }
            Box(Modifier.weight(1f))
            if (next != null) EdgeHint(next.label, left = false) { onJump(index + 1) }
        }
    }
}

@Composable
private fun EdgeHint(label: String, left: Boolean, onClick: () -> Unit) {
    val vita = Phone2.vita
    Row(
        Modifier.clickable(onClick = onClick).padding(Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (left) Glyph(Mdi.chevronLeft, vita.ink, Size.iconSmall)
        BasicText(label, style = Phone2.type.vita.hint.copy(color = vita.ink, fontSize = Phone2.type.vita.badge.fontSize))
        if (!left) Glyph(Mdi.chevronRight, vita.ink, Size.iconSmall)
    }
}
