package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import il.ac.technion.cs.sd.books.lib.readTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Unit tests: checks the grades table that setup writes. */
class GradesInitializerTest {

    private val library = StorageLibraryTable(InMemoryLineStorageFactory())
    private val initializer: GradesInitializer = GradesInitializerImpl(library)

    /** The saved lines of each ID. */
    private fun saved(vararg ids: String): Map<String, List<String>> {
        val table = library.readTable(GRADES_TABLE)
        return ids.associateWith { table[it] }
    }

    @Test
    fun `setup saves the ID and grade of every row`() {
        initializer.setup("123,100\n456,0\n789,7")

        assertEquals(mapOf("123" to listOf("100"), "456" to listOf("0"), "789" to listOf("7")), saved("123", "456", "789"))
    }

    @Test
    fun `setup keeps only the last grade of a repeated student`() {
        initializer.setup("123,50\n456,70\n123,60\n123,90")

        assertEquals(mapOf("123" to listOf("90"), "456" to listOf("70")), saved("123", "456"))
    }

    @Test
    fun `setup keeps the last grade even when it is lower`() {
        initializer.setup("123,90\n123,50")

        assertEquals(mapOf("123" to listOf("50")), saved("123"))
    }

    @Test
    fun `setup keeps leading zeros in IDs`() {
        initializer.setup("044,20\n44,10")

        assertEquals(mapOf("044" to listOf("20"), "44" to listOf("10")), saved("044", "44"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["123,100\n456,70\n", "123,100\r\n456,70\r\n", "123,100\n\n456,70"])
    fun `setup ignores blank lines and accepts both line endings`(csv: String) {
        initializer.setup(csv)

        assertEquals(mapOf("123" to listOf("100"), "456" to listOf("70")), saved("123", "456"))
    }

    @Test
    fun `setup of an empty CSV saves no grades`() {
        initializer.setup("")

        assertEquals(mapOf("123" to emptyList<String>()), saved("123"))
    }
}
