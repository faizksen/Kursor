package dev.faizksen.kursor.model

fun canonicalDecimal(typed: String): String = buildString {
    var separated = false

    for (character in typed) {
        when {
            character in '0'..'9' -> append(character)
            !separated && (character == '.' || character == ',') -> {
                separated = true
                append('.')
            }
        }
    }
}
