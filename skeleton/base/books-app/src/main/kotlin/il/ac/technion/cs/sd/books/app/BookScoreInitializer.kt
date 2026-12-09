package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.LineStorageFactory
import com.google.inject.Inject

interface BookScoreInitializer {
    /** Saves the XML data persistently, so that it could be queried using BookScoreReader */
    fun setup(xmlData: String)
}

class BookScoreInitializerImpl @Inject constructor(private val factory: LineStorageFactory): BookScoreInitializer {
    override fun setup(xmlData: String) {
        TODO("IMPLEMENT")
    }
}