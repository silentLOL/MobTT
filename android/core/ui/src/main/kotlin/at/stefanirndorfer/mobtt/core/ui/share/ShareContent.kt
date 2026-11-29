package at.stefanirndorfer.mobtt.core.ui.share

/** What the share sheet sends: [subject] for apps that use one (mail), and plain [text]. */
data class ShareContent(val subject: String, val text: String)

/** This text with [link] as its last block, or unchanged without one. */
fun String.endingWith(link: String?): String = if (link == null) {
    this
} else {
    "$this\n\n$link"
}
