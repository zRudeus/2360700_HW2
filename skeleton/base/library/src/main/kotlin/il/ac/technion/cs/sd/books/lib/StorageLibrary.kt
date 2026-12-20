package il.ac.technion.cs.sd.books.lib

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

interface StorageLibrary {
    fun open(fileName: String): LineStorage
}

class StorageLibraryTable @Inject constructor(
    private val factory: LineStorageFactory
) : StorageLibrary {

    /** Files that are already open, so the factory opens each of them only once. */
    private val openFiles = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage =
        openFiles.getOrPut(fileName) { factory.open(fileName) }
}

/**
 * A read-only map from a key to a list of lines, kept in two files:
 * "<name>.keys" has one line "start count key" per key, sorted by key, and
 * "<name>.values" has the lines of every key one after the other.
 * A lookup is a binary search over the keys, then a read of the key's lines only.
 */
class Table(private val keys: LineStorage, private val values: LineStorage) {

    private val size by lazy { keys.numberOfLines() }

    /** The lines saved for [key], or an empty list if the key is not in the table. */
    operator fun get(key: String): List<String> {
        var low = 0
        var high = size - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            // The key goes last so that it may contain spaces.
            val (start, count, middleKey) = keys.read(middle).split(" ", limit = 3)
            val comparison = middleKey.compareTo(key)
            when {
                comparison < 0 -> low = middle + 1
                comparison > 0 -> high = middle - 1
                else -> return (start.toInt() until start.toInt() + count.toInt()).map(values::read)
            }
        }
        return emptyList()
    }
}

/** Saves [entries] as the table [name]. Write each table once: writing it again appends to the old one. */
fun StorageLibrary.writeTable(name: String, entries: Map<String, List<String>>) {
    val keys = open("$name.keys")
    val values = open("$name.values")
    var start = 0
    for (key in entries.keys.sorted()) {
        val lines = entries.getValue(key)
        keys.appendLine("$start ${lines.size} $key")
        lines.forEach(values::appendLine)
        start += lines.size
    }
}

fun StorageLibrary.readTable(name: String) = Table(open("$name.keys"), open("$name.values"))
