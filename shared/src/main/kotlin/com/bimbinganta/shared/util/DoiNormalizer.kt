package com.bimbinganta.shared.util

object DoiNormalizer {
    private val DOI_PREFIX_REGEX = Regex("^(?i)(?:doi\\s*:\\s*)+")
    private val URL_PREFIX_REGEX = Regex("^(?i)(?:https?://)?(?:dx\\.)?doi\\.org/+")
    private val VALID_DOI_REGEX = Regex("^10\\.\\d{4,9}/\\S+$")

    /**
     * Normalizes raw DOI input by stripping surrounding whitespace,
     * `doi:` prefixes, and `http(s)://(dx.)doi.org/` URL prefixes.
     */
    fun normalize(input: String): String {
        var value = input.trim()
        if (value.isEmpty()) return ""

        // Repeatedly strip prefixes in case they are nested (e.g. "doi: https://doi.org/10.xxxx/...")
        var previous: String
        do {
            previous = value
            value = value.trim()
            value = DOI_PREFIX_REGEX.replaceFirst(value, "")
            value = URL_PREFIX_REGEX.replaceFirst(value, "")
            value = value.trimStart('/')
        } while (value != previous)

        // Strip any remaining internal whitespace accidentally copied around the DOI
        return value.replace(Regex("\\s+"), "")
    }

    /**
     * Returns a lowercase canonical key for case-insensitive cache lookups and duplicate detection.
     */
    fun canonicalKey(input: String): String = normalize(input).lowercase()

    /**
     * Checks whether the normalized string conforms to the standard Crossref DOI syntax (`10.xxxx/...`).
     */
    fun isValidFormat(input: String): Boolean {
        val normalized = normalize(input)
        return normalized.isNotEmpty() && VALID_DOI_REGEX.matches(normalized)
    }

    /**
     * Returns the canonical resolver URL (`https://doi.org/<normalized>`) or empty string if blank.
     */
    fun toUrl(input: String): String {
        val normalized = normalize(input)
        return if (normalized.isEmpty()) "" else "https://doi.org/$normalized"
    }
}
