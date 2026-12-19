package il.ac.technion.cs.sd.books.external
import com.google.inject.Inject

interface LineStorageFactory {
    fun open(fileName: String): LineStorage
}

class InMemoryLineStorageFactory @Inject constructor(): LineStorageFactory {
    val storages = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage =
        storages.getOrPut(fileName) { InMemoryLineStorage() }

}