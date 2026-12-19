package il.ac.technion.cs.sd.books.lib

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

interface StorageLibrary {
    fun open(fileName: String): LineStorage
    fun openIfExists(fileName: String): LineStorage?
}


class StorageLibraryTable @Inject constructor(
    private val factory: LineStorageFactory
) : StorageLibrary {

    /** Files that are already open, so the factory opens each of them only once. */
    private val openFiles = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage =
        openFiles.getOrPut(fileName) { factory.open(fileName) }

    override fun openIfExists(fileName: String): LineStorage? =
        openFiles[fileName]
            ?: factory.openIfExists(fileName)?.also { openFiles[fileName] = it }
}

/** Saves a "key value" line. The key may contain spaces, but the value may not. */
fun put(lineStorage: LineStorage,key : String,value: String) {
    val data = "$key $value"
    val numberOfLines = lineStorage.numberOfLines()
    for(i in (0 until numberOfLines)){
        val storageKey = lineStorage.read(i).substringBeforeLast(" ")
        if(storageKey == key){
            lineStorage.update(i,data)
            return
        }
    }
    lineStorage.appendLine(data)
}