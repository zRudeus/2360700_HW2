package il.ac.technion.cs.sd.books.lib

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorage
import io.mockk.spyk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Unit tests for [writeTable], [readTable] and [Table]. */
class TableTest {

    private val library = StorageLibraryTable(InMemoryLineStorageFactory())

    private fun tableOf(entries: Map<String, List<String>>): Table {
        library.writeTable("t", entries)
        return library.readTable("t")
    }

    @Test
    fun `get returns the lines saved for each key in order`() {
        val table = tableOf(mapOf("b" to listOf("1", "2"), "a" to listOf("3"), "c" to listOf("4", "5", "6")))

        assertEquals(listOf("3"), table["a"])
        assertEquals(listOf("1", "2"), table["b"])
        assertEquals(listOf("4", "5", "6"), table["c"])
    }

    @Test
    fun `get returns an empty list for a key that is not in the table`() {
        val table = tableOf(mapOf("b" to listOf("1"), "d" to listOf("2")))

        assertEquals(emptyList<String>(), table["a"])
        assertEquals(emptyList<String>(), table["c"])
        assertEquals(emptyList<String>(), table["e"])
        assertEquals(emptyList<String>(), table["b "])
    }

    @Test
    fun `an empty table has no keys`() {
        assertEquals(emptyList<String>(), tableOf(emptyMap())["a"])
    }

    @Test
    fun `a table that was never written has no keys`() {
        assertEquals(emptyList<String>(), library.readTable("missing")["a"])
    }

    @Test
    fun `keys and lines may contain spaces`() {
        val table = tableOf(mapOf("Moby Dick" to listOf("9 Dana Levi"), "Moby" to listOf("1 x")))

        assertEquals(listOf("9 Dana Levi"), table["Moby Dick"])
        assertEquals(listOf("1 x"), table["Moby"])
    }

    @Test
    fun `keys that differ only by leading zeros are different keys`() {
        val table = tableOf(mapOf("44" to listOf("10"), "044" to listOf("20")))

        assertEquals(listOf("10"), table["44"])
        assertEquals(listOf("20"), table["044"])
    }

    @Test
    fun `every key of a large table is found`() {
        val entries = (0 until 1000).associate { "k$it" to listOf("v$it") }
        val table = tableOf(entries)

        entries.forEach { (key, lines) -> assertEquals(lines, table[key], key) }
    }

    @Test
    fun `a lookup reads a logarithmic number of keys and only the key's own lines`() {
        val keys: LineStorage = spyk(InMemoryLineStorage())
        val values: LineStorage = spyk(InMemoryLineStorage())
        val spied = object : StorageLibrary {
            override fun open(fileName: String) = if (fileName.endsWith(".keys")) keys else values
        }
        spied.writeTable("t", (0 until 1024).associate { "k%04d".format(it) to listOf("v$it") })

        assertEquals(listOf("v700"), Table(keys, values)["k0700"])

        verify(atMost = 11) { keys.read(any()) }
        verify(exactly = 1) { values.read(any()) }
        verify(exactly = 1) { keys.numberOfLines() }
    }
}
