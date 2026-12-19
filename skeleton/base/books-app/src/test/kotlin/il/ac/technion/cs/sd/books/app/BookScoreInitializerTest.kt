package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Unit tests: checks what setup writes to each direction. File names are not checked. */
class BookScoreInitializerTest {

    private val reviewerFiles = mutableMapOf<String, LineStorage>()
    private val bookFiles = mutableMapOf<String, LineStorage>()
    private val initializer: BookScoreInitializer =
        BookScoreInitializerImpl(libraryOver(reviewerFiles), libraryOver(bookFiles))

    private fun libraryOver(files: MutableMap<String, LineStorage>) = mockk<StorageLibrary> {
        every { open(any()) } answers { files.getOrPut(firstArg()) { InMemoryLineStorage() } }
    }

    /** The ID to score map in each file that is not empty. If an ID has several lines, the last one counts. */
    private fun contentOf(files: Map<String, LineStorage>): Set<Map<String, String>> =
        files.values.map { file ->
            (0 until file.numberOfLines()).map(file::read)
                .associate { it.substringBefore(" ") to it.substringAfter(" ") }
        }.filter { it.isNotEmpty() }.toSet()

    private fun assertNothingSaved() {
        assertEquals(emptySet<Map<String, String>>(), contentOf(reviewerFiles))
        assertEquals(emptySet<Map<String, String>>(), contentOf(bookFiles))
    }

    @Test
    fun `a review is saved for its reviewer and for its book with the same score`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10)))

        assertEquals(setOf(mapOf("Foobar" to "10")), contentOf(reviewerFiles))
        assertEquals(setOf(mapOf("123" to "10")), contentOf(bookFiles))
    }

    @Test
    fun `all the reviews inside one Reviewer element are saved`() {
        initializer.setup(
            """<Root><Reviewer Id="123">
                 <Review><Id>Foobar</Id><Score>1</Score></Review>
                 <Review><Id>Moobar</Id><Score>3</Score></Review>
               </Reviewer></Root>"""
        )

        assertEquals(setOf(mapOf("Foobar" to "1", "Moobar" to "3")), contentOf(reviewerFiles))
        assertEquals(setOf(mapOf("123" to "1"), mapOf("123" to "3")), contentOf(bookFiles))
    }

    @Test
    fun `reviews of a reviewer who appears several times are collected`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10), Review("456", "Foobar", 5), Review("123", "Boobar", 3)))

        assertEquals(
            setOf(mapOf("Foobar" to "10", "Boobar" to "3"), mapOf("Foobar" to "5")),
            contentOf(reviewerFiles)
        )
        assertEquals(
            setOf(mapOf("123" to "10", "456" to "5"), mapOf("123" to "3")),
            contentOf(bookFiles)
        )
    }

    @Test
    fun `the last review replaces earlier ones for both the reviewer and the book`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10), Review("123", "Foobar", 7), Review("123", "Foobar", 2)))

        assertEquals(setOf(mapOf("Foobar" to "2")), contentOf(reviewerFiles))
        assertEquals(setOf(mapOf("123" to "2")), contentOf(bookFiles))
    }

    @Test
    fun `the last review counts when both are in the same Reviewer element`() {
        initializer.setup(
            """<Root><Reviewer Id="123">
                 <Review><Id>Foobar</Id><Score>9</Score></Review>
                 <Review><Id>Foobar</Id><Score>4</Score></Review>
               </Reviewer></Root>"""
        )

        assertEquals(setOf(mapOf("Foobar" to "4")), contentOf(reviewerFiles))
        assertEquals(setOf(mapOf("123" to "4")), contentOf(bookFiles))
    }

    @Test
    fun `a reviewer without reviews adds no reviews`() {
        initializer.setup("""<Root><Reviewer Id="123"></Reviewer><Reviewer Id="456"/></Root>""")

        assertNothingSaved()
    }

    @Test
    fun `a file without reviewers adds no reviews`() {
        initializer.setup("<Root></Root>")

        assertNothingSaved()
    }

    @Test
    fun `escaped characters in IDs are saved unescaped`() {
        initializer.setup(xmlOf(Review("A&amp;B", "1&lt;2", 6)))

        assertEquals(setOf(mapOf("1<2" to "6")), contentOf(reviewerFiles))
        assertEquals(setOf(mapOf("A&B" to "6")), contentOf(bookFiles))
    }

    @Test
    fun `IDs that are not in English are saved unchanged`() {
        initializer.setup(xmlOf(Review("דנה", "חולית", 9)))

        assertEquals(setOf(mapOf("חולית" to "9")), contentOf(reviewerFiles))
    }
}
