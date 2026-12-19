package il.ac.technion.cs.sd.books.lib.external

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Checks the factory against section 3.3 of the assignment. */
class LineStorageFactoryTest {

    private val factory: LineStorageFactory = InMemoryLineStorageFactory()

    @Test
    fun `a file is empty when it is opened for the first time`() {
        assertEquals(0, factory.open("file").numberOfLines())
    }

    @Test
    fun `opening a file again returns the lines that were already written to it`() {
        factory.open("file").appendLine("line")

        val reopened = factory.open("file")

        assertEquals(listOf("line"), (0 until reopened.numberOfLines()).map(reopened::read))
    }

    @Test
    fun `files with different names do not share lines`() {
        factory.open("aa").appendLine("line")

        assertEquals(0, factory.open("bb").numberOfLines())
    }
}
