package il.ac.technion.cs.sd.app

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.readTable

/** Request the reader from Guice after calling [GradesInitializer.setup]. */
interface GradesReader {
    /** Returns the grade associated with id, or null if the ID is unknown. */
    fun getGrade(id: String): Int?
}

class GradesReaderImpl @Inject constructor(
    private val storage: StorageLibrary,
) : GradesReader {

    private val grades by lazy { storage.readTable(GRADES_TABLE) }

    override fun getGrade(id: String): Int? = grades[id].firstOrNull()?.toInt()
}
