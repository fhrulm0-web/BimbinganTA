package com.bimbinganta.shared.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DoiNormalizerTest {

    @Test
    fun `strips raw whitespace and standard URL prefixes`() {
        assertEquals("10.1038/s41586-021-03292-x", DoiNormalizer.normalize("10.1038/s41586-021-03292-x"))
        assertEquals("10.1038/s41586-021-03292-x", DoiNormalizer.normalize("  10.1038/s41586-021-03292-x  "))
        assertEquals(
            "10.1038/s41586-021-03292-x",
            DoiNormalizer.normalize("https://doi.org/10.1038/s41586-021-03292-x"),
        )
        assertEquals("10.1038/s41586-021-03292-x", DoiNormalizer.normalize("http://doi.org/10.1038/s41586-021-03292-x"))
        assertEquals(
            "10.1038/s41586-021-03292-x",
            DoiNormalizer.normalize("https://dx.doi.org/10.1038/s41586-021-03292-x"),
        )
        assertEquals(
            "10.1038/s41586-021-03292-x",
            DoiNormalizer.normalize("http://dx.doi.org/10.1038/s41586-021-03292-x"),
        )
        assertEquals("10.1038/s41586-021-03292-x", DoiNormalizer.normalize("doi:10.1038/s41586-021-03292-x"))
        assertEquals(
            "10.1038/s41586-021-03292-x",
            DoiNormalizer.normalize("DOI:  https://DX.DOI.ORG/10.1038/s41586-021-03292-x "),
        )
    }

    @Test
    fun `handles empty input and validates format`() {
        assertEquals("", DoiNormalizer.normalize("   "))
        assertFalse(DoiNormalizer.isValidFormat(""))
        assertFalse(DoiNormalizer.isValidFormat("not-a-doi"))
        assertTrue(DoiNormalizer.isValidFormat("https://doi.org/10.1109/ACCESS.2023.1234567"))
        assertEquals(
            "10.1109/access.2023.1234567",
            DoiNormalizer.canonicalKey("DOI: https://doi.org/10.1109/ACCESS.2023.1234567"),
        )
        assertEquals(
            "https://doi.org/10.1109/ACCESS.2023.1234567",
            DoiNormalizer.toUrl("doi:10.1109/ACCESS.2023.1234567"),
        )
    }
}
