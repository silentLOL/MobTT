import CoreImage.CIFilterBuiltins
import SwiftUI
import UIKit

/// The frame every share image has: a fixed width, the app background, the card `content`, and a footer with the MobTT
/// logo, "Get MobTT" and, when there is a link, its `qrCode`, so a forwarded picture still leads somewhere. Always the
/// light appearance, whatever the device's.
struct ShareImageFrame<Content: View>: View {
    let qrCode: UIImage?
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            content
            footer
        }
        .padding(BatSpacing.lg)
        .frame(width: ShareImage.width)
        .background(BatColor.background)
        .environment(\.colorScheme, .light)
    }

    private var footer: some View {
        HStack(spacing: BatSpacing.md) {
            BatLogoMarkView()
            VStack(alignment: .leading, spacing: 0) {
                Text("core_app_title")
                    .batTextStyle(BatTypography.title)
                    .foregroundStyle(BatColor.textPrimary)
                Text("fixture_detail_share_image_get_app")
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
            }
            Spacer(minLength: 0)
            if let qrCode {
                Image(uiImage: qrCode)
                    .interpolation(.none)
                    .resizable()
                    .frame(width: 96, height: 96)
                    .accessibilityHidden(true)
            }
        }
    }
}

enum ShareImage {
    /// The share image's width; its height follows its content.
    static let width: CGFloat = 360

    /// The picture of `card` in a `ShareImageFrame`, with a QR code of `link` when there is one; nil when it cannot be drawn.
    @MainActor
    static func render<Card: View>(link: String?, scale: CGFloat, @ViewBuilder card: () -> Card) -> UIImage? {
        let renderer = ImageRenderer(content: ShareImageFrame(qrCode: link.flatMap(qrCode(for:)), content: card))
        renderer.proposedSize = ProposedViewSize(width: width, height: nil)
        renderer.scale = scale
        return renderer.uiImage
    }

    /// A black-on-white QR code of `text`, drawn on the device.
    static func qrCode(for text: String) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(text.utf8)
        filter.correctionLevel = "M"
        guard let output = filter.outputImage?.transformed(by: CGAffineTransform(scaleX: 12, y: 12)),
              let cgImage = CIContext().createCGImage(output, from: output.extent) else { return nil }
        return UIImage(cgImage: cgImage)
    }
}

#Preview("With QR code") {
    ShareImageFrame(qrCode: ShareImage.qrCode(for: "https://links.mobtt.example/f/464821")) {
        Text("Card").batTextStyle(BatTypography.title).foregroundStyle(BatColor.textPrimary)
    }
}

#Preview("Without QR code") {
    ShareImageFrame(qrCode: nil) {
        Text("Card").batTextStyle(BatTypography.title).foregroundStyle(BatColor.textPrimary)
    }
}
