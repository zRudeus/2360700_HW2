package il.ac.technion.cs.sd.books.lib

import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

interface StorageLibrary {
    fun open(fileName: String): LineStorage
    fun openIfExists(fileName: String): LineStorage?
}


class StorageLibraryTable(
    private val factory: LineStorageFactory
) : StorageLibrary {

    private val storageMap = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage =
        storageMap.getOrPut(fileName) {
            factory.open(fileName)
        }

    override fun openIfExists(fileName: String): LineStorage? =
        storageMap[fileName]
}