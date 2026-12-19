package il.ac.technion.cs.sd.books.external

interface LineStorage {
    fun appendLine(line: String)
    fun read(lineNumber: Int): String
    fun numberOfLines(): Int
    fun asSequence(): Sequence<String>
    fun update(lineNumber: Int, line: String)
}

class InMemoryLineStorage()  : LineStorage {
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

    override fun update(lineNumber: Int, line: String){
        storage[lineNumber] = line
    }

    override fun asSequence(): Sequence<String> =
        storage.asSequence()
}

