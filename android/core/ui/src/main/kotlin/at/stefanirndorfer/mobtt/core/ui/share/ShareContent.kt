package at.stefanirndorfer.mobtt.core.ui.share

/** What the share sheet sends: [subject] for apps that use one (mail), and plain [text]. */
data class ShareContent(val subject: String, val text: String)
