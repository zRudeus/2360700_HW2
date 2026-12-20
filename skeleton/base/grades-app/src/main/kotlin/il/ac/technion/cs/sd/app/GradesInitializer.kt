package il.ac.technion.cs.sd.app

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.writeTable

internal const val GRADES_TABLE = "grades"

/** The tests request one initializer from Guice per test. */
interface GradesInitializer {
    /** Saves the CSV data so it can be queried by GradesReader. */
    fun setup(csvData: String)
}

class GradesInitializerImpl @Inject constructor(
    private val storage: StorageLibrary
) : GradesInitializer {

    override fun setup(csvData: String) {
        val grades = mutableMapOf<String, String>()
        for (row in csvData.lines().filter { it.isNotBlank() }) {
            val (id, grade) = row.split(",")
            grades[id] = grade // a later row replaces an earlier one
        }
        storage.writeTable(GRADES_TABLE, grades.mapValues { listOf(it.value) })
    }
}
