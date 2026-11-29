package at.stefanirndorfer.mobtt.designsystem.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign

/** Text size scale from which the tabs scroll sideways instead of sharing the width, so no label is cut off. */
private const val SCROLLING_FONT_SCALE = 1.3f

/**
 * Tabs that switch between the pages of one screen; [selectedIndex] is the page shown. The tabs share the width, and
 * scroll sideways when the text size is large.
 */
@Composable
fun BatTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BatDesign.colors
    val tabContent: @Composable () -> Unit = {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                selectedContentColor = colors.brand,
                unselectedContentColor = colors.textSecondary,
                text = { Text(text = title, style = BatDesign.typography.bodyStrong) },
            )
        }
    }
    if (LocalDensity.current.fontScale >= SCROLLING_FONT_SCALE) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedIndex,
            modifier = modifier.fillMaxWidth(),
            containerColor = colors.background,
            contentColor = colors.brand,
            edgePadding = BatDesign.spacing.lg,
            tabs = tabContent,
        )
    } else {
        PrimaryTabRow(
            selectedTabIndex = selectedIndex,
            modifier = modifier.fillMaxWidth(),
            containerColor = colors.background,
            contentColor = colors.brand,
            tabs = tabContent,
        )
    }
}

@BatScreenPreview
@Composable
private fun BatTabRowPreview() {
    BatPreviewSurface {
        BatTabRow(tabs = listOf("League table", "Fixtures", "Player ranking"), selectedIndex = 1, onSelect = {})
    }
}
