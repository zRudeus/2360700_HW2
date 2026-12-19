package il.ac.technion.cs.sd.app

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.lib.*


/** The tests request one initializer from Guice per test. */
interface GradesInitializer {
    /** Saves the CSV data so it can be queried by GradesReader. */
    fun setup(csvData: String)
}

class GradesInitializerImpl @Inject constructor(
    private val storage: StorageLibrary
) : GradesInitializer {

    override fun setup(csvData: String) {
        val rows = csvData.lines().filter { it.isNotBlank() }
        for (row in rows) {
            val (id, grade) = row.split(",")
            val storageLine = storage.open(id)
            if(storageLine.numberOfLines() == 0){
                storageLine.appendLine(grade)
            }else{
                storageLine.update(0, grade)
            }
        }
    }
}
