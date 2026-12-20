package il.ac.technion.cs.sd.books.lib

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class StorageLibraryTableTest {

    private val factory = mockk<LineStorageFactory> {
        every { open(any()) } answers { mockk<LineStorage>() }
    }

    private val library = StorageLibraryTable(factory)

    @Test
    fun `opening the same file twice returns the same storage and calls the factory once`() {
        val first = library.open("aa")
        val second = library.open("aa")

        assertSame(first, second)
        verify(exactly = 1) { factory.open("aa") }
    }

    @Test
    fun `opening two different files opens each of them once`() {
        val first = library.open("aa")
        val second = library.open("bb")

        assertNotSame(first, second)
        verify(exactly = 1) { factory.open("aa") }
        verify(exactly = 1) { factory.open("bb") }
    }

    @Test
    fun `openIfExists returns a file that has lines, opening it once`() {
        val file = InMemoryLineStorage().apply { appendLine("x") }
        every { factory.open("aa") } returns file

        assertSame(file, library.openIfExists("aa"))
        assertSame(file, library.openIfExists("aa"))
        verify(exactly = 1) { factory.open("aa") }
    }

    @Test
    fun `openIfExists returns null for an empty file`() {
        every { factory.open("aa") } returns InMemoryLineStorage()

        assertNull(library.openIfExists("aa"))
    }
}
