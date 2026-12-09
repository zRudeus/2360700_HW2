package il.ac.technion.cs.sd.app

/** Request the reader from Guice after calling [GradesInitializer.setup]. */
interface GradesReader {
    /** Returns the grade associated with id, or null if the ID is unknown. */
    fun getGrade(id: String): Int?
}
