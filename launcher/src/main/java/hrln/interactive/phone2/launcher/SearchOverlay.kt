package hrln.interactive.phone2.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.AskCard
import hrln.interactive.phone2.designsystem.components.GlassPill
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.SearchIsland
import hrln.interactive.phone2.designsystem.components.SearchMode
import hrln.interactive.phone2.designsystem.components.SectionCaption
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.TopHit
import hrln.interactive.phone2.designsystem.components.WebRow

/**
 * Search (home.md › Pull down to search): the island comes down over a `vita/veil` as you pull
 * ([progress] follows the finger, then springs to 1 when [open]). Auto picks an app, a link, a web
 * search or the assistant from the query ([route]); Web always searches the web, Ask always asks the
 * default assistant. A "↵" marks what Enter will do.
 */
@Composable
fun SearchOverlay(
    open: Boolean,
    progress: () -> Float,
    apps: List<LaunchableApp>,
    repo: AppRepository,
    onClose: () -> Unit,
    onLaunch: (LaunchableApp) -> Unit,
) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    if (!open && progress() <= 0f) return

    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(SearchMode.Auto) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(open) {
        if (open) {
            runCatching { focus.requestFocus() }
            keyboard?.show()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
            query = ""
            mode = SearchMode.Auto
        }
    }

    val q = query.trim()
    val matches = remember(q, apps) {
        if (q.isEmpty()) emptyList()
        else apps.filter { matchesApp(it.label, q) } +
            apps.filter { !matchesApp(it.label, q) && it.label.contains(q, ignoreCase = true) }
    }
    val routeTo = remember(q, mode, apps) { route(q, mode, apps) }
    // Web and Ask only show their one row; Auto shows everything with Enter's pick marked
    val showApps = mode == SearchMode.Auto
    val top = if (showApps) matches.firstOrNull() else null
    val actions = remember(top) { top?.let(repo::actions).orEmpty() }
    fun submit() {
        if (q.isEmpty()) return
        when (routeTo) {
            SearchRoute.App -> top?.let(onLaunch) ?: run { repo.webSearch(q); onClose() }
            SearchRoute.Link -> { repo.openUrl(q); onClose() }
            SearchRoute.Ask -> { repo.ask(q); onClose() }
            SearchRoute.Web -> { repo.webSearch(q); onClose() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress().coerceIn(0f, 1f) }
                .background(vita.veil)
                .clickable(remember { MutableInteractionSource() }, null, enabled = open, onClick = onClose),
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .graphicsLayer {
                    val p = progress()
                    translationY = lerp(-(Size.island + Spacing.s24).toPx(), 0f, p.coerceIn(0f, 1f))
                    alpha = (p * 2f).coerceIn(0f, 1f)
                    val s = lerp(0.92f, 1f, p.coerceIn(0f, 1f))
                    scaleX = s; scaleY = s
                },
        ) {
            SearchIsland(
                query = query,
                onQueryChange = { query = it },
                mode = mode,
                onModeChange = { mode = it },
                onSubmit = ::submit,
                focusRequester = focus,
                placeholder = "Search or ask",
                modifier = Modifier.padding(horizontal = Spacing.s12).padding(top = Spacing.s4),
                topHit = top?.let { app ->
                    {
                        TopHit(
                            face = SphereFace.Icon(app.icon),
                            name = app.label,
                            matched = if (app.label.startsWith(q, ignoreCase = true)) q.length else 0,
                            onOpen = { onLaunch(app) },
                            actions = actions.map { it.label to { it.run(); onClose() } },
                            enterHint = if (routeTo == SearchRoute.App) "↵ OPENS" else null,
                        )
                    }
                },
            )
            AnimatedVisibility(
                visible = open && q.isNotEmpty(),
                enter = fadeIn(motion.tween(motion.duration.medium)) + slideInVertically(motion.spring.firm.spec()) { -it / 8 },
                exit = fadeOut(motion.tween(motion.duration.short)),
            ) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s16).padding(top = Spacing.s14, bottom = Spacing.s24),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s14),
                ) {
                    val more = if (showApps) matches.drop(1).take(3) else emptyList()
                    if (more.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                            more.forEach { app ->
                                GlassPill(onClick = { onLaunch(app) }, modifier = Modifier.weight(1f, fill = false)) {
                                    Sphere(SphereFace.Icon(app.icon), Size.sphereSmall)
                                    BasicText(app.label, style = type.body.copy(color = vita.ink, fontWeight = type.query.fontWeight), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (mode != SearchMode.Web) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                            SectionCaption("Ask", Modifier.padding(horizontal = Spacing.s14))
                            AskCard(prompt = q, detail = "Opens your assistant", onClick = { repo.ask(q); onClose() }, enter = routeTo == SearchRoute.Ask)
                        }
                    }
                    if (mode != SearchMode.Ask) {
                        Column(Modifier.padding(horizontal = Spacing.s8)) {
                            SectionCaption("Web", Modifier.padding(horizontal = Spacing.s6, vertical = Spacing.s2))
                            if (routeTo == SearchRoute.Link) {
                                WebRow("Open $q", onClick = { repo.openUrl(q); onClose() }, icon = Mdi.web, enter = true)
                            }
                            WebRow(q, onClick = { repo.webSearch(q); onClose() }, enter = routeTo == SearchRoute.Web)
                        }
                    }
                }
            }
        }
    }
}
