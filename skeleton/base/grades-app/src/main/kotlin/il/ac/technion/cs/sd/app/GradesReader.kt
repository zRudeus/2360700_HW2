package il.ac.technion.cs.sd.app



import com.google.inject.Inject
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.external.LineStorage

/** Request the reader from Guice after calling [GradesInitializer.setup]. */
interface GradesReader {
    /** Returns the grade associated with id, or null if the ID is unknown. */
    fun getGrade(id: String): Int?
    fun setGrade(id: String, grade: String)
}

class GradesReaderImpl @Inject constructor(
    private val gradesTable : StorageLibrary,
    private val bucketSize : Int = 1000,
): GradesReader{

    private fun hash(id : String) : String =
        (id.hashCode() / bucketSize).toString()

    override fun setGrade(id: String, grade: String) {
        val storage = gradesTable.open(hash(id))
        val numOfLines = storage.numberOfLines()
        val data = "$id $grade"
        for(i in 0 until numOfLines){
            val storageId = storage.read(i).substringBefore(" ")
            if(id == storageId) {
                storage.update(i,data)
                return
            }
        }
        storage.appendLine(data)
    }


    override fun getGrade(id: String): Int? {
        return gradesTable.openIfExists(hash(id))
            ?.asSequence()
            ?.find { it.substringBefore(" ") == id }
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.getOrNull(1)
            ?.toIntOrNull()
    }
}
