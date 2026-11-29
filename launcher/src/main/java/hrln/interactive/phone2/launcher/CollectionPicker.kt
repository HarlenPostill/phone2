package hrln.interactive.phone2.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import hrln.interactive.phone2.designsystem.Haptic
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Size
import hrln.interactive.phone2.designsystem.Spacing
import hrln.interactive.phone2.designsystem.components.GlyphSphere
import hrln.interactive.phone2.designsystem.components.Mdi
import hrln.interactive.phone2.designsystem.components.SettingsGroup
import hrln.interactive.phone2.designsystem.components.SettingsRow
import hrln.interactive.phone2.designsystem.components.SettingsTextField
import hrln.interactive.phone2.designsystem.components.Sphere
import hrln.interactive.phone2.designsystem.components.SphereFace
import hrln.interactive.phone2.designsystem.components.Toggle
import hrln.interactive.phone2.designsystem.rememberHaptics

/**
 * Add to collection (collections.md): from the long-press orbit's Collections action. Over the
 * veil, a glass card rises from the bottom with the app, a toggle per collection, and a field to
 * make a new collection with this app already in it.
 */
@Composable
fun CollectionPicker(app: LaunchableApp?, settings: LauncherSettings, onClose: () -> Unit) {
    val vita = Phone2.vita
    val type = Phone2.type.vita
    val motion = Phone2.motion
    val haptics = rememberHaptics()
    val focus: FocusManager = LocalFocusManager.current
    // Keep the last app while the card animates out
    var shown by remember { mutableStateOf<LaunchableApp?>(null) }
    if (app != null) shown = app
    fun close() { focus.clearFocus(); onClose() }

    AnimatedVisibility(app != null, enter = fadeIn(motion.tween(motion.duration.medium)), exit = fadeOut(motion.tween(motion.duration.short))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(vita.veil)
                .clickable(remember { MutableInteractionSource() }, null, onClick = ::close),
        )
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            app != null,
            enter = slideInVertically(motion.spring.firm.spec()) { it / 2 } + fadeIn(motion.tween(motion.duration.medium)),
            exit = slideOutVertically(motion.tween(motion.duration.short)) { it / 3 } + fadeOut(motion.tween(motion.duration.short)),
        ) {
            val a = shown ?: return@AnimatedVisibility
            var name by remember(a) { mutableStateOf("") }
            fun create() {
                settings.createCollection(name, listOf(a))
                haptics.perform(Haptic.Confirm)
                name = ""
                focus.clearFocus()
            }
            // At most 70% of the screen; the list scrolls past that
            val maxH = androidx.compose.ui.unit.Dp(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.7f)
            Column(Modifier.heightIn(max = maxH).verticalScroll(rememberScrollState()).padding(bottom = Spacing.s12)) {
                SettingsGroup(null) {
                    SettingsRow(
                        a.label,
                        leading = { Sphere(SphereFace.Icon(a.icon), Size.sphere) },
                    ) {
                        BasicText(
                            "Done",
                            style = type.label.copy(color = vita.accent),
                            modifier = Modifier.clip(CircleShape).clickable(onClick = ::close).padding(horizontal = Spacing.s8, vertical = Spacing.s6),
                        )
                    }
                    settings.collections.forEach { c ->
                        SettingsRow(
                            c.name,
                            divider = true,
                            leading = { GlyphSphere(c.glyph) },
                        ) {
                            Toggle(a in c, { inIt -> settings.setInCollection(c.id, a, inIt); haptics.perform(Haptic.Tick) })
                        }
                    }
                    SettingsRow(null, divider = true, leading = { GlyphSphere(Mdi.plus, on = name.isNotBlank()) }) {
                        SettingsTextField(name, { name = it }, placeholder = "New collection", modifier = Modifier.weight(1f), onDone = { if (name.isNotBlank()) create() })
                        if (name.isNotBlank()) {
                            BasicText(
                                "Create",
                                style = type.label.copy(color = vita.accent),
                                modifier = Modifier.clip(CircleShape).clickable(onClick = ::create).padding(horizontal = Spacing.s8, vertical = Spacing.s6),
                            )
                        }
                    }
                }
            }
        }
    }
}
