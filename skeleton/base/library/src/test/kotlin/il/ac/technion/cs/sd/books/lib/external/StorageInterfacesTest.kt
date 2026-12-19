package il.ac.technion.cs.sd.books.lib.external

import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The staff replaces the storage layer with its own implementation of the interfaces in section 3.3.
 * Anything added to these interfaces does not exist there, so code that uses it does not compile.
 */
class StorageInterfacesTest {

    private fun operationsOf(type: Class<*>) = type.methods.map { it.name }.toSet()

    @Test
    fun `LineStorage has only the operations defined in the assignment`() {
        assertEquals(setOf("appendLine", "read", "numberOfLines"), operationsOf(LineStorage::class.java))
    }

    @Test
    fun `LineStorageFactory has only the operation defined in the assignment`() {
        assertEquals(setOf("open"), operationsOf(LineStorageFactory::class.java))
    }
}
