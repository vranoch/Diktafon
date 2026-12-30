package app.diktafon.structuring.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RtfToMarkdownLiteTest {

    private fun convert(rtf: String) = RtfToMarkdownLite.convert(rtf.toByteArray(Charsets.US_ASCII))

    @Test
    fun `prosty text bez formatovani`() {
        val result = convert("{\\rtf1\\ansi\\deff0 Hello world}")

        assertEquals("Hello world", result)
    }

    @Test
    fun `tucne formatovani se prevede na hvezdicky`() {
        // Druha mezera za \b0 je schvalne (bezna RTF konvence) - prvni mezera za ridicim
        // slovem je jen oddelovac, ktery se nevypisuje, druha uz je skutecny viditelny znak.
        val result = convert("{\\rtf1 \\b Bold\\b0  text}")

        assertEquals("**Bold** text", result)
    }

    @Test
    fun `kurziva se prevede na jednu hvezdicku`() {
        val result = convert("{\\rtf1 \\i Italic\\i0  text}")

        assertEquals("*Italic* text", result)
    }

    @Test
    fun `soucasne tucne i kurziva - vyhrava tucne (MarkdownLite nepodporuje kombinaci)`() {
        val result = convert("{\\rtf1 \\b\\i BoldItalic\\i0\\b0  text}")

        assertEquals("**BoldItalic** text", result)
    }

    @Test
    fun `par vytvori novy radek`() {
        val result = convert("{\\rtf1 Line1\\par Line2}")

        assertEquals("Line1\nLine2", result)
    }

    @Test
    fun `fonttbl a dalsi destination skupiny se preskoci i bez hvezdicky`() {
        val result = convert("{\\rtf1{\\fonttbl{\\f0 Arial;}}Hello}")

        assertEquals("Hello", result)
    }

    @Test
    fun `skupina oznacena hvezdickou se preskoci i s neznamym nazvem`() {
        val result = convert("{\\rtf1{\\*\\unknowndest Hidden text}Visible}")

        assertEquals("Visible", result)
    }

    @Test
    fun `hex escape dekoduje ceskou diakritiku podle CP1250`() {
        // \'e8 je bajt 0xE8 - v CP1250 pismeno c s hackem
        val result = convert("{\\rtf1\\ansicpg1250 \\'e8au}")

        assertEquals("čau", result)
    }

    @Test
    fun `unicode escape preskoci nasledujici ansi fallback znak`() {
        // \u269 = U+010D (c s hackem); nasledujici "?" je ANSI fallback pro ctenare bez
        // podpory unicode a musi se zahodit, ne vypsat zdvojene.
        val result = convert("{\\rtf1 \\u269?au}")

        assertEquals("čau", result)
    }
}
