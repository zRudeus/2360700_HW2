package il.ac.technion.cs.sd.books.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Checks that the simulated storage charges the times given in section 3.4 of the assignment. */
class SimulatedStorageTest {

    private val clock = SimulatedClock()
    private val factory = SimulatedLineStorageFactory(clock)

    private fun timeOf(action: () -> Unit) = clock.measure(action).second

    @Test
    fun `open takes 100 ms for every file that was already created`() {
        assertEquals(0, timeOf { factory.open("first") })
        repeat(9) { factory.open("file$it") }

        assertEquals(1000, timeOf { factory.open("eleventh") })
    }

    @Test
    fun `read takes 1 ms per character and append is immediate`() {
        val file = factory.open("file")

        assertEquals(0, timeOf { file.appendLine("123foobar") })
        assertEquals(9, timeOf { file.read(0) })
    }

    @Test
    fun `numberOfLines takes 100 ms`() {
        val file = factory.open("file")

        assertEquals(100, timeOf { file.numberOfLines() })
    }
}
