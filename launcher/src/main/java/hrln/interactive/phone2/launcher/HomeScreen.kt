package hrln.interactive.phone2.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import hrln.interactive.phone2.designsystem.Phone2
import hrln.interactive.phone2.designsystem.Spacing
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(apps: List<LaunchableApp>) {
    val context = LocalContext.current
    val repo = AppRepository(context)
    Column(
        Modifier
            .fillMaxSize()
            .background(Phone2.colors.background)
            .systemBarsPadding()
            .padding(horizontal = Spacing.s24),
    ) {
        BasicText(
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            style = Phone2.type.clock.copy(color = Phone2.colors.textPrimary),
            modifier = Modifier.padding(top = Spacing.s32, bottom = Spacing.s24),
        )
        LazyColumn {
            items(apps, key = { it.component.flattenToString() }) { app ->
                BasicText(
                    app.label,
                    style = Phone2.type.body.copy(color = Phone2.colors.textPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.launch(app) }
                        .padding(vertical = Spacing.s12),
                )
            }
        }
    }
}
