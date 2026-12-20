package il.ac.technion.cs.sd.books.lib

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.LineStorage
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Unit tests for [put], which saves "key value" lines in one file. */
class PutTest {

    private val file: LineStorage = InMemoryLineStorage()

    /** The value of every key. If a key has several lines, the last one counts. */
    private fun values(): Map<String, String> =
        (0 until file.numberOfLines()).map(file::read)
            .associate { it.substringBefore(" ") to it.substringAfter(" ") }

    @Test
    fun `put into an empty file appends one line with the key and the value`() {
        val emptyFile = mockk<LineStorage>()
        val line = slot<String>()
        every { emptyFile.numberOfLines() } returns 0
        every { emptyFile.appendLine(capture(line)) } just Runs

        put(emptyFile, "123", "100")

        assertEquals("123 100", line.captured)
        verify(exactly = 1) { emptyFile.appendLine(any()) }
    }

    @Test
    fun `put keeps the values of different keys`() {
        put(file, "b", "1")
        put(file, "a", "2")

        assertEquals(mapOf("b" to "1", "a" to "2"), values())
    }

    @Test
    fun `put of an existing key changes its value and keeps the other values`() {
        listOf("122" to "10", "123" to "20", "124" to "30").forEach { (key, value) -> put(file, key, value) }

        put(file, "123", "100")

        assertEquals(mapOf("122" to "10", "123" to "100", "124" to "30"), values())
    }

    @Test
    fun `put does not overwrite keys that only start or end with the new key`() {
        put(file, "1234", "90")
        put(file, "0123", "80")

        put(file, "123", "100")

        assertEquals(mapOf("1234" to "90", "0123" to "80", "123" to "100"), values())
    }

    @Test
    fun `put does not confuse a value with a key`() {
        put(file, "1", "2")

        put(file, "2", "3")

        assertEquals(mapOf("1" to "2", "2" to "3"), values())
    }

    @Test
    fun `toMap keeps the last value of a key and allows spaces in keys`() {
        put(file, "a b", "1")
        put(file, "c", "2")
        put(file, "a b", "3")

        assertEquals(mapOf("a b" to "3", "c" to "2"), file.toMap())
    }

    @Test
    fun `lines returns every line in order and nothing for an empty file`() {
        assertEquals(emptyList<String>(), file.lines().toList())

        listOf("b", "a", "b").forEach(file::appendLine)

        assertEquals(listOf("b", "a", "b"), file.lines().toList())
    }
}
