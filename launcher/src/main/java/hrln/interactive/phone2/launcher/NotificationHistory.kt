package hrln.interactive.phone2.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.Disclosure
import hrln.interactive.phone2.designsystem.components.GlyphSphere
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.SettingsGroup
import hrln.interactive.phone2.designsystem.components.SettingsRow
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace

/**
 * Notification history (app-space.md › Notifications): from the long-press orbit's
 * Notifications action. Over the veil, a glass card rises from the bottom with the app, then
 * everything it has sent, newest first: unread ones keep the accent dot. Tapping one opens the
 * app; the last row opens the system's notification settings for it.
 */
@Composable
fun NotificationHistory(
    app: LaunchableApp?,
    notifications: NotificationSource,
    onOpen: (LaunchableApp, Notice) -> Unit,
    onSettings: (LaunchableApp) -> Unit,
    onClose: () -> Unit,
) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    // Keep the last app while the card animates out
    var shown by remember { mutableStateOf<LaunchableApp?>(null) }
    if (app != null) shown = app

    AnimatedVisibility(app != null, enter = fadeIn(motion.tween(motion.duration.medium)), exit = fadeOut(motion.tween(motion.duration.short))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(vita.veil)
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        )
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            app != null,
            enter = slideInVertically(motion.spring.firm.spec()) { it / 2 } + fadeIn(motion.tween(motion.duration.medium)),
            exit = slideOutVertically(motion.tween(motion.duration.short)) { it / 3 } + fadeOut(motion.tween(motion.duration.short)),
        ) {
            val a = shown ?: return@AnimatedVisibility
            val items = notifications.historyFor(a.packageName)
            val maxH = androidx.compose.ui.unit.Dp(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.7f)
            Column(Modifier.heightIn(max = maxH).verticalScroll(rememberScrollState()).padding(bottom = Spacing.s12)) {
                SettingsGroup(null) {
                    SettingsRow(a.label, leading = { Sphere(SphereFace.Icon(a.icon), Size.sphere) }) {
                        BasicText(
                            "Done",
                            style = type.label.copy(color = vita.accent),
                            modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(horizontal = Spacing.s8, vertical = Spacing.s6),
                        )
                    }
                    if (items.isEmpty()) {
                        SettingsRow(null, divider = true) {
                            BasicText("No notifications yet", style = type.body.copy(color = vita.mute), modifier = Modifier.padding(vertical = Spacing.s6))
                        }
                    }
                    items.forEach { n ->
                        val unread = !notifications.isRead(n.id)
                        SettingsRow(null, divider = true, onClick = { onOpen(a, n) }) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                                BasicText(n.sender, style = type.label.copy(color = vita.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(n.message, style = type.body.copy(color = vita.mute), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                                BasicText(ago(n.postedAt), style = type.body.copy(color = vita.mute))
                                Box(Modifier.size(Size.unreadDot).background(if (unread) vita.accent else vita.track, CircleShape))
                            }
                        }
                    }
                    SettingsRow("Notification settings", divider = true, onClick = { onSettings(a) }, leading = { GlyphSphere(Mdi.bell) }) { Disclosure() }
                }
            }
        }
    }
}
