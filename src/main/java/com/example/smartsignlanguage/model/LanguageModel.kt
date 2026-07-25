package com.example.smartsignlanguage.model
data class LanguageModel(
    val code: String,          // e.g. "en", "ar", "de"
    val languageName: String,  // English
    val nativeName: String,   // English / Deutsch / العربية
    val flagRes: Int,         // drawable resource (flag icon)
    var isSelected: Boolean = false
)