package hrln.interactive.phone2.launcher

import android.graphics.Rect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import hrln.interactive.phone2.designsystem.Haptic
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.rememberHaptics
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.Bubble
import hrln.interactive.phone2.designsystem.components.PageDots
import hrln.interactive.phone2.designsystem.components.SphereFace
import kotlin.math.floor
import kotlin.math.roundToInt

/** What the grid needs from the home screen for each bubble. */
class BubbleHost(
    val badge: (LaunchableApp) -> Int,
    val onOpen: (LaunchableApp, Rect?) -> Unit,
    /** Long-press: the app's system actions (App info, Notifications…) in the orbit. */
    val onLongPress: (LaunchableApp, Rect?) -> Unit,
    /** The app whose orbit is open: its bubble is drawn by the orbit, so the grid hides it. */
    val orbitKey: () -> String? = { null },
)

/** Rows alternate 3 and 2 bubbles. */
private fun appsFor(rows: Int) = (0 until rows).sumOf { if (it % 2 == 0) 3 else 2 }

/**
 * Vertically paged honeycomb (home.md › Bubbles): 84 bubbles, rows of 3 (centre ± 114) and 2
 * (centre ± 57), 100 apart, starting [top] below the category bar. As many rows as fit above
 * [bottom] make a page; pages snap on the firm spring and the dots on the right follow.
 */
@Composable
fun HoneycombPager(
    apps: List<LaunchableApp>,
    host: BubbleHost,
    top: Dp,
    bottom: Dp,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val tagOverhang = Spacing.s8
        val fit = (maxHeight - top - bottom - Size.bubble - tagOverhang) / Size.bubbleRowPitch
        val rows = (floor(fit).toInt() + 1).coerceAtLeast(1)
        val pages = remember(apps, rows) { apps.chunked(appsFor(rows)) }
        // Scrolling down past the last page loops to the first: a copy of page 0 follows the last
        // page, and landing on it jumps back to the real one, even with a single page. Up from the
        // first page is search.
        val loops = pages.isNotEmpty()
        val pager = rememberPagerState { if (loops) pages.size + 1 else pages.size }
        val motion = Phone2.motion
        // A tick per page; the jump from the copy back to the first page is silent
        val haptics = rememberHaptics()
        LaunchedEffect(pager, pages.size) {
            var last = pager.currentPage
            snapshotFlow { pager.currentPage }.collect { now ->
                if (now != last && !(loops && last == pages.size && now == 0)) haptics.perform(Haptic.Tick)
                last = now
            }
        }
        LaunchedEffect(pager, pages.size) {
            snapshotFlow { pager.settledPage }.collect { if (loops && it == pages.size) pager.scrollToPage(0) }
        }
        VerticalPager(
            state = pager,
            beyondViewportPageCount = 1,
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = motion.spring.firm.spec()),
            modifier = Modifier.fillMaxSize(),
            key = { it },
        ) { page ->
            Box(Modifier.fillMaxSize()) {
                var i = 0
                var row = 0
                val slice = pages.getOrElse(if (pages.isEmpty()) 0 else page % pages.size) { emptyList() }
                while (i < slice.size) {
                    val perRow = if (row % 2 == 0) 3 else 2
                    slice.subList(i, minOf(i + perRow, slice.size)).forEachIndexed { k, app ->
                        val dx = if (perRow == 3) Size.bubbleColumnPitch * (k - 1) else Size.bubbleColumnPitch * (k - 0.5f)
                        BubbleSlot(app, host, Modifier.align(Alignment.TopCenter).offset(x = dx, y = top + Size.bubbleRowPitch * row))
                    }
                    i += perRow
                    row++
                }
            }
        }
        PageDots(
            count = pages.size,
            position = pager.currentPage + pager.currentPageOffsetFraction,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = Spacing.s6 + Size.rimThin),
            searchHint = true,
        )
    }
}

@Composable
private fun BubbleSlot(app: LaunchableApp, host: BubbleHost, modifier: Modifier) {
    val bounds = remember { Rect() }
    val inOrbit = host.orbitKey() == app.key
    Box(modifier.graphicsLayer { alpha = if (inOrbit) 0f else 1f }) {
        Bubble(
            face = SphereFace.Icon(app.icon),
            badge = host.badge(app),
            isNew = app.isNew,
            contentDescription = app.label,
            onLongClick = { host.onLongPress(app, Rect(bounds)) },
            onClick = { host.onOpen(app, Rect(bounds)) },
            modifier = Modifier.onGloballyPositioned {
                val r = it.boundsInRoot()
                bounds.set(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
            },
        )
    }
}
