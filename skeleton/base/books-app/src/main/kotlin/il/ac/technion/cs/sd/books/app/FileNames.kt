package il.ac.technion.cs.sd.books.app

// Reviewers and books share one storage, so the prefixes keep equal IDs in different files.

internal fun reviewerFile(reviewerId: String) = "reviewer:$reviewerId"

internal fun bookFile(bookId: String) = "book:$bookId"
