package app.diktafon.structuring.domain

import android.net.Uri
import java.io.InputStream

// Zdroj dat pro nacitani vzoroveho textu sablony ze souboru - stejny ucel jako AudioSource
// pro import nahravky, ale samostatny (nazev by byl matouci pro textovy soubor).
interface ExampleFileSource {
    val fileName: String?
    fun openInputStream(): InputStream
}

interface ExampleFileSourceFactory {
    fun fromUri(uri: Uri): ExampleFileSource
}

sealed interface TemplateExampleFileOutcome {
    data class Success(val text: String) : TemplateExampleFileOutcome
    data object UnsupportedFormat : TemplateExampleFileOutcome
    data object TooLarge : TemplateExampleFileOutcome
    data class ReadError(val cause: Throwable) : TemplateExampleFileOutcome
}

// Nacte vzorovy text sablony z externiho souboru (TXT nebo RTF) - viz FR-TPL-004. Format se
// pozna ze samotneho obsahu (magicke "{\rtf" na zacatku RTF souboru), ne z MIME typu nahlaseneho
// systemovym pickerem - ten muze byt nespolehlivy (viz FR-AUD-002/ADR k importu nahravek, kde
// se ze stejneho duvodu prestalo spolehat na MIME filtr).
interface TemplateExampleFileReader {
    fun read(source: ExampleFileSource): TemplateExampleFileOutcome
}
