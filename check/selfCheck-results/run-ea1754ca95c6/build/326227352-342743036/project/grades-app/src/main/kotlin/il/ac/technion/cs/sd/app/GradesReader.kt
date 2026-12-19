package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.LineStorageFactory
import com.google.inject.Inject

/** Request the reader from Guice after calling [GradesInitializer.setup]. */
interface GradesReader {
    /** Returns the grade associated with id, or null if the ID is unknown. */
    fun getGrade(id: String): Int?
}

class GradesReaderImpl @Inject constructor(
    private val factory: LineStorageFactory
): GradesReader{
    private val root = factory.open("root")
    override fun getGrade(id : String) : Int? {
        val lines = factory.open(id)
        return lines.read(0).toInt()
        TODO("Do a iherarchi")
    }
}
