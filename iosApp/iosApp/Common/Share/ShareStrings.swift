import Foundation

/// Looks strings up in `locale`'s language, so a share's text does not depend on the device's.
struct ShareStrings {
    let locale: Locale
    private let bundle: Bundle

    init(locale: Locale) {
        self.locale = locale
        bundle = locale.language.languageCode
            .flatMap { Bundle.main.path(forResource: $0.identifier, ofType: "lproj") }
            .flatMap(Bundle.init(path:)) ?? .main
    }

    func callAsFunction(_ value: String.LocalizationValue) -> String {
        String(localized: value, bundle: bundle, locale: locale)
    }
}
