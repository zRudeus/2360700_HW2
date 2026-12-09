package il.ac.technion.cs.sd.books.external

interface LineStorage {
    fun appendLine(line: String)
    fun read(lineNumber: Int): String
    fun numberOfLines(): Int
}
