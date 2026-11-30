package com.bimbinganta.shared.util

import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto

object CitationFormatter {

    /**
     * Formats a [JournalReferenceDto] according to APA 7th Edition rules.
     * Gracefully handles 0, 1, 2, 3–20, and 21+ authors as well as missing optional fields.
     */
    fun formatApa7(ref: JournalReferenceDto): String {
        val formattedAuthors = ref.authors.mapNotNull(::formatApaAuthor)
        val yearPart = ref.publishedYear?.let { "($it)." } ?: "(n.d.)."
        val cleanTitle = ref.title.trim().ifEmpty { "Untitled" }
        val titleWithPeriod = ensureTerminalPunctuation(cleanTitle)
        val container = ref.containerTitle?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedDoi = ref.doi?.let { DoiNormalizer.normalize(it) }?.takeIf { it.isNotEmpty() }
        val linkPart = normalizedDoi?.let { "https://doi.org/$it" }
            ?: ref.url?.trim()?.takeIf { it.isNotEmpty() }

        val parts = mutableListOf<String>()

        if (formattedAuthors.isNotEmpty()) {
            val authorSegment = joinApaAuthors(formattedAuthors)
            parts.add(if (authorSegment.endsWith(".")) authorSegment else "$authorSegment.")
            parts.add(yearPart)
            parts.add(titleWithPeriod)
        } else {
            parts.add(titleWithPeriod)
            parts.add(yearPart)
        }

        if (container != null) {
            parts.add(ensureTerminalPunctuation(container))
        }

        if (linkPart != null) {
            parts.add(linkPart)
        }

        return parts.joinToString(" ")
    }

    /**
     * Formats a [JournalReferenceDto] according to IEEE citation style.
     * Gracefully handles 0, 1, 2, 3–6, and 7+ authors as well as missing optional fields.
     */
    fun formatIeee(ref: JournalReferenceDto): String {
        val formattedAuthors = ref.authors.mapNotNull(::formatIeeeAuthor)
        val cleanTitle = ref.title.trim().ifEmpty { "Untitled" }.trimEnd('.')
        val container = ref.containerTitle?.trim()?.takeIf { it.isNotEmpty() }?.trimEnd('.')
        val year = ref.publishedYear?.toString()
        val normalizedDoi = ref.doi?.let { DoiNormalizer.normalize(it) }?.takeIf { it.isNotEmpty() }

        val tailParts = mutableListOf<String>()
        if (container != null) tailParts.add(container)
        if (year != null) tailParts.add(year)
        if (normalizedDoi != null) tailParts.add("doi: $normalizedDoi")

        val sb = StringBuilder()

        if (formattedAuthors.isNotEmpty()) {
            sb.append(joinIeeeAuthors(formattedAuthors))
            sb.append(", ")
        }

        if (tailParts.isNotEmpty()) {
            sb.append("\"").append(cleanTitle).append(",\" ")
            sb.append(tailParts.joinToString(", "))
            sb.append(".")
        } else {
            sb.append("\"").append(cleanTitle).append(".\"")
        }

        return sb.toString()
    }

    private fun formatApaAuthor(author: JournalAuthorDto): String? {
        val family = author.family?.trim()?.takeIf { it.isNotEmpty() }
        val given = author.given?.trim()?.takeIf { it.isNotEmpty() }
        val name = author.name?.trim()?.takeIf { it.isNotEmpty() }

        return when {
            family != null && given != null -> {
                val initials = extractInitials(given)
                if (initials.isNotEmpty()) "$family, $initials" else family
            }
            family != null -> family
            name != null -> name
            given != null -> given
            else -> null
        }
    }

    private fun formatIeeeAuthor(author: JournalAuthorDto): String? {
        val family = author.family?.trim()?.takeIf { it.isNotEmpty() }
        val given = author.given?.trim()?.takeIf { it.isNotEmpty() }
        val name = author.name?.trim()?.takeIf { it.isNotEmpty() }

        return when {
            family != null && given != null -> {
                val initials = extractInitials(given)
                if (initials.isNotEmpty()) "$initials $family" else family
            }
            family != null -> family
            name != null -> name
            given != null -> given
            else -> null
        }
    }

    private fun extractInitials(given: String): String {
        val tokens = given.split(Regex("\\s+")).filter { it.isNotBlank() }
        return tokens.mapNotNull { token ->
            val clean = token.trim().trimEnd('.')
            if (clean.isEmpty()) {
                null
            } else if (clean.contains('-')) {
                clean.split('-')
                    .mapNotNull { part -> part.firstOrNull()?.uppercaseChar()?.let { "$it." } }
                    .joinToString("-")
                    .takeIf { it.isNotEmpty() }
            } else {
                "${clean.first().uppercaseChar()}."
            }
        }.joinToString(" ")
    }

    private fun joinApaAuthors(authors: List<String>): String = when (authors.size) {
        0 -> ""
        1 -> authors[0]
        2 -> "${authors[0]}, & ${authors[1]}"
        in 3..20 -> "${authors.dropLast(1).joinToString(", ")}, & ${authors.last()}"
        else -> "${authors.take(19).joinToString(", ")}, ... ${authors.last()}"
    }

    private fun joinIeeeAuthors(authors: List<String>): String = when (authors.size) {
        0 -> ""
        1 -> authors[0]
        2 -> "${authors[0]} and ${authors[1]}"
        in 3..6 -> "${authors.dropLast(1).joinToString(", ")}, and ${authors.last()}"
        else -> "${authors[0]} et al."
    }

    private fun ensureTerminalPunctuation(text: String): String {
        val last = text.lastOrNull() ?: return text
        return if (last == '.' || last == '?' || last == '!') text else "$text."
    }
}
