package app.diktafon.export.data

import android.content.Intent
import androidx.core.text.HtmlCompat
import javax.inject.Inject

class AndroidShareIntentFactory @Inject constructor() : ShareIntentFactory {

    override fun createShareTextIntent(content: String, htmlContent: String?, recipientEmails: List<String>, subject: String): Intent {
        // Je-li k dispozici HTML varianta, vlozi se do EXTRA_TEXT rovnou jako stylovany
        // (Spanned) CharSequence - viz komentar u ShareIntentFactory.createShareTextIntent.
        val styledText: CharSequence = htmlContent?.let { HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_LEGACY) } ?: content
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, styledText)
            if (htmlContent != null) {
                putExtra(Intent.EXTRA_HTML_TEXT, htmlContent)
            }
            if (recipientEmails.isNotEmpty()) {
                putExtra(Intent.EXTRA_EMAIL, recipientEmails.toTypedArray())
            }
            if (subject.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        }
        return Intent.createChooser(sendIntent, null)
    }
}
