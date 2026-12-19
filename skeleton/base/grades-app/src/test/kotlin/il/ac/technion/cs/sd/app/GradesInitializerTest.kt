package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Unit tests: checks which grades setup saves, no matter how it divides them between files. */
class GradesInitializerTest {

    private val files = mutableMapOf<String, LineStorage>()
    private val library = mockk<StorageLibrary> {
        every { open(any()) } answers { files.getOrPut(firstArg()) { InMemoryLineStorage() } }
    }
    private val initializer: GradesInitializer = GradesInitializerImpl(library)

    /** The grade of every saved ID. If an ID has several lines, the last one counts. */
    private fun savedGrades(): Map<String, String> =
        files.values.flatMap { file -> (0 until file.numberOfLines()).map(file::read) }
            .associate { it.substringBefore(" ") to it.substringAfter(" ") }

    @Test
    fun `setup saves the ID and grade of every row`() {
        initializer.setup("123,100\n456,0\n789,7")

        assertEquals(mapOf("123" to "100", "456" to "0", "789" to "7"), savedGrades())
    }

    @Test
    fun `setup keeps only the last grade of a repeated student`() {
        initializer.setup("123,50\n456,70\n123,60\n123,90")

        assertEquals(mapOf("123" to "90", "456" to "70"), savedGrades())
    }

    @Test
    fun `setup keeps the last grade even when it is lower`() {
        initializer.setup("123,90\n123,50")

        assertEquals(mapOf("123" to "50"), savedGrades())
    }

    @Test
    fun `setup keeps leading zeros in IDs`() {
        initializer.setup("044,20\n44,10")

        assertEquals(mapOf("044" to "20", "44" to "10"), savedGrades())
    }

    @ParameterizedTest
    @ValueSource(strings = ["123,100\n456,70\n", "123,100\r\n456,70\r\n", "123,100\n\n456,70"])
    fun `setup ignores blank lines and accepts both line endings`(csv: String) {
        initializer.setup(csv)

        assertEquals(mapOf("123" to "100", "456" to "70"), savedGrades())
    }

    @Test
    fun `setup of an empty CSV opens no files`() {
        initializer.setup("")

        verify(exactly = 0) { library.open(any()) }
    }
}
