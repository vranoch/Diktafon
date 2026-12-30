package app.diktafon.export.data

// Prevede nas MarkdownLite dialekt (viz app.diktafon.ui.components.MarkdownLite - "# nadpis",
// "**tucne**", "*kurziva*"/"_kurziva_") na HTML a na ocistenou prostou verzi beze znacek, pro
// odeslani/sdileni/kopirovani mimo appku. Zadna nova zavislost - jen regex nad stejnym malym,
// pevne danym rozsahem znacek jako MarkdownLite.kt (duplikovano zamerne, aby export.data
// nezavisel na Compose typech z ui.components).
private val INLINE_EMPHASIS = Regex(
    "(?<bm>\\*\\*)(?<bc>.+?)(?<be>\\*\\*)" +
        "|(?<im>\\*)(?<ic>.+?)(?<ie>\\*)" +
        "|(?<um>_)(?<uc>.+?)(?<ue>_)",
)

// Pouziva se jako HTML telo e-mailu/sdileni (Intent.EXTRA_HTML_TEXT) a schranky
// (ClipData.newHtmlText) - vetsina e-mailovych klientu a appek s rich-text vlozenim to
// vykresli jako skutecne tucne/kurzivu misto doslovnych hvezdicek v prostem textu.
fun markdownLiteToHtml(markdown: String): String =
    markdown.split("\n").joinToString("<br>") { line ->
        if (line.startsWith("# ")) "<b>${inlineToHtml(line.removePrefix("# "))}</b>" else inlineToHtml(line)
    }

// Pouziva se jako prosty-text fallback (Intent.EXTRA_TEXT) pro appky, ktere EXTRA_HTML_TEXT
// neumi - misto doslovnych hvezdicek aspon cisty citelny text bez znacek.
fun markdownLiteToPlainText(markdown: String): String =
    markdown.split("\n").joinToString("\n") { line ->
        val withoutHeading = line.removePrefix("# ")
        INLINE_EMPHASIS.replace(withoutHeading) { match ->
            match.groups["bc"]?.value ?: match.groups["ic"]?.value ?: match.groups["uc"]?.value ?: match.value
        }
    }

private fun inlineToHtml(text: String): String {
    val builder = StringBuilder()
    var lastIndex = 0
    for (match in INLINE_EMPHASIS.findAll(text)) {
        if (match.range.first > lastIndex) builder.append(escapeHtml(text.substring(lastIndex, match.range.first)))
        val bold = match.groups["bc"]?.value
        val italicStar = match.groups["ic"]?.value
        val italicUnderscore = match.groups["uc"]?.value
        when {
            bold != null -> builder.append("<b>").append(escapeHtml(bold)).append("</b>")
            italicStar != null -> builder.append("<i>").append(escapeHtml(italicStar)).append("</i>")
            italicUnderscore != null -> builder.append("<i>").append(escapeHtml(italicUnderscore)).append("</i>")
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < text.length) builder.append(escapeHtml(text.substring(lastIndex)))
    return builder.toString()
}

private fun escapeHtml(text: String): String = text
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
