package hrln.interactive.phone2.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing

/** One notification for the reverse sheet. */
data class NotificationItem(
    val key: String,
    val face: SphereFace,
    val sender: String,
    val message: String,
    val time: String,
    val unread: Boolean = true,
)

/**
 * Notification row (Components › Notification row): 64 tall on `vita/sheet`, a 40 sphere,
 * sender (white 13.5 / 600), message (`vita/sheetText` 12.5), time (`vita/sheetMute` 11) and the
 * accent unread dot.
 */
@Composable
fun NotificationRow(item: NotificationItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val type = Phone2.type.vita
    Row(
        modifier
            .fillMaxWidth()
            .height(Size.notificationRow)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Sphere(item.face, Size.sphere)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            BasicText(item.sender, style = type.label.copy(color = vita.rim), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(item.message, style = type.body.copy(color = vita.sheetText), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
            BasicText(item.time, style = type.time.copy(color = vita.sheetMute))
            val dot by animateFloatAsState(if (item.unread) 1f else 0f, Phone2.motion.spring.bouncy.spec(), label = "unread dot")
            Box(Modifier.size(Size.unreadDot).graphicsLayer { scaleX = dot; scaleY = dot }.background(vita.accent, CircleShape))
        }
    }
}

/**
 * Notification sheet (Components › Notification sheet): the rows on black under the lifted home
 * card. The parent gives it at most [Size.sheetRowsVisible] rows of height; the half row fades into
 * `vita/sheet` to show the list scrolls, and a thin thumb on the right edge tracks the scroll.
 */
@Composable
fun NotificationSheet(
    items: List<NotificationItem>,
    onOpen: (NotificationItem) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    val sheet = vita.sheet
    val fadeFrom = with(LocalDensity.current) { (Size.notificationRow * 3).toPx() }
    Box(modifier.background(sheet)) {
        LazyColumn(
            state = state,
            contentPadding = contentPadding,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.s24)
                .drawWithContent {
                    drawContent()
                    if (size.height > fadeFrom) {
                        drawRect(
                            Brush.verticalGradient(listOf(sheet.copy(alpha = 0f), sheet), startY = fadeFrom, endY = size.height),
                            topLeft = Offset(0f, fadeFrom),
                        )
                    }
                },
        ) {
            items(items, key = { it.key }) { NotificationRow(it, onClick = { onOpen(it) }, modifier = Modifier.animateItem()) }
        }
        ScrollThumb(state, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun ScrollThumb(state: LazyListState, modifier: Modifier) {
    val visible by remember { derivedStateOf { state.canScrollForward || state.canScrollBackward } }
    if (!visible) return
    val fraction by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val total = info.totalItemsCount.coerceAtLeast(1)
            val seen = info.visibleItemsInfo.size.coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / (total - seen).coerceAtLeast(1)).coerceIn(0f, 1f)
        }
    }
    val track = Size.notificationRow * 2
    val thumb = Size.notificationRow + Spacing.s20
    Box(
        modifier
            .padding(top = Spacing.s8, end = Spacing.s6 - Size.rimThin)
            .offset(y = (track - thumb) * fraction)
            .width(Size.scrollThumb)
            .height(thumb)
            .background(vita.rim.copy(alpha = 0.28f), CircleShape),
    )
}
