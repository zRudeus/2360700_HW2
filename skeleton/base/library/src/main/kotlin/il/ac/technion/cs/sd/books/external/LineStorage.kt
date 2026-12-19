package il.ac.technion.cs.sd.books.external

interface LineStorage {
    fun appendLine(line: String)
    fun read(lineNumber: Int): String
    fun numberOfLines(): Int
}

class InMemoryLineStorage  : LineStorage {
    private val storage = mutableListOf<String>()

    override fun appendLine(line: String) {
        storage.add(line)
    }

    override fun numberOfLines(): Int {
        return storage.size
    }

    override fun read(lineNumber: Int): String {
        return storage[lineNumber]
    }
}