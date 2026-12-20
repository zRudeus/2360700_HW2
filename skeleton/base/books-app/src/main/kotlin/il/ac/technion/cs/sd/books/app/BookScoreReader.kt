package il.ac.technion.cs.sd.books.app
import com.google.inject.Inject
import com.google.inject.name.Named
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.readTable

/**
 * This class will only be instantiated by kotlin-guice after
 * BookScoreInitializer.setup() has been called
 */
interface BookScoreReader {

    /**
     * Returns true iff a reviewer with ID reviewerId has reviewed the book
     * with ID bookId. If either the reviewer or the book does not exist,
     * returns false
     */
    fun gaveReview(reviewerId: String, bookId: String): Boolean

    /**
     * Returns the reviewer's review score for the book, if the reviewer
     * reviewed the book. If either the reviewer or the book does not exist,
     * or the reviewer did not review the book, returns null.
     */
    fun getScore(reviewerId: String, bookId: String): Int?

    /**
     * Returns a sorted (!) list of all the books the reviewer reviewed.
     * If the reviewer does not exist returns an empty list.
     */
    fun getReviewedBooks(reviewerId: String): List<String>

    /**
     * Returns the scores of all the books the reviewer reviewed, as a map from
     * the book ID to its score. If the reviewer does not exist returns an
     * empty map.
     */
    fun getAllReviewsByReviewer(reviewerId: String): Map<String, Int>

    /**
     * Returns the average score the reviewer gave, across all books reviewed
     * by him. If the reviewer does not exist or has no reviews, returns null.
     */
    fun getAverageScoreForReviewer(reviewerId: String): Double?

    /**
     * Returns a sorted (!) list of all the reviewers that reviewed the book.
     * If the book does not exist, returns an empty list.
     */
    fun getReviewers(bookId: String): List<String>

    /**
     * Returns the scores of all the reviewers who reviewed the book, as a map
     * from reviewer ID to their review score. If the book does not exist,
     * returns an empty map.
     */
    fun getReviewsForBook(bookId: String): Map<String, Int>

    /**
     * Returns the average review score of the book. If the book does not
     * exist, returns null.
     */
    fun getAverageScoreForBook(bookId: String): Double?

}



class BookScoreReaderImpl @Inject constructor(
    @Named("reviewsToBooks")
    private val reviewsToBooks: StorageLibrary,

    @Named("booksToReviews")
    private val booksToReviews: StorageLibrary
) : BookScoreReader {

    private val reviewers by lazy { reviewsToBooks.readTable(REVIEWER_TABLE) }
    private val books by lazy { booksToReviews.readTable(BOOK_TABLE) }

    /** Turns lines of "score otherId" into a map from the other ID to the score. */
    private fun scores(lines: List<String>): Map<String, Int> =
        lines.associate { it.substringAfter(" ") to it.substringBefore(" ").toInt() }

    private fun byReviewer(reviewerId: String) = scores(reviewers[reviewerId])

    private fun byBook(bookId: String) = scores(books[bookId])

    override fun gaveReview(reviewerId: String, bookId: String): Boolean =
        bookId in byReviewer(reviewerId)

    override fun getScore(reviewerId: String, bookId: String): Int? =
        byReviewer(reviewerId)[bookId]

    override fun getReviewedBooks(reviewerId: String): List<String> =
        byReviewer(reviewerId).keys.sorted()

    override fun getAllReviewsByReviewer(reviewerId: String): Map<String, Int> =
        byReviewer(reviewerId)

    override fun getAverageScoreForReviewer(reviewerId: String): Double? =
        byReviewer(reviewerId).values.takeIf { it.isNotEmpty() }?.average()

    override fun getReviewers(bookId: String): List<String> =
        byBook(bookId).keys.sorted()

    override fun getReviewsForBook(bookId: String): Map<String, Int> =
        byBook(bookId)

    override fun getAverageScoreForBook(bookId: String): Double? =
        byBook(bookId).values.takeIf { it.isNotEmpty() }?.average()
}
