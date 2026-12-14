package com.wordpress.swiateklukasz.gk2.core.data.calc

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Kodowanie wejść i wyników obliczeń do kolumn JSON tabeli `calculations`. */
object CalculationJson {
    /** Wersja formatu JSON; podbić przy niekompatybilnej zmianie klas i dopisać konwersję w [decodeInput]. */
    const val FORMAT_VERSION = 1

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true // nowsze pola z przyszłych wersji nie psują odczytu
    }

    fun encodeInput(input: CalculationInput): String = json.encodeToString(CalculationInput.serializer(), input)

    /** Stała nazwa typu (`@SerialName`), odporna na zaciemnianie nazw klas przez R8. */
    fun typeOf(input: CalculationInput): String =
        json.parseToJsonElement(encodeInput(input)).jsonObject.getValue("type").jsonPrimitive.content

    fun decodeInput(text: String, formatVersion: Int = FORMAT_VERSION): CalculationInput {
        require(formatVersion <= FORMAT_VERSION) { "Zapis z nowszej wersji aplikacji ($formatVersion)" }
        return json.decodeFromString(CalculationInput.serializer(), text)
    }

    fun encodeOutput(output: CalculationOutput): String = json.encodeToString(CalculationOutput.serializer(), output)

    fun decodeOutput(text: String): CalculationOutput = json.decodeFromString(CalculationOutput.serializer(), text)
}
