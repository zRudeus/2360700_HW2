package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Checks query time on a simulated clock. Setup time is not limited, so it is not measured.
 * The limit applies to each query separately, because a staff test includes at most one retrieval.
 */
class GradesTimingTest {

    private val queryLimitMs = 10_000L

    private val clock = SimulatedClock()
    private val factory = SimulatedLineStorageFactory(clock)
    private val initializer: GradesInitializer = GradesInitializerImpl(StorageLibraryTable(factory))

    /** Every query gets a new reader, so it also pays for opening the files it uses. */
    private fun getGradeWithinLimit(id: String): Int? {
        val (grade, elapsedMs) = clock.measure { GradesReaderImpl(StorageLibraryTable(factory)).getGrade(id) }
        assertTrue(elapsedMs <= queryLimitMs, "getGrade($id) took $elapsedMs ms, the limit is $queryLimitMs ms")
        return grade
    }

    @Test
    fun `getGrade stays within 10 seconds with one million students`() {
        val firstId = 100_000_000
        val students = 1_000_000
        initializer.setup((0 until students).joinToString("\n") { "${firstId + it},${it % 101}" })

        for (i in listOf(0, 1, students / 2, students - 2, students - 1)) {
            assertEquals(i % 101, getGradeWithinLimit("${firstId + i}"), "grade of student ${firstId + i}")
        }
        assertNull(getGradeWithinLimit("99999999"))
        assertNull(getGradeWithinLimit("999999999"))
    }
}
