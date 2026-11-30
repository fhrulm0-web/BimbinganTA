package com.bimbinganta.shared.util

import com.bimbinganta.shared.model.JournalAuthorDto
import com.bimbinganta.shared.model.JournalReferenceDto
import kotlin.test.Test
import kotlin.test.assertEquals

class CitationFormatterTest {

    private fun ref(
        authors: List<JournalAuthorDto>,
        title: String = "Deep Learning for Thesis Guidance",
        containerTitle: String? = "Journal of Academic Systems",
        publishedYear: Int? = 2024,
        doi: String? = "https://doi.org/10.1000/xyz123",
    ) = JournalReferenceDto(
        id = "ref-1",
        projectId = "proj-1",
        doi = doi,
        title = title,
        authors = authors,
        containerTitle = containerTitle,
        publishedYear = publishedYear,
    )

    @Test
    fun `formats APA 7th for 1 author`() {
        val r = ref(listOf(JournalAuthorDto(given = "Budi Santoso", family = "Pratama")))
        assertEquals(
            "Pratama, B. S. (2024). Deep Learning for Thesis Guidance. Journal of Academic Systems. https://doi.org/10.1000/xyz123",
            CitationFormatter.formatApa7(r),
        )
    }

    @Test
    fun `formats APA 7th for 2 authors`() {
        val r = ref(
            listOf(
                JournalAuthorDto(given = "Sari", family = "Wijaya"),
                JournalAuthorDto(given = "Andi Rahman", family = "Hakim"),
            ),
        )
        assertEquals(
            "Wijaya, S., & Hakim, A. R. (2024). Deep Learning for Thesis Guidance. Journal of Academic Systems. https://doi.org/10.1000/xyz123",
            CitationFormatter.formatApa7(r),
        )
    }

    @Test
    fun `formats APA 7th for 3 or more authors`() {
        val r = ref(
            listOf(
                JournalAuthorDto(given = "Sari", family = "Wijaya"),
                JournalAuthorDto(given = "Andi", family = "Hakim"),
                JournalAuthorDto(given = "Rina", family = "Putri"),
            ),
        )
        assertEquals(
            "Wijaya, S., Hakim, A., & Putri, R. (2024). Deep Learning for Thesis Guidance. Journal of Academic Systems. https://doi.org/10.1000/xyz123",
            CitationFormatter.formatApa7(r),
        )
    }

    @Test
    fun `formats APA 7th gracefully with missing fields`() {
        val r = ref(
            authors = emptyList(),
            title = "Pedoman Penulisan Skripsi",
            containerTitle = null,
            publishedYear = null,
            doi = null,
        )
        assertEquals(
            "Pedoman Penulisan Skripsi. (n.d.).",
            CitationFormatter.formatApa7(r),
        )
    }

    @Test
    fun `formats IEEE for 1, 2, 3, and 7+ authors`() {
        val one = ref(listOf(JournalAuthorDto(given = "Budi Santoso", family = "Pratama")))
        assertEquals(
            "B. S. Pratama, \"Deep Learning for Thesis Guidance,\" Journal of Academic Systems, 2024, doi: 10.1000/xyz123.",
            CitationFormatter.formatIeee(one),
        )

        val two = ref(
            listOf(
                JournalAuthorDto(given = "Sari", family = "Wijaya"),
                JournalAuthorDto(given = "Andi", family = "Hakim"),
            ),
        )
        assertEquals(
            "S. Wijaya and A. Hakim, \"Deep Learning for Thesis Guidance,\" Journal of Academic Systems, 2024, doi: 10.1000/xyz123.",
            CitationFormatter.formatIeee(two),
        )

        val three = ref(
            listOf(
                JournalAuthorDto(given = "Sari", family = "Wijaya"),
                JournalAuthorDto(given = "Andi", family = "Hakim"),
                JournalAuthorDto(given = "Rina", family = "Putri"),
            ),
        )
        assertEquals(
            "S. Wijaya, A. Hakim, and R. Putri, \"Deep Learning for Thesis Guidance,\" Journal of Academic Systems, 2024, doi: 10.1000/xyz123.",
            CitationFormatter.formatIeee(three),
        )

        val seven = ref((1..7).map { JournalAuthorDto(given = "Author$it", family = "Last$it") })
        assertEquals(
            "A. Last1 et al., \"Deep Learning for Thesis Guidance,\" Journal of Academic Systems, 2024, doi: 10.1000/xyz123.",
            CitationFormatter.formatIeee(seven),
        )
    }

    @Test
    fun `formats IEEE gracefully with missing optional fields`() {
        val minimal = ref(
            authors = emptyList(),
            title = "Manual Book Reference",
            containerTitle = null,
            publishedYear = null,
            doi = null,
        )
        assertEquals(
            "\"Manual Book Reference.\"",
            CitationFormatter.formatIeee(minimal),
        )
    }
}
