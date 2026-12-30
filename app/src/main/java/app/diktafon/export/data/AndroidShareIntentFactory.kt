package app.diktafon.export.data

import android.content.Intent
import javax.inject.Inject

class AndroidShareIntentFactory @Inject constructor() : ShareIntentFactory {

    override fun createShareTextIntent(content: String, htmlContent: String?, recipientEmails: List<String>, subject: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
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
