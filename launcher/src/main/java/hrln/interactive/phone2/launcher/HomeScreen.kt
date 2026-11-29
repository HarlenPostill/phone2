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
import androidx.compose.runtime.derivedStateOf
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
import kotlinx.coroutines.coroutineScope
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

    // Categories loop: a long run of pages, starting in the middle on All. Unread is only a page
    // while there's something unread.
    var showUnread by remember { mutableStateOf(false) }
    val pages by remember { derivedStateOf { if (showUnread) Category.pages else Category.pages - Category.Unread } }
    val startPage = remember { (Category.pages.size - 1) * (LOOPS / 2) }
    val pager = rememberPagerState(initialPage = startPage) { pages.size * LOOPS }
    val position: () -> Float = { (pager.currentPage + pager.currentPageOffsetFraction).mod(pages.size.toFloat()) }
    fun pageFor(i: Int): Int {
        val n = pages.size
        val current = pager.currentPage
        val base = current - current.mod(n) + i
        return listOf(base - n, base, base + n).minBy { kotlin.math.abs(it - current) }
    }
    // Keeps the wallpaper still when adding or removing Unread renumbers the pages
    var scrollBase by remember { mutableFloatStateOf(0f) }
    suspend fun remap(change: () -> Unit) {
        val old = pages
        val cur = pager.currentPage
        val category = old[cur.mod(old.size)]
        val loop = cur / old.size
        change()
        val target = loop * pages.size + pages.indexOf(category).coerceAtLeast(0)
        scrollBase += (cur - target).toFloat()
        pager.scrollToPage(target)
    }
    var selectedKey by remember { mutableStateOf<String?>(null) }

    // ── Reverse sheet: lifts with the pager's distance to Unread. When all is read it drops, the
    // pager slides back to All, and the Unread chip folds away.
    val hasUnread = notices.isNotEmpty()
    val sheetShown = remember { Animatable(0f) }
    LaunchedEffect(hasUnread) {
        if (hasUnread) {
            if (!showUnread) remap { showUnread = true }
            sheetShown.animateTo(1f, motion.spring.firm.spec())
        } else {
            // Drop the sheet and slide back to All together, so the emptied page isn't left showing
            coroutineScope {
                launch { sheetShown.animateTo(0f, motion.spring.firm.spec()) }
                if (showUnread && pages[pager.currentPage.mod(pages.size)] == Category.Unread) {
                    pager.animateScrollToPage(pageFor(0), animationSpec = motion.spring.firm.spec())
                }
            }
            if (showUnread) remap { showUnread = false }
        }
    }
    var sheetRows by remember { mutableFloatStateOf(Size.sheetRowsVisible) }
    if (hasUnread) sheetRows = min(notices.size.toFloat(), Size.sheetRowsVisible)
    val sheetHeight = Spacing.s8 + Size.notificationRow * sheetRows + navBottom + Spacing.s4
    val sheetPx = with(density) { sheetHeight.toPx() }
    val radiusPx = with(density) { Size.screenRadius.toPx() }
    val lift: () -> Float = {
        val i = pages.indexOf(Category.Unread)
        if (i < 0) 0f else loopNearness(position(), i, pages.size) * sheetShown.value
    }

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
    // ── App space (Orbit): tapping a bubble with shortcuts opens its orbit instead of the app
    var space by remember { mutableStateOf<OpenSpace?>(null) }
    var spaceOpen by remember { mutableStateOf(false) }
    val orbitIconPx = with(density) { Size.orbitSphere.roundToPx() }

    BackHandler(enabled = searchOpen) { closeSearch() }
    BackHandler(enabled = !searchOpen && spaceOpen) { spaceOpen = false }
    BackHandler(enabled = !searchOpen && !spaceOpen && selectedKey != null) { selectedKey = null }
    LaunchedEffect(pager) { snapshotFlow { pager.isScrollInProgress }.collect { if (it) spaceOpen = false } }

    // Home pressed while home: close the orbit or search, else go back to All
    LaunchedEffect(Unit) {
        state.homePresses.collect {
            selectedKey = null
            if (spaceOpen) spaceOpen = false
            else if (searchOpen) closeSearch()
            else if (pager.currentPage.mod(pages.size) != 0) pager.animateScrollToPage(pageFor(0), animationSpec = motion.spring.firm.spec())
        }
    }

    fun open(app: LaunchableApp, bounds: android.graphics.Rect?) {
        selectedKey = null
        state.notifications.markAppRead(app.packageName)
        state.repo.launch(app, view, bounds)
    }
    fun tap(app: LaunchableApp, bounds: android.graphics.Rect?) {
        selectedKey = null
        if (spaceOpen && space?.app?.key == app.key) {
            spaceOpen = false
            open(app, bounds)
            return
        }
        scope.launch {
            val shortcuts = state.repo.shortcuts(app, orbitIconPx, iconBg)
            if (shortcuts.isEmpty()) open(app, bounds)
            else {
                space = OpenSpace(app, bounds, shortcuts)
                spaceOpen = true
            }
        }
    }
    val host = remember(state) {
        BubbleHost(
            badge = { state.notifications.countFor(it.packageName) },
            selectedKey = { selectedKey },
            onOpen = ::tap,
            onSelect = { selectedKey = it?.key },
            orbitKey = { space?.app?.key },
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
            PagerWallpaper(pages, position) { pager.currentPage + pager.currentPageOffsetFraction - startPage + scrollBase }
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(statusTop + Spacing.s6))
                CategoryBar(
                    items = Category.pages.map {
                        CategoryItem(it.label, it.icon, if (it == Category.Unread) notices.size else null, visible = it in pages)
                    },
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
                    when (val c = pages[page.mod(pages.size)]) {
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
        }

        space?.let { s ->
            OrbitSpace(
                space = s,
                open = spaceOpen,
                badge = state.notifications.countFor(s.app.packageName),
                top = statusTop + Spacing.s6 + Size.categoryBar,
                bottom = navBottom,
                onOpenApp = { r -> spaceOpen = false; open(s.app, r) },
                onShortcut = { sc, r ->
                    spaceOpen = false
                    state.notifications.markAppRead(s.app.packageName)
                    sc.open(r)
                },
                onClose = { spaceOpen = false },
                onClosed = { if (!spaceOpen) space = null },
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
private fun PagerWallpaper(pages: List<Category>, position: () -> Float, scroll: () -> Float) {
    val vita = Phone2.vita
    val gradients = remember(vita, pages) { pages.map { it.wallpaper(vita) } }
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
