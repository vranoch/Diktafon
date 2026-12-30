package app.diktafon.structuring.data

import app.diktafon.structuring.FakeExampleFileSource
import app.diktafon.structuring.domain.ExampleFileSource
import app.diktafon.structuring.domain.TemplateExampleFileOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.InputStream

class TemplateExampleFileReaderImplTest {

    private val reader = TemplateExampleFileReaderImpl()

    @Test
    fun `prosty text se vrati beze zmeny`() {
        val outcome = reader.read(FakeExampleFileSource(bytes = "Ahoj světe".toByteArray(Charsets.UTF_8)))

        assertEquals(TemplateExampleFileOutcome.Success("Ahoj světe"), outcome)
    }

    @Test
    fun `UTF-8 BOM se odstrani`() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val outcome = reader.read(FakeExampleFileSource(bytes = bom + "Ahoj".toByteArray(Charsets.UTF_8)))

        assertEquals(TemplateExampleFileOutcome.Success("Ahoj"), outcome)
    }

    @Test
    fun `rtf obsah se prevede na MarkdownLite`() {
        val rtf = "{\\rtf1 \\b Bold\\b0  text}".toByteArray(Charsets.US_ASCII)
        val outcome = reader.read(FakeExampleFileSource(bytes = rtf))

        assertEquals(TemplateExampleFileOutcome.Success("**Bold** text"), outcome)
    }

    @Test
    fun `prazdny soubor je nepodporovany format`() {
        val outcome = reader.read(FakeExampleFileSource(bytes = ByteArray(0)))

        assertEquals(TemplateExampleFileOutcome.UnsupportedFormat, outcome)
    }

    @Test
    fun `nahodna binarni data jsou nepodporovany format`() {
        val binary = ByteArray(200) { it.toByte() } // obsahuje hodne neplatnych UTF-8 sekvenci
        val outcome = reader.read(FakeExampleFileSource(bytes = binary))

        assertEquals(TemplateExampleFileOutcome.UnsupportedFormat, outcome)
    }

    @Test
    fun `prilis velky soubor vrati TooLarge`() {
        val tooLarge = ByteArray((TemplateExampleFileReaderImpl.MAX_EXAMPLE_FILE_SIZE_BYTES + 1).toInt()) { 'a'.code.toByte() }
        val outcome = reader.read(FakeExampleFileSource(bytes = tooLarge))

        assertEquals(TemplateExampleFileOutcome.TooLarge, outcome)
    }

    @Test
    fun `chyba pri cteni se vrati jako ReadError`() {
        val failingSource = object : ExampleFileSource {
            override val fileName: String? = null
            override fun openInputStream(): InputStream = throw IOException("selhalo")
        }

        val outcome = reader.read(failingSource)

        assertTrue(outcome is TemplateExampleFileOutcome.ReadError)
    }
}
