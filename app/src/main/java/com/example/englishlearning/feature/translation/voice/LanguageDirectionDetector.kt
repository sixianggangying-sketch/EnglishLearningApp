package com.example.englishlearning

internal fun detectEnglishInputLanguage(text: String, fallbackEnglish: Boolean): Boolean {
    var hanCount = 0
    var latinCount = 0
    text.codePoints().forEach { codePoint ->
        when (Character.UnicodeScript.of(codePoint)) {
            Character.UnicodeScript.HAN -> hanCount++
            Character.UnicodeScript.LATIN -> if (Character.isLetter(codePoint)) latinCount++
            else -> Unit
        }
    }
    return when {
        hanCount == 0 && latinCount > 0 -> true
        latinCount == 0 && hanCount > 0 -> false
        hanCount > latinCount -> false
        latinCount > hanCount -> true
        else -> fallbackEnglish
    }
}
