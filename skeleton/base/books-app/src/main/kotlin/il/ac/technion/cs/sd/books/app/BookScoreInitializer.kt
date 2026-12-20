package il.ac.technion.cs.sd.books.app

import com.google.inject.Inject
import com.google.inject.name.Named
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.writeTable
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element


interface BookScoreInitializer {
    /** Saves the XML data persistently, so that it could be queried using BookScoreReader */
    fun setup(xmlData: String)
}

class BookScoreInitializerImpl @Inject constructor(
    @Named("reviewsToBooks")
    private val reviewsToBooks: StorageLibrary,

    @Named("booksToReviews")
    private val booksToReviews: StorageLibrary,
): BookScoreInitializer {
    override fun setup(xmlData: String) {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val document = builder.parse(
            ByteArrayInputStream(xmlData.toByteArray())
        )

        val byReviewer = mutableMapOf<String, MutableMap<String, String>>()
        val byBook = mutableMapOf<String, MutableMap<String, String>>()

        val reviewers = document.getElementsByTagName("Reviewer")
        for (i in 0 until reviewers.length) {
            val reviewer = reviewers.item(i) as Element
            val reviewerId = reviewer.getAttribute("Id")

            val reviews = reviewer.getElementsByTagName("Review")
            for (j in 0 until reviews.length) {
                val review = reviews.item(j) as Element
                val bookId = review.getElementsByTagName("Id").item(0).textContent
                val score = review.getElementsByTagName("Score").item(0).textContent.trim()

                // A later review of the same book replaces the earlier one.
                byReviewer.getOrPut(reviewerId) { mutableMapOf() }[bookId] = score
                byBook.getOrPut(bookId) { mutableMapOf() }[reviewerId] = score
            }
        }

        reviewsToBooks.writeTable(REVIEWER_TABLE, byReviewer.mapValues { lines(it.value) })
        booksToReviews.writeTable(BOOK_TABLE, byBook.mapValues { lines(it.value) })
    }

    private fun lines(scores: Map<String, String>) = scores.map { (id, score) -> "$score $id" }
}
