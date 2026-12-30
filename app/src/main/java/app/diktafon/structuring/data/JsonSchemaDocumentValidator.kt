package app.diktafon.structuring.data

import app.diktafon.structuring.domain.StructuredDocumentValidator
import app.diktafon.structuring.domain.Template
import app.diktafon.structuring.domain.ValidationOutcome
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import javax.inject.Inject

class JsonSchemaDocumentValidator @Inject constructor() : StructuredDocumentValidator {

    override fun validate(rawJson: String, template: Template): ValidationOutcome {
        val jsonObject = try {
            Json.parseToJsonElement(rawJson) as? JsonObject ?: return ValidationOutcome.InvalidJson
        } catch (e: SerializationException) {
            return ValidationOutcome.InvalidJson
        }

        val fields = mutableMapOf<String, String?>()
        val missing = mutableListOf<String>()
        for (field in template.fields) {
            val element = jsonObject[field.key]
            val text = when {
                element == null || element is JsonNull -> null
                // Model mel vratit prostou hodnotu, ale obcas vrati vnorene pole/objekt (napr. u
                // poli jako "ucastnici" se misto "Jan, Petr" rozhodne vratit seznam) - misto
                // syrove JSON syntaxe (slozene/hranate zavorky, uvozovky) se vypisi jen skutecne
                // hodnoty, spojene carkou.
                element is JsonPrimitive -> element.contentOrNull
                else -> flattenJsonToText(element).ifBlank { null }
            }
            fields[field.key] = text
            if (field.required && text.isNullOrBlank()) {
                missing += field.key
            }
        }

        return ValidationOutcome.Valid(fields = fields, missingRequiredFields = missing)
    }
}

private fun flattenJsonToText(element: JsonElement): String = when (element) {
    is JsonNull -> ""
    is JsonArray -> element.joinToString(", ") { flattenJsonToText(it) }
    is JsonObject -> element.values.joinToString(", ") { flattenJsonToText(it) }
    is JsonPrimitive -> element.contentOrNull.orEmpty()
}
