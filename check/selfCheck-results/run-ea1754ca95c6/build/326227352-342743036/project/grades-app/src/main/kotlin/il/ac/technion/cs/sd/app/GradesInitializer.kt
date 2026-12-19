package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.LineStorageFactory
import com.google.inject.Inject

/** The tests request one initializer from Guice per test. */
interface GradesInitializer {
    /** Saves the CSV data so it can be queried by GradesReader. */
    fun setup(csvData: String)
}

class GradesInitializerImpl @Inject constructor(private val factory: LineStorageFactory) : GradesInitializer {
    override fun setup(csvData: String) {
        TODO("Parse CSV and BUILD the SearchTree")
    }
}
