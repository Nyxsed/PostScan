package ru.nyxsed.postscan.features.imagepager.data

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SauceNaoParserTest {

    @Test
    fun `parses titles in several languages and source link`() {
        val body = """
            {
              "header": {"status": 0},
              "results": [
                {
                  "header": {"similarity": "93.45", "index_name": "H-Mags"},
                  "data": {
                    "title": "Original &amp; Title",
                    "eng_name": "English Title",
                    "jp_name": "日本語タイトル",
                    "author_name": "Author Name",
                    "ext_urls": ["https://example.com/source"]
                  }
                }
              ]
            }
        """.trimIndent()

        val matches = SauceNaoParser.parse(body)

        assertEquals(1, matches.size)
        assertEquals(93.45f, matches.single().similarity, 0.01f)
        assertEquals(listOf("English Title", "日本語タイトル", "Original & Title"), matches.single().titles)
        assertEquals("Author Name", matches.single().author)
        assertEquals("https://example.com/source", matches.single().sourceUrl)
        assertEquals("H-Mags", matches.single().site)
    }

    @Test
    fun `skips low similarity results and duplicates`() {
        val body = """
            {
              "header": {"status": 0},
              "results": [
                {
                  "header": {"similarity": "12.0", "index_name": "Index"},
                  "data": {"title": "Low", "ext_urls": []}
                },
                {
                  "header": {"similarity": "80.0", "index_name": "Index"},
                  "data": {"title": "Same", "eng_name": "Same", "jp_name": "Same", "ext_urls": []}
                }
              ]
            }
        """.trimIndent()

        val matches = SauceNaoParser.parse(body)

        assertEquals(1, matches.size)
        assertEquals(listOf("Same"), matches.single().titles)
    }

    @Test
    fun `throws when VK status is not success`() {
        val body = """{"header": {"status": 3}, "results": []}"""

        assertFailsWith<IllegalArgumentException> { SauceNaoParser.parse(body) }
    }

    @Test
    fun `returns empty list for no results`() {
        val body = """{"header": {"status": 0}, "results": []}"""

        assertTrue(SauceNaoParser.parse(body).isEmpty())
    }
}
