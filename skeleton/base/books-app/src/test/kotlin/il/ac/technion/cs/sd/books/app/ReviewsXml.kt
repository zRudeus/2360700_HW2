package il.ac.technion.cs.sd.books.app

data class Review(val reviewerId: String, val bookId: String, val score: Int)

/** Builds an input file with one Reviewer element per review, in the given order. */
fun xmlOf(vararg reviews: Review): String =
    reviews.joinToString("\n", "<Root>\n", "\n</Root>") { (reviewer, book, score) ->
        """<Reviewer Id="$reviewer"><Review><Id>$book</Id><Score>$score</Score></Review></Reviewer>"""
    }
