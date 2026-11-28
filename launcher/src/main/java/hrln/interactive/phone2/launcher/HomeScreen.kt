package hrln.interactive.phone2.launcher

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.core.view.WindowCompat
import hrln.interactive.phone2.designsystem.GradientPair
import hrln.interactive.phone2.designsystem.VitaColors
import hrln.interactive.phone2.designsystem.components.loopNearness
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.CategoryBar
import hrln.interactive.phone2.designsystem.components.CategoryItem
import hrln.interactive.phone2.designsystem.components.NotificationItem
import hrln.interactive.phone2.designsystem.components.NotificationSheet
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.VitaWallpaper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Launcher state that outlives a composition: installed apps, notifications, Home presses. */
class HomeState(val repo: AppRepository, val notifications: SampleNotifications) {
    var apps by mutableStateOf(emptyList<LaunchableApp>())
    val homePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}

/**
 * The phone2 home (design/specs/home.md): a horizontal pager of categories under the category bar,
 * the reverse notification sheet under a lifting home card on Unread, and pull-down search.
 */
@Composable
fun HomeScreen(state: HomeState) {
    val vita = Phone2.vita
    val motion = Phone2.motion
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Apps: load once, reload when packages change
    val iconPx = with(density) { Size.bubble.roundToPx() }
    val iconBg = vita.rim.toArgb()
    LaunchedEffect(Unit) {
        suspend fun load() {
            state.apps = state.repo.launchableApps(iconPx, iconBg)
            state.notifications.seed(state.apps)
        }
        load()
        state.repo.changes().collect { load() }
    }
    val apps = state.apps
    val notices = state.notifications.notices
    val appsByPackage = remember(apps) { apps.groupBy { it.packageName } }

    // Categories loop: a long run of pages, starting in the middle on All
    val n = Category.pages.size
    val startPage = n * (LOOPS / 2)
    val pager = rememberPagerState(initialPage = startPage) { n * LOOPS }
    val position: () -> Float = { (pager.currentPage + pager.currentPageOffsetFraction).mod(n.toFloat()) }
    fun pageFor(i: Int): Int {
        val current = pager.currentPage
        val base = current - current.mod(n) + i
        return listOf(base - n, base, base + n).minBy { kotlin.math.abs(it - current) }
    }
    var selectedKey by remember { mutableStateOf<String?>(null) }

    // ── Reverse sheet: lifts with the pager's distance to Unread, and drops when all is read
    val hasUnread = notices.isNotEmpty()
    val sheetShown = remember { Animatable(0f) }
    LaunchedEffect(hasUnread) { sheetShown.animateTo(if (hasUnread) 1f else 0f, motion.spring.firm.spec()) }
    var sheetRows by remember { mutableFloatStateOf(Size.sheetRowsVisible) }
    if (hasUnread) sheetRows = min(notices.size.toFloat(), Size.sheetRowsVisible)
    val sheetHeight = Spacing.s8 + Size.notificationRow * sheetRows + navBottom + Spacing.s4
    val sheetPx = with(density) { sheetHeight.toPx() }
    val radiusPx = with(density) { Size.screenRadius.toPx() }
    val lift: () -> Float = { loopNearness(position(), Category.UNREAD_INDEX, n) * sheetShown.value }

    // White nav handle over the black sheet, dark over the wallpaper
    LaunchedEffect(view) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        snapshotFlow { lift() > 0.5f }.collect { overSheet ->
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !overSheet
        }
    }

    // ── Pull to search: a downward drag the pages don't use pulls the island in; release opens it
    val thresholdPx = with(density) { Size.pullThreshold.toPx() }
    var pullPx by remember { mutableFloatStateOf(0f) }
    val opened = remember { Animatable(0f) }
    var searchOpen by remember { mutableStateOf(false) }
    val searchProgress: () -> Float = { max(opened.value, (pullPx / thresholdPx).coerceIn(0f, 1f)) }
    fun openSearch() {
        searchOpen = true
        selectedKey = null
        scope.launch {
            opened.snapTo((pullPx / thresholdPx).coerceIn(0f, 1f))
            pullPx = 0f
            opened.animateTo(1f, motion.spring.firm.spec())
        }
    }
    fun closeSearch() {
        scope.launch {
            searchOpen = false
            opened.animateTo(0f, motion.spring.firm.spec())
        }
    }
    val pullConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullPx > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val used = max(available.y, -pullPx)
                    pullPx += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput && !searchOpen) {
                    pullPx += available.y * 0.5f // rubber band
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullPx <= 0f) return Velocity.Zero
                if (pullPx >= thresholdPx || available.y > 2400f) {
                    openSearch()
                } else {
                    val from = pullPx
                    androidx.compose.animation.core.animate(from, 0f, animationSpec = motion.spring.firm.spec()) { v, _ -> pullPx = v }
                }
                return available
            }
        }
    }
    BackHandler(enabled = searchOpen) { closeSearch() }
    BackHandler(enabled = !searchOpen && selectedKey != null) { selectedKey = null }

    // Home pressed while home: close search, else go back to All
    LaunchedEffect(Unit) {
        state.homePresses.collect {
            selectedKey = null
            if (searchOpen) closeSearch()
            else if (pager.currentPage.mod(n) != 0) pager.animateScrollToPage(pageFor(0), animationSpec = motion.spring.firm.spec())
        }
    }

    fun open(app: LaunchableApp, bounds: android.graphics.Rect?) {
        selectedKey = null
        state.notifications.markAppRead(app.packageName)
        state.repo.launch(app, view, bounds)
    }
    val host = remember(state) {
        BubbleHost(
            badge = { state.notifications.countFor(it.packageName) },
            selectedKey = { selectedKey },
            onOpen = ::open,
            onSelect = { selectedKey = it?.key },
        )
    }

    Box(Modifier.fillMaxSize().background(vita.sheet)) {
        // The notifications live on black under the card
        if (sheetShown.value > 0f) {
            NotificationSheet(
                items = notices.mapNotNull { n ->
                    val app = appsByPackage[n.packageName]?.firstOrNull() ?: return@mapNotNull null
                    NotificationItem(n.id, SphereFace.Icon(app.icon), n.sender, n.message, ago(n.postedAt))
                },
                onOpen = { item ->
                    val n = notices.firstOrNull { it.id == item.key } ?: return@NotificationSheet
                    state.notifications.markRead(n.id)
                    appsByPackage[n.packageName]?.firstOrNull()?.let { state.repo.launch(it) }
                },
                contentPadding = PaddingValues(top = Spacing.s8, bottom = navBottom),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .graphicsLayer {
                        val l = lift()
                        translationY = (1f - l) * sheetPx * 0.3f
                        alpha = l
                    },
            )
        }

        // The home card: full screen, cut from the bottom (radius 44) as the sheet lifts
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val l = lift()
                    shape = CardShape(l * sheetPx, radiusPx * (l * 3f).coerceAtMost(1f))
                    clip = true
                },
        ) {
            PagerWallpaper(position) { pager.currentPage + pager.currentPageOffsetFraction - startPage }
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(statusTop + Spacing.s6))
                CategoryBar(
                    items = Category.pages.map { CategoryItem(it.label, it.icon, if (it == Category.Unread) notices.size else null) },
                    position = position,
                    onSelect = { i ->
                        selectedKey = null
                        scope.launch { pager.animateScrollToPage(pageFor(i), animationSpec = motion.spring.firm.spec()) }
                    },
                )
                HorizontalPager(
                    state = pager,
                    beyondViewportPageCount = 1,
                    flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = motion.spring.firm.spec()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .nestedScroll(pullConnection)
                        .graphicsLayer { translationY = pullPx * 0.6f },
                ) { page ->
                    when (val c = Category.pages[page.mod(n)]) {
                        Category.All -> AllPage(apps, host, navBottom)
                        Category.Unread -> UnreadPage(
                            apps = notices.map { it.packageName }.distinct().mapNotNull { appsByPackage[it]?.firstOrNull() },
                            unread = notices.size,
                            host = host,
                            reserved = sheetHeight,
                            onMarkAllRead = { state.notifications.markAllRead() },
                        )
                        is Category.OfSpace -> SpacePage(c.space, apps.filter { it.space == c.space }, host, navBottom)
                    }
                }
            }
            // Drag handle at the card's bottom edge
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        val l = lift()
                        translationY = -l * sheetPx - Spacing.s10.toPx()
                        alpha = l
                    }
                    .size(Size.handle, Size.handleHeight)
                    .background(vita.ink.copy(alpha = 0.18f), CircleShape),
            )
        }

        SearchOverlay(
            open = searchOpen,
            progress = searchProgress,
            apps = apps,
            repo = state.repo,
            onClose = ::closeSearch,
            onLaunch = { app -> closeSearch(); open(app, null) },
        )
    }
}

/** Pages in the looping category pager (a long run that starts in the middle). */
private const val LOOPS = 1000

/**
 * The PS3-style wallpaper: its hue moves between each category's `vita/wallpaper…` gradient as you
 * swipe ([position], looping), and the waves and bokeh move with [scroll] (pages from the start).
 */
@Composable
private fun PagerWallpaper(position: () -> Float, scroll: () -> Float) {
    val vita = Phone2.vita
    val gradients = remember(vita) { Category.pages.map { it.wallpaper(vita) } }
    VitaWallpaper(
        colors = {
            val p = position()
            val i = p.toInt() % gradients.size
            val f = p - p.toInt()
            val a = gradients[i]
            val b = gradients[(i + 1) % gradients.size]
            GradientPair(lerp(a.start, b.start, f), lerp(a.end, b.end, f))
        },
        scroll = scroll,
        modifier = Modifier.fillMaxSize(),
    )
}

private fun Category.wallpaper(v: VitaColors): GradientPair = when (this) {
    Category.All -> v.wallpaper
    Category.Unread -> v.wallpaperUnread
    is Category.OfSpace -> when (space) {
        Space.Talk -> v.wallpaperTalk
        Space.Listen -> v.wallpaperListen
        Space.Go -> v.wallpaperGo
        Space.Work -> v.wallpaperWork
        Space.Play -> v.wallpaperPlay
    }
}

/** The home card's outline: the screen, shortened by [cutPx], with rounded bottom corners. */
private class CardShape(private val cutPx: Float, private val radiusPx: Float) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = CornerRadius(radiusPx)
        return Outline.Rounded(
            RoundRect(0f, 0f, size.width, size.height - cutPx, CornerRadius.Zero, CornerRadius.Zero, r, r),
        )
    }
}
