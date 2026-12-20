package il.ac.technion.cs.sd.books.lib

import com.google.inject.Inject
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

interface StorageLibrary {
    fun open(fileName: String): LineStorage

    /** The file, or null if nothing was ever written to it. */
    fun openIfExists(fileName: String): LineStorage?
}

class StorageLibraryTable @Inject constructor(
    private val factory: LineStorageFactory
) : StorageLibrary {

    /** Files that are already open, so the factory opens each of them only once. */
    private val openFiles = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage =
        openFiles.getOrPut(fileName) { factory.open(fileName) }

    // The storage cannot tell a missing file from an empty one, so both count as missing.
    override fun openIfExists(fileName: String): LineStorage? =
        open(fileName).takeIf { it.numberOfLines() > 0 }
}

/** All lines of the file, in order. */
fun LineStorage.lines(): Sequence<String> =
    (0 until numberOfLines()).asSequence().map(::read)

/** Saves a "key value" line. The key may contain spaces, but the value may not. */
fun put(lineStorage: LineStorage, key: String, value: String) =
    lineStorage.appendLine("$key $value")

/** The value of every key saved with [put]. If a key was saved several times, the last value counts. */
fun LineStorage.toMap(): Map<String, String> =
    lines().associate { it.substringBeforeLast(" ") to it.substringAfterLast(" ") }
