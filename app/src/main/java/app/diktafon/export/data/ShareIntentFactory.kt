package app.diktafon.export.data

import android.content.Intent

interface ShareIntentFactory {
    // htmlContent je volitelny bohatsi protejsek k content (prostemu textu) - viz
    // Intent.EXTRA_HTML_TEXT, ktery umi vetsina e-mailovych klientu zobrazit jako skutecne
    // formatovani (tucne/kurziva) misto doslovnych MarkdownLite znacek v prostem textu.
    fun createShareTextIntent(
        content: String,
        htmlContent: String? = null,
        recipientEmails: List<String> = emptyList(),
        subject: String = "",
    ): Intent
}
