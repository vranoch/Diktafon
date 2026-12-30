package app.diktafon.structuring.data

import app.diktafon.structuring.domain.ExampleFileSource
import app.diktafon.structuring.domain.RtfToMarkdownLite
import app.diktafon.structuring.domain.TemplateExampleFileOutcome
import app.diktafon.structuring.domain.TemplateExampleFileReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject

// Format se pozna z obsahu souboru (magicke "{\rtf" na zacatku RTF souboru), ne z MIME typu,
// ktery systemovy picker nahlasi - ten muze byt nespolehlivy stejne jako u importu nahravky
// (viz FR-AUD-002). Vse ostatni se bere jako prosty text (UTF-8, s rozpoznanim BOM).
class TemplateExampleFileReaderImpl @Inject constructor() : TemplateExampleFileReader {

    override fun read(source: ExampleFileSource): TemplateExampleFileOutcome {
        val bytes = try {
            source.openInputStream().use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > MAX_EXAMPLE_FILE_SIZE_BYTES) return TemplateExampleFileOutcome.TooLarge
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            }
        } catch (e: IOException) {
            return TemplateExampleFileOutcome.ReadError(e)
        }

        if (bytes.isEmpty()) return TemplateExampleFileOutcome.UnsupportedFormat

        return if (looksLikeRtf(bytes)) {
            TemplateExampleFileOutcome.Success(RtfToMarkdownLite.convert(bytes))
        } else {
            decodeAsText(bytes)
        }
    }

    private fun looksLikeRtf(bytes: ByteArray): Boolean {
        val prefix = bytes.copyOfRange(0, minOf(bytes.size, 16)).toString(Charsets.US_ASCII)
        return prefix.trimStart().startsWith("{\\rtf")
    }

    private fun decodeAsText(bytes: ByteArray): TemplateExampleFileOutcome {
        val withoutBom = stripUtf8Bom(bytes)
        val text = String(withoutBom, Charsets.UTF_8)
        // Nahodny binarni soubor po dekodovani jako UTF-8 typicky obsahuje hodne neplatnych
        // sekvenci (nahrazeny znakem U+FFFD) - kratke platne texty by mely byt bez nich.
        val invalidCount = text.count { it == '\uFFFD' }
        if (invalidCount > 0 && invalidCount > text.length / 20) {
            return TemplateExampleFileOutcome.UnsupportedFormat
        }
        return TemplateExampleFileOutcome.Success(text)
    }

    private fun stripUtf8Bom(bytes: ByteArray): ByteArray {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        return if (bytes.size >= 3 && bytes.copyOfRange(0, 3).contentEquals(bom)) {
            bytes.copyOfRange(3, bytes.size)
        } else {
            bytes
        }
    }

    companion object {
        const val MAX_EXAMPLE_FILE_SIZE_BYTES = 2L * 1024 * 1024
    }
}
