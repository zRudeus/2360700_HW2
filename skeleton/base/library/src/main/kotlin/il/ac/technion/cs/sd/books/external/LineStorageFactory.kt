package il.ac.technion.cs.sd.books.external
import com.google.inject.Inject

interface LineStorageFactory {
    fun open(fileName: String): LineStorage
    fun openIfExists(fileName : String): LineStorage?
}

class InMemoryLineStorageFactory @Inject constructor(): LineStorageFactory {
    private val storageMap = mutableMapOf<String, LineStorage>()
    override fun open(fileName: String): LineStorage =
        storageMap.getOrPut(fileName) { InMemoryLineStorage() }

    override fun openIfExists(fileName: String): LineStorage? =
        storageMap[fileName]
}



