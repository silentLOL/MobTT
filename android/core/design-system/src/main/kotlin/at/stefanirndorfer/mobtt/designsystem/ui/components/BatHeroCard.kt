package at.stefanirndorfer.mobtt.designsystem.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import at.stefanirndorfer.mobtt.designsystem.icon.BatIcon
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.theme.BatShadow
import at.stefanirndorfer.mobtt.designsystem.theme.batShadow

/** With [attachedBelow] the bottom corners are square, for a panel that continues the card directly beneath it. */
@Composable
fun BatHeroCard(
    modifier: Modifier = Modifier,
    attachedBelow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = BatDesign.colors
    val shape = when {
        attachedBelow -> BatDesign.shapes.extraLarge.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))
        else -> BatDesign.shapes.extraLarge
    }
    Column(
        modifier = modifier
            .batShadow(BatShadow.XL, shape, tint = colors.heroStart)
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
            .padding(BatDesign.spacing.xxl),
        content = content,
    )
}

@Composable
fun BatHeroPill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier
            .clip(BatDesign.shapes.full)
            .background(BatDesign.colors.onHero.copy(alpha = 0.2f))
            .padding(horizontal = BatDesign.spacing.md, vertical = BatDesign.spacing.xs),
        color = BatDesign.colors.onHero,
        style = BatDesign.typography.overline,
    )
}

/**
 * The pill on a row as tall as a touch target, so a trailing action overlaid at the top end never covers the text below.
 * A [trailing] action sits at the row's end instead, for a card whose content below is not merged for accessibility.
 */
@Composable
fun BatHeroPillRow(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BatDesign.sizing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BatHeroPill(text = text)
        if (trailing != null) {
            Spacer(modifier = Modifier.weight(1f))
            trailing()
        }
    }
}

@Composable
fun BatHeroStatRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.padding(top = BatDesign.spacing.lg)) {
        HorizontalDivider(color = BatDesign.colors.onHero.copy(alpha = 0.15f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = BatDesign.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.md),
        ) {
            content()
        }
    }
}

@BatScreenPreview
@Composable
private fun BatHeroCardPreview() {
    BatPreviewSurface {
        BatHeroCard(modifier = Modifier.fillMaxWidth()) {
            BatHeroPill(text = "Active player")
            Text(
                text = "Michael Huber",
                modifier = Modifier.padding(top = BatDesign.spacing.sm),
                color = BatDesign.colors.onHero,
                style = BatDesign.typography.display,
            )
            Text(
                text = "TTC Olympic • WTTV",
                color = BatDesign.colors.onHeroMuted,
                style = BatDesign.typography.body,
            )
            BatHeroStatRow {
                BatStatView(label = "QTTR points", value = "1842", onHero = true, modifier = Modifier.weight(1f))
                BatStatView(label = "ÖTTV rank", value = "#45", onHero = true, modifier = Modifier.weight(1f))
                BatStatView(label = "Singles", value = "34:12", onHero = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun BatHeroCardTrailingActionPreview() {
    BatPreviewSurface {
        BatHeroCard(modifier = Modifier.fillMaxWidth()) {
            BatHeroPillRow(text = "Fixture") {
                BatIconButton(icon = BatIcon.Share, contentDescription = "Share Fixture", onClick = {})
            }
            Text(text = "6 : 4", color = BatDesign.colors.onHero, style = BatDesign.typography.display)
        }
    }
}
