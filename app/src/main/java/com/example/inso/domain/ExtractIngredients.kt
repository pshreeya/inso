package com.example.inso.domain

class ExtractIngredients {
    /** Returns the cleaned ingredient block, or null if none was found. */
    operator fun invoke(ocrText: String): String? {
        if (ocrText.isBlank()) return null
        val match = START.find(ocrText)
        if (match == null) {
            // Fallback: return the trimmed OCR text if non-empty
            return ocrText.trim().ifEmpty { null }
        }
        val afterStart = ocrText.substring(match.range.last + 1)
        val end = STOP.find(afterStart)?.range?.first ?: afterStart.length

        val extracted = afterStart.substring(0, end)
            .replace(WHITESPACE, " ")
            .trim()

        return extracted.ifEmpty { ocrText.trim().ifEmpty { null } }
    }

    private companion object {
        val START = Regex("""(?i)[il1]ngredients\s*:?""")
        val STOP = Regex("""(?i)\b(contains\s*:|may contain|allergens?|nutrition|valeur nutritive|contient|[il1]ngr[eé]dients)""")
        val WHITESPACE = Regex("""\s+""")
    }
}
