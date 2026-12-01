package com.hsa.quizletoffline.data.remote

import com.google.gson.annotations.SerializedName

// --- Free Dictionary API DTOs (https://api.dictionaryapi.dev/api/v2/entries/en/{word}) ---

data class DictionaryEntryResponse(
    @SerializedName("word") val word: String? = null,
    @SerializedName("phonetic") val phonetic: String? = null,
    @SerializedName("phonetics") val phonetics: List<PhoneticDto>? = null,
    @SerializedName("meanings") val meanings: List<MeaningDto>? = null
)

data class PhoneticDto(
    @SerializedName("text") val text: String? = null,
    @SerializedName("audio") val audio: String? = null
)

data class MeaningDto(
    @SerializedName("partOfSpeech") val partOfSpeech: String? = null,
    @SerializedName("definitions") val definitions: List<DefinitionDto>? = null
)

data class DefinitionDto(
    @SerializedName("definition") val definition: String? = null,
    @SerializedName("example") val example: String? = null
)

// --- MyMemory Translation API DTOs (https://api.mymemory.translated.net/get?q={word}&langpair=en|vi) ---

data class MyMemoryResponse(
    @SerializedName("responseData") val responseData: MyMemoryResponseData? = null,
    @SerializedName("responseStatus") val responseStatus: Int? = null
)

data class MyMemoryResponseData(
    @SerializedName("translatedText") val translatedText: String? = null
)

// --- Unified Smart Auto-Fill Domain Result ---

data class WordAutoFillResult(
    val term: String,
    val vietnameseMeaning: String,
    val englishDefinition: String,
    val ipa: String,
    val partOfSpeech: String,
    val exampleSentence: String
) {
    val hasUsefulData: Boolean
        get() = vietnameseMeaning.isNotBlank() || englishDefinition.isNotBlank() || ipa.isNotBlank()
}
