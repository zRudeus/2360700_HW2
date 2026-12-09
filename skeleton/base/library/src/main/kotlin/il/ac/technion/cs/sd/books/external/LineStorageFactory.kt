package il.ac.technion.cs.sd.books.external

interface LineStorageFactory {
    fun open(fileName: String): LineStorage
}
