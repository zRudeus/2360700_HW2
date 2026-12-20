package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import il.ac.technion.cs.sd.books.lib.writeTable
import io.mockk.spyk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Unit tests: the two tables are written directly, in the form the initializer uses. */
class BookScoreReaderTest {

    private val factory = spyk<LineStorageFactory>(InMemoryLineStorageFactory())
    private val reviewersLibrary = StorageLibraryTable(factory)
    private val booksLibrary = StorageLibraryTable(factory)
    private val reader: BookScoreReader = BookScoreReaderImpl(reviewersLibrary, booksLibrary)

    /** Writes the tables once, so call it at most once per test. */
    private fun givenReviews(vararg reviews: Review) {
        reviewersLibrary.writeTable(REVIEWER_TABLE, reviews.groupBy({ it.reviewerId }, { "${it.score} ${it.bookId}" }))
        booksLibrary.writeTable(BOOK_TABLE, reviews.groupBy({ it.bookId }, { "${it.score} ${it.reviewerId}" }))
    }

    // ---------- one review ----------

    @Test
    fun `gaveReview is true only for a book the reviewer reviewed`() {
        givenReviews(Review("123", "Foobar", 10), Review("456", "Moobar", 3))

        assertTrue(reader.gaveReview("123", "Foobar"))
        assertFalse(reader.gaveReview("123", "Moobar"))
    }

    @Test
    fun `gaveReview is false when the reviewer or the book does not exist`() {
        givenReviews(Review("123", "Foobar", 10))

        assertFalse(reader.gaveReview("999", "Foobar"))
        assertFalse(reader.gaveReview("123", "Nobar"))
        assertFalse(reader.gaveReview("999", "Nobar"))
    }

    @Test
    fun `getScore returns the score of the requested book`() {
        givenReviews(Review("123", "Foobar", 10), Review("123", "Moobar", 1), Review("456", "Moobar", 7))

        assertEquals(10, reader.getScore("123", "Foobar"))
        assertEquals(1, reader.getScore("123", "Moobar"))
        assertEquals(7, reader.getScore("456", "Moobar"))
    }

    @Test
    fun `getScore returns null when there is no such review, reviewer or book`() {
        givenReviews(Review("123", "Foobar", 10), Review("456", "Moobar", 3))

        assertNull(reader.getScore("123", "Moobar"))
        assertNull(reader.getScore("999", "Foobar"))
        assertNull(reader.getScore("123", "Nobar"))
    }

    @Test
    fun `IDs that only start with the requested ID do not match`() {
        givenReviews(Review("123", "Foobar", 10))

        assertFalse(reader.gaveReview("123", "Foo"))
        assertNull(reader.getScore("123", "Foo"))
        assertNull(reader.getScore("12", "Foobar"))
    }

    // ---------- queries about a reviewer ----------

    @Test
    fun `getReviewedBooks returns the books sorted`() {
        givenReviews(Review("123", "c", 1), Review("123", "a", 3), Review("456", "d", 4), Review("123", "b", 2))

        assertEquals(listOf("a", "b", "c"), reader.getReviewedBooks("123"))
    }

    @Test
    fun `getAllReviewsByReviewer maps each book to the reviewer's score`() {
        givenReviews(Review("123", "Foobar", 10), Review("123", "Moobar", 3), Review("456", "Foobar", 1))

        assertEquals(mapOf("Foobar" to 10, "Moobar" to 3), reader.getAllReviewsByReviewer("123"))
    }

    @Test
    fun `getAverageScoreForReviewer is not rounded`() {
        givenReviews(Review("123", "Foobar", 10), Review("123", "Moobar", 3), Review("456", "Foobar", 1))

        assertEquals(6.5, reader.getAverageScoreForReviewer("123"))
    }

    @Test
    fun `queries about a reviewer who does not exist return nothing`() {
        assertEquals(emptyList<String>(), reader.getReviewedBooks("999"))
        assertEquals(emptyMap<String, Int>(), reader.getAllReviewsByReviewer("999"))
        assertNull(reader.getAverageScoreForReviewer("999"))
    }

    @Test
    fun `getAverageScoreForReviewer is null for a reviewer who exists without reviews`() {
        reviewersLibrary.writeTable(REVIEWER_TABLE, mapOf("123" to emptyList()))

        assertNull(reader.getAverageScoreForReviewer("123"))
    }

    // ---------- queries about a book ----------

    @Test
    fun `getReviewers returns the reviewers sorted`() {
        givenReviews(Review("c", "Foobar", 1), Review("a", "Foobar", 3), Review("d", "Moobar", 4), Review("b", "Foobar", 2))

        assertEquals(listOf("a", "b", "c"), reader.getReviewers("Foobar"))
    }

    @Test
    fun `getReviewsForBook maps each reviewer to the score they gave`() {
        givenReviews(Review("123", "Foobar", 10), Review("456", "Foobar", 1), Review("123", "Moobar", 3))

        assertEquals(mapOf("123" to 10, "456" to 1), reader.getReviewsForBook("Foobar"))
    }

    @Test
    fun `getAverageScoreForBook is not rounded`() {
        givenReviews(Review("123", "Foobar", 10), Review("456", "Foobar", 1), Review("123", "Moobar", 3))

        assertEquals(5.5, reader.getAverageScoreForBook("Foobar"))
    }

    @Test
    fun `queries about a book that does not exist return nothing`() {
        assertEquals(emptyList<String>(), reader.getReviewers("Nobar"))
        assertEquals(emptyMap<String, Int>(), reader.getReviewsForBook("Nobar"))
        assertNull(reader.getAverageScoreForBook("Nobar"))
    }

    // ---------- storage access ----------

    /** Section 3.6: open is called exactly once per file name, over all the queries. */
    @Test
    fun `every query together opens each file once`() {
        givenReviews(Review("123", "Foobar", 10), Review("456", "Foobar", 1))

        reader.gaveReview("123", "Foobar")
        reader.getScore("123", "Foobar")
        reader.getReviewedBooks("123")
        reader.getAllReviewsByReviewer("999")
        reader.getAverageScoreForReviewer("123")
        reader.getReviewers("Foobar")
        reader.getReviewsForBook("Nobar")
        reader.getAverageScoreForBook("Foobar")

        for (table in listOf(REVIEWER_TABLE, BOOK_TABLE)) {
            verify(exactly = 1) { factory.open("$table.keys") }
            verify(exactly = 1) { factory.open("$table.values") }
        }
    }
}
