package app.diktafon.export.data

import android.content.Intent

interface ShareIntentFactory {
    // htmlContent je volitelny bohatsi protejsek k content (prostemu textu). Pouziva se jednak
    // jako Intent.EXTRA_HTML_TEXT (oficialni mechanismus, ale v praxi ho cte jen mensina
    // e-mailovych klientu), jednak (hlavni cesta) se z nej vytvori stylovany (Spanned)
    // CharSequence vlozeny primo do EXTRA_TEXT - takto formatovani preberou i appky, ktere
    // EXTRA_HTML_TEXT vubec nezkoumaji a jen vlozi obsah EXTRA_TEXT do sveho kompozicniho pole
    // (napr. Gmail).
    fun createShareTextIntent(
        content: String,
        htmlContent: String? = null,
        recipientEmails: List<String> = emptyList(),
        subject: String = "",
    ): Intent
}
