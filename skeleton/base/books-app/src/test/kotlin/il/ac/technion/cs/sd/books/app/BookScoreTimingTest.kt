package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Checks query time on a simulated clock. Setup time is not limited, so it is not measured.
 * The input is smaller than the maximum, but has 100 reviews for every reviewer and every book.
 */
class BookScoreTimingTest {

    private val testLimitMs = 30_000L

    private val clock = SimulatedClock()
    private val factory = SimulatedLineStorageFactory(clock)
    private val initializer: BookScoreInitializer =
        BookScoreInitializerImpl(StorageLibraryTable(factory), StorageLibraryTable(factory))

    /** Has its own libraries, as with Guice, so the queries also pay for opening the files they use. */
    private val reader: BookScoreReader =
        BookScoreReaderImpl(StorageLibraryTable(factory), StorageLibraryTable(factory))

    @Test
    fun `five of the slowest queries stay within 30 seconds`() {
        val reviews = (0 until 500).flatMap { i ->
            (0 until 100).map { Review("reader%04d".format(i), "book%06d".format((i + it) % 500), 10) }
        }
        initializer.setup(xmlOf(*reviews.toTypedArray()))
        val reviewer = "reader0000"
        val book = "book000099"

        val (_, elapsedMs) = clock.measure {
            assertEquals(10, reader.getScore(reviewer, book))
            assertEquals(100, reader.getReviewedBooks(reviewer).size)
            assertEquals(10.0, reader.getAverageScoreForReviewer(reviewer))
            assertEquals(100, reader.getReviewers(book).size)
            assertEquals(100, reader.getReviewsForBook(book).size)
        }

        assertTrue(elapsedMs <= testLimitMs, "five queries took $elapsedMs ms, the limit is $testLimitMs ms")
    }
}
