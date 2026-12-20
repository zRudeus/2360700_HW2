package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import il.ac.technion.cs.sd.books.lib.readTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Unit tests: checks the two tables setup writes, one by reviewer and one by book. */
class BookScoreInitializerTest {

    private val reviewersLibrary = StorageLibraryTable(InMemoryLineStorageFactory())
    private val booksLibrary = StorageLibraryTable(InMemoryLineStorageFactory())
    private val initializer: BookScoreInitializer = BookScoreInitializerImpl(reviewersLibrary, booksLibrary)

    /** The saved "score otherId" lines of a key, as a map from the other ID to the score. */
    private fun scoresOf(lines: List<String>): Map<String, String> =
        lines.associate { it.substringAfter(" ") to it.substringBefore(" ") }

    private fun byReviewer(id: String) = scoresOf(reviewersLibrary.readTable(REVIEWER_TABLE)[id])

    private fun byBook(id: String) = scoresOf(booksLibrary.readTable(BOOK_TABLE)[id])

    @Test
    fun `a review is saved for its reviewer and for its book with the same score`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10)))

        assertEquals(mapOf("Foobar" to "10"), byReviewer("123"))
        assertEquals(mapOf("123" to "10"), byBook("Foobar"))
    }

    @Test
    fun `all the reviews inside one Reviewer element are saved`() {
        initializer.setup(
            """<Root><Reviewer Id="123">
                 <Review><Id>Foobar</Id><Score>1</Score></Review>
                 <Review><Id>Moobar</Id><Score>3</Score></Review>
               </Reviewer></Root>"""
        )

        assertEquals(mapOf("Foobar" to "1", "Moobar" to "3"), byReviewer("123"))
        assertEquals(mapOf("123" to "1"), byBook("Foobar"))
        assertEquals(mapOf("123" to "3"), byBook("Moobar"))
    }

    @Test
    fun `reviews of a reviewer who appears several times are collected`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10), Review("456", "Foobar", 5), Review("123", "Boobar", 3)))

        assertEquals(mapOf("Foobar" to "10", "Boobar" to "3"), byReviewer("123"))
        assertEquals(mapOf("Foobar" to "5"), byReviewer("456"))
        assertEquals(mapOf("123" to "10", "456" to "5"), byBook("Foobar"))
        assertEquals(mapOf("123" to "3"), byBook("Boobar"))
    }

    @Test
    fun `the last review replaces earlier ones for both the reviewer and the book`() {
        initializer.setup(xmlOf(Review("123", "Foobar", 10), Review("123", "Foobar", 7), Review("123", "Foobar", 2)))

        assertEquals(listOf("2 Foobar"), reviewersLibrary.readTable(REVIEWER_TABLE)["123"])
        assertEquals(listOf("2 123"), booksLibrary.readTable(BOOK_TABLE)["Foobar"])
    }

    @Test
    fun `the last review counts when both are in the same Reviewer element`() {
        initializer.setup(
            """<Root><Reviewer Id="123">
                 <Review><Id>Foobar</Id><Score>9</Score></Review>
                 <Review><Id>Foobar</Id><Score>4</Score></Review>
               </Reviewer></Root>"""
        )

        assertEquals(mapOf("Foobar" to "4"), byReviewer("123"))
        assertEquals(mapOf("123" to "4"), byBook("Foobar"))
    }

    @Test
    fun `a reviewer without reviews adds no reviews`() {
        initializer.setup("""<Root><Reviewer Id="123"></Reviewer><Reviewer Id="456"/></Root>""")

        assertEquals(emptyMap<String, String>(), byReviewer("123"))
        assertEquals(emptyMap<String, String>(), byReviewer("456"))
    }

    @Test
    fun `a file without reviewers adds no reviews`() {
        initializer.setup("<Root></Root>")

        assertEquals(emptyMap<String, String>(), byReviewer("123"))
    }

    @Test
    fun `escaped characters in IDs are saved unescaped`() {
        initializer.setup(xmlOf(Review("A&amp;B", "1&lt;2", 6)))

        assertEquals(mapOf("1<2" to "6"), byReviewer("A&B"))
        assertEquals(mapOf("A&B" to "6"), byBook("1<2"))
    }

    @Test
    fun `IDs that are not in English are saved unchanged`() {
        initializer.setup(xmlOf(Review("דנה", "חולית", 9)))

        assertEquals(mapOf("חולית" to "9"), byReviewer("דנה"))
    }
}
