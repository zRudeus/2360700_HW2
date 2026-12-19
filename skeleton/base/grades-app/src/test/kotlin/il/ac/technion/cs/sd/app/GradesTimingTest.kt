package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Checks query time on a simulated clock. Setup time is not limited, so it is not measured. */
class GradesTimingTest {

    private val queryLimitMs = 10_000L

    private val clock = SimulatedClock()
    private val factory = SimulatedLineStorageFactory(clock)
    private val reader: GradesReader = GradesReaderImpl(StorageLibraryTable(factory))

    private fun assertWithinLimit(elapsedMs: Long, query: String) =
        assertTrue(elapsedMs <= queryLimitMs, "$query took $elapsedMs ms, the limit is $queryLimitMs ms")

    // ---------- the simulated storage follows the assignment's timings ----------

    @Test
    fun `opening the first file is free and opening the 11th file takes one second`() {
        assertEquals(0L, clock.measure { factory.open("file 1") }.second)
        (2..10).forEach { factory.open("file $it") }

        assertEquals(1000L, clock.measure { factory.open("file 11") }.second)
    }

    @Test
    fun `reading a line takes one millisecond per character`() {
        val file = factory.open("file")
        file.appendLine("123foobar")

        assertEquals(9L, clock.measure { file.read(0) }.second)
    }

    @Test
    fun `appending is immediate and counting lines takes 100 milliseconds`() {
        val file = factory.open("file")

        assertEquals(0L, clock.measure { file.appendLine("line") }.second)
        assertEquals(100L, clock.measure { file.numberOfLines() }.second)
    }

    // ---------- queries stay within the limit ----------

    @Test
    fun `getGrade for one saved student takes only the time to count and read one line`() {
        reader.setGrade("123", "100")

        val (grade, elapsedMs) = clock.measure { reader.getGrade("123") }

        assertEquals(100, grade)
        assertEquals(100L + "123 100".length, elapsedMs)
    }

    @Test
    fun `getGrade stays within 10 seconds with one million students`() {
        val firstId = 100_000_000
        val students = 1_000_000
        val csv = (0 until students).joinToString("\n") { "${firstId + it},${it % 101}" }
        GradesInitializerImpl(reader).setup(csv)

        for (i in 0 until students step 997) {
            val id = "${firstId + i}"
            val (grade, elapsedMs) = clock.measure { reader.getGrade(id) }

            assertEquals(i % 101, grade, "grade of student $id")
            assertWithinLimit(elapsedMs, "getGrade($id)")
        }

        val (missing, elapsedMs) = clock.measure { reader.getGrade("999999999") }
        assertNull(missing)
        assertWithinLimit(elapsedMs, "getGrade of an unknown student")
    }
}
