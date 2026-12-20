package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import io.mockk.every
import io.mockk.spyk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Initializer, reader and storage library working together over storage that follows section 3.3. */
class GradesIntegrationTest {

    private val factory = spyk<LineStorageFactory>(InMemoryLineStorageFactory())
    private val library = StorageLibraryTable(factory)
    private val reader: GradesReader = GradesReaderImpl(library)

    private fun setup(csv: String) = GradesInitializerImpl(library).setup(csv)

    @Test
    fun `every student in the CSV can be queried after setup`() {
        setup("123,100\n456,70\n789,0")

        assertEquals(100, reader.getGrade("123"))
        assertEquals(70, reader.getGrade("456"))
        assertEquals(0, reader.getGrade("789"))
    }

    @Test
    fun `a student who is not in the CSV has no grade`() {
        setup("123,100")

        assertNull(reader.getGrade("1234"))
        assertNull(reader.getGrade("12"))
    }

    @Test
    fun `nobody has a grade after setup of an empty CSV`() {
        setup("")

        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `the last grade counts when a student appears several times`() {
        setup("123,50\n456,70\n123,60\n123,90")

        assertEquals(90, reader.getGrade("123"))
        assertEquals(70, reader.getGrade("456"))
    }

    @Test
    fun `IDs that differ only by leading zeros belong to different students`() {
        setup("44,10\n044,20")

        assertEquals(10, reader.getGrade("44"))
        assertEquals(20, reader.getGrade("044"))
    }

    @Test
    fun `students with nearby IDs keep their own grades`() {
        val grades = (100..999).associate { "$it" to it % 101 }
        setup(grades.entries.joinToString("\n") { "${it.key},${it.value}" })

        assertEquals(grades, grades.keys.associateWith(reader::getGrade))
    }

    /** Section 3.1: between setup and the queries, data is stored only through the storage interfaces. */
    @Test
    fun `a reader that shares only the storage with the initializer finds the grades`() {
        setup("123,100")

        val newReader = GradesReaderImpl(StorageLibraryTable(factory))

        assertEquals(100, newReader.getGrade("123"))
    }

    @Test
    fun `no file is opened more than once during setup and repeated queries`() {
        val opened = mutableListOf<String>()
        every { factory.open(capture(opened)) } answers { callOriginal() }

        setup("123,50\n124,70\n123,90\n987654321,80")
        repeat(3) {
            reader.getGrade("123")
            reader.getGrade("987654321")
            reader.getGrade("555")
        }

        assertTrue(opened.isNotEmpty(), "setup opened no files")
        assertEquals(opened.distinct(), opened)
    }
}
