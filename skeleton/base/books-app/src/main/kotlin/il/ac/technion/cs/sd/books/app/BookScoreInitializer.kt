package il.ac.technion.cs.sd.books.app

import com.google.inject.Inject
import com.google.inject.name.Named
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.put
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

        val reviewers = document.getElementsByTagName("Reviewer")

        for (i in 0 until reviewers.length) {
            val reviewer = reviewers.item(i) as Element
            val reviewerId = reviewer.getAttribute("Id")

            val reviews = reviewer.getElementsByTagName("Review")

            for (j in 0 until reviews.length) {
                val review = reviews.item(j) as Element

                val bookId = review.getElementsByTagName("Id")
                    .item(0).textContent

                val score = review.getElementsByTagName("Score")
                    .item(0).textContent.toInt()

                // Save reviewer -> book
                put(reviewsToBooks.open(reviewerFile(reviewerId)), bookId,
                    score.toString())

                // Save book -> reviewer
                put(booksToReviews.open(bookFile(bookId)),
                    reviewerId,score.toString())
            }
        }
    }
}