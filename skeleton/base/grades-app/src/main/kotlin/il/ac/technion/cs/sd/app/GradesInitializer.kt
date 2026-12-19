package il.ac.technion.cs.sd.app

import com.google.inject.Inject
/** The tests request one initializer from Guice per test. */
interface GradesInitializer {
    /** Saves the CSV data so it can be queried by GradesReader. */
    fun setup(csvData: String)
}

class GradesInitializerImpl @Inject constructor(
    private val gradesReader : GradesReader) :
    GradesInitializer {
        override fun setup(csvData: String) {
            val rows = csvData.split("\n")
            for(row in rows) {
                val (id,grade) = row.split(",")
                gradesReader.setGrade(id,grade)
            }
        }


}
