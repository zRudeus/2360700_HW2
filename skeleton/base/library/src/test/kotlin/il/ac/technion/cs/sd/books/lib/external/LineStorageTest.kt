package il.ac.technion.cs.sd.books.lib.external

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.LineStorage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance


@TestInstance(TestInstance.Lifecycle.PER_METHOD)
abstract class LineStorageTest {


    abstract fun createStorage(): LineStorage
    protected lateinit var storage: LineStorage

    @BeforeEach
    fun setUp() {
        storage = createStorage()
    }



    @Test
    fun `read should return the correct line`() {
        storage.appendLine("Hello")
        assertEquals("Hello", storage.read(0))
    }

    @Test
    fun `empty storage should throw IndexOutOfBoundsException`() {
        assertThrows(IndexOutOfBoundsException::class.java) {
            storage.read(0)
        }
    }

    @Test
    fun `check the storage can save more then one item`(){
        storage.appendLine("1")
        storage.appendLine("2")
        assertEquals("1",storage.read(0))
        assertEquals("2",storage.read(1))
    }

    @Test
    fun `numberOfLines counts the appended lines`() {
        assertEquals(0, storage.numberOfLines())

        storage.appendLine("1")
        storage.appendLine("2")

        assertEquals(2, storage.numberOfLines())
    }
}


class MemoryLineStorageTest : LineStorageTest() {
    override fun createStorage(): LineStorage = InMemoryLineStorage()
}