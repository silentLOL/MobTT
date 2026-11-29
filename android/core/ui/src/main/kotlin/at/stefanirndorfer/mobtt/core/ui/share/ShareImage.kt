package at.stefanirndorfer.mobtt.core.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.theme.BatTheme
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatLogoMark
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** The share image's width; its height follows its content. */
val ShareImageWidth = 360.dp

/**
 * The frame every share image has: a fixed width, the app background, the card [content], and a footer with the MobTT
 * logo, "Get MobTT" and, when there is a link, its [qrCode], so a forwarded picture still leads somewhere. Callers draw
 * it in the light theme.
 */
@Composable
fun ShareImageFrame(qrCode: ImageBitmap?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .width(ShareImageWidth)
            .background(BatDesign.colors.background)
            .padding(BatDesign.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
    ) {
        content()
        ShareImageFooter(qrCode)
    }
}

@Composable
private fun ShareImageFooter(qrCode: ImageBitmap?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.md),
    ) {
        BatLogoMark()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.core_app_title), color = BatDesign.colors.textPrimary, style = BatDesign.typography.title)
            Text(text = stringResource(R.string.fixture_detail_share_image_get_app), color = BatDesign.colors.textSecondary, style = BatDesign.typography.body)
        }
        if (qrCode != null) {
            Image(bitmap = qrCode, contentDescription = null, modifier = Modifier.size(QrCodeSize))
        }
    }
}

private val QrCodeSize = 96.dp

private const val QR_CODE_PIXELS = 512

/**
 * Composes a share image out of sight in the light theme, records it into a graphics layer instead of drawing it, and
 * hands the picture to [onCaptured]; null when it could not be drawn. Hidden from accessibility services. [content] is
 * the share's own card, which [ShareImageFrame] surrounds; the QR code is drawn only when there is a [link].
 */
@Composable
fun ShareImageCapture(
    link: String?,
    modifier: Modifier = Modifier,
    onCaptured: suspend (ImageBitmap?) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val qr = remember(link) { link?.let { qrCode(it, QR_CODE_PIXELS) } }
    var recorded by remember { mutableStateOf(false) }
    Box(modifier = modifier.clearAndSetSemantics {}) {
        BatTheme(darkTheme = false) {
            ShareImageFrame(
                qrCode = qr,
                modifier = Modifier
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        recorded = true
                    },
                content = content,
            )
        }
    }
    // Keyed on Unit and waiting for the first recording: a key that changes would restart the effect and cancel the
    // share that is already saving its picture.
    LaunchedEffect(Unit) {
        snapshotFlow { recorded }.first { it }
        val image = try {
            layer.toImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.withTag("Share").e(e) { "Could not draw the share image; sharing text only" }
            null
        }
        onCaptured(image)
    }
}

@BatScreenPreview
@Composable
private fun ShareImageFrameWithQrCodePreview() {
    BatPreviewSurface {
        ShareImageFrame(qrCode = remember { qrCode("https://links.mobtt.example/f/464821", 256) }) {
            Text(text = "Card", color = BatDesign.colors.textPrimary, style = BatDesign.typography.title)
        }
    }
}

@BatScreenPreview
@Composable
private fun ShareImageFrameWithoutQrCodePreview() {
    BatPreviewSurface {
        ShareImageFrame(qrCode = null) {
            Text(text = "Card", color = BatDesign.colors.textPrimary, style = BatDesign.typography.title)
        }
    }
}
