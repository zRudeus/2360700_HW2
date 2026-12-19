package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import io.mockk.every
import io.mockk.spyk
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Initializer, reader and two storage libraries working together. Both libraries use one storage
 * that follows section 3.3, so a file name always leads to the same file.
 */
class BookScoreIntegrationTest {

    private val factory = spyk<LineStorageFactory>(SimulatedLineStorageFactory())
    private val reviewsToBooks = StorageLibraryTable(factory)
    private val booksToReviews = StorageLibraryTable(factory)
    private val reader: BookScoreReader = BookScoreReaderImpl(reviewsToBooks, booksToReviews)

    private fun setup(xml: String) = BookScoreInitializerImpl(reviewsToBooks, booksToReviews).setup(xml)

    private fun setup(vararg reviews: Review) = setup(xmlOf(*reviews))

    /** Compares every query to the answer computed directly from [reviews]; later reviews count. */
    private fun assertReaderMatches(reviews: List<Review>) {
        val scores = reviews.associate { (it.reviewerId to it.bookId) to it.score }
        val reviewers = reviews.map { it.reviewerId }.distinct()
        val books = reviews.map { it.bookId }.distinct()

        for (reviewer in reviewers) {
            val expected = scores.filterKeys { it.first == reviewer }.mapKeys { it.key.second }
            assertEquals(expected.keys.sorted(), reader.getReviewedBooks(reviewer), "books of $reviewer")
            assertEquals(expected, reader.getAllReviewsByReviewer(reviewer), "scores by $reviewer")
            assertEquals(expected.values.average(), reader.getAverageScoreForReviewer(reviewer)!!, 1e-9)
        }
        for (book in books) {
            val expected = scores.filterKeys { it.second == book }.mapKeys { it.key.first }
            assertEquals(expected.keys.sorted(), reader.getReviewers(book), "reviewers of $book")
            assertEquals(expected, reader.getReviewsForBook(book), "scores of $book")
            assertEquals(expected.values.average(), reader.getAverageScoreForBook(book)!!, 1e-9)
        }
        for (reviewer in reviewers) for (book in books) {
            assertEquals(scores[reviewer to book], reader.getScore(reviewer, book), "$reviewer on $book")
            assertEquals(reviewer to book in scores, reader.gaveReview(reviewer, book), "$reviewer on $book")
        }
    }

    @Test
    fun `a realistic file can be queried by reviewer and by book`() {
        setup(javaClass.getResource("reviews.xml")!!.readText())

        assertReaderMatches(
            listOf(Review("dana", "Emma", 10), Review("avi", "Dune", 1), Review("dana", "Dune", 8), Review("dana", "1984", 7))
        )
    }

    @Test
    fun `a reviewer who appears without reviews has no books and no average`() {
        setup(javaClass.getResource("reviews.xml")!!.readText())

        assertEquals(emptyList<String>(), reader.getReviewedBooks("lurker"))
        assertEquals(emptyMap<String, Int>(), reader.getAllReviewsByReviewer("lurker"))
        assertNull(reader.getAverageScoreForReviewer("lurker"))
        assertFalse(reader.gaveReview("lurker", "Dune"))
    }

    @Test
    fun `a changed review affects both averages only once`() {
        setup(Review("123", "Foobar", 10), Review("123", "Moobar", 4), Review("456", "Foobar", 6), Review("123", "Foobar", 2))

        assertEquals(3.0, reader.getAverageScoreForReviewer("123"))
        assertEquals(4.0, reader.getAverageScoreForBook("Foobar"))
    }

    @Test
    fun `many reviews with repeated reviewers and books match a direct calculation`() {
        val random = Random(236700)
        val reviews = List(1500) {
            Review("r${random.nextInt(40)}", "b${random.nextInt(30)}", random.nextInt(1, 11))
        }

        setup(*reviews.toTypedArray())

        assertReaderMatches(reviews)
    }

    @Test
    fun `IDs of 1 and 10 characters with scores of 1 and 10 are supported`() {
        val reviews = listOf(Review("r", "0123456789", 1), Review("abcdefghij", "b", 10))

        setup(*reviews.toTypedArray())

        assertReaderMatches(reviews)
    }

    /** IDs may be any 1 to 10 characters, and reviewers and books are different things. */
    @Test
    fun `a reviewer and a book with the same ID are kept apart`() {
        setup(Review("42", "Foobar", 10), Review("123", "42", 3))

        assertEquals(listOf("Foobar"), reader.getReviewedBooks("42"))
        assertEquals(listOf("123"), reader.getReviewers("42"))
    }

    @Test
    fun `a book whose ID contains a space can be queried`() {
        setup(Review("123", "Moby Dick", 9))

        assertTrue(reader.gaveReview("123", "Moby Dick"))
        assertEquals(9, reader.getScore("123", "Moby Dick"))
        assertEquals(listOf("Moby Dick"), reader.getReviewedBooks("123"))
    }

    @Test
    fun `a reviewer whose ID contains a space can be queried`() {
        setup(Review("Dana Levi", "Foobar", 9))

        assertEquals(listOf("Dana Levi"), reader.getReviewers("Foobar"))
        assertEquals(mapOf("Dana Levi" to 9), reader.getReviewsForBook("Foobar"))
    }

    /** Section 6: all data needed for queries is stored only through the provided storage interfaces. */
    @Test
    fun `a reader that shares only the storage with the initializer finds the reviews`() {
        setup(Review("123", "Foobar", 10))

        val newReader = BookScoreReaderImpl(StorageLibraryTable(factory), StorageLibraryTable(factory))

        assertEquals(10, newReader.getScore("123", "Foobar"))
        assertEquals(listOf("123"), newReader.getReviewers("Foobar"))
    }

    /** Section 3.6: open is called exactly once per parameter. */
    @Test
    fun `no file is opened more than once during setup and all the queries`() {
        val opened = mutableListOf<String>()
        every { factory.open(capture(opened)) } answers { callOriginal() }
        val reviews = listOf(Review("123", "Foobar", 10), Review("456", "Foobar", 5), Review("123", "Moobar", 3))

        setup(*reviews.toTypedArray())
        repeat(2) { assertReaderMatches(reviews) }
        reader.getReviewedBooks("999")
        reader.getReviewers("Nobar")

        assertTrue(opened.isNotEmpty(), "setup opened no files")
        assertEquals(opened.distinct(), opened)
    }
}
