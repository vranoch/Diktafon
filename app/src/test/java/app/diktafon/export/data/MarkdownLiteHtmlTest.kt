package app.diktafon.export.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownLiteHtmlTest {

    @Test
    fun `tucne a kurziva se prevedou na HTML znacky`() {
        val html = markdownLiteToHtml("**Datum:** 2026-11-13\n*poznámka*")

        assertEquals("<b>Datum:</b> 2026-11-13<br><i>poznámka</i>", html)
    }

    @Test
    fun `podtrzitkova kurziva a nadpis se prevedou na HTML`() {
        val html = markdownLiteToHtml("# Zápis z porady\n_důležité_")

        assertEquals("<b>Zápis z porady</b><br><i>důležité</i>", html)
    }

    @Test
    fun `HTML specialni znaky v obsahu se escapuji`() {
        val html = markdownLiteToHtml("**A & B < C>**")

        assertEquals("<b>A &amp; B &lt; C&gt;</b>", html)
    }

    @Test
    fun `prosty text fallback odstrani znacky beze zmeny obsahu`() {
        val plain = markdownLiteToPlainText("# Zápis z porady\n**Datum:** 2026-11-13\n*poznámka* a _další_")

        assertEquals("Zápis z porady\nDatum: 2026-11-13\npoznámka a další", plain)
    }
}
