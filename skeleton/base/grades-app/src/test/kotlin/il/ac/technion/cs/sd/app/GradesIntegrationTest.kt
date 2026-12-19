package il.ac.technion.cs.sd.app

import com.google.inject.Guice
import dev.misfitlabs.kotlinguice4.getInstance
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageModule
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import io.mockk.every
import io.mockk.spyk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Initializer, reader and storage library working together over an in-memory storage. */
class GradesIntegrationTest {

    private val factory = spyk<LineStorageFactory>(SimulatedLineStorageFactory(SimulatedClock()))
    private val reader: GradesReader = newReader()

    private fun newReader() = GradesReaderImpl(StorageLibraryTable(factory))

    private fun setup(csv: String) = GradesInitializerImpl(reader).setup(csv)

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
    }

    @Test
    fun `the last grade counts when a student appears several times`() {
        setup("123,50\n456,70\n123,60\n123,90")

        assertEquals(90, reader.getGrade("123"))
        assertEquals(70, reader.getGrade("456"))
    }

    @Test
    fun `a CSV that ends with a newline is loaded like one that does not`() {
        setup("123,100\n456,70\n")

        assertEquals(100, reader.getGrade("123"))
        assertEquals(70, reader.getGrade("456"))
    }

    @Test
    fun `students with nearby IDs keep their own grades`() {
        val grades = (100..999).associate { "$it" to it % 101 }
        setup(grades.entries.joinToString("\n") { "${it.key},${it.value}" })

        grades.forEach { (id, grade) -> assertEquals(grade, reader.getGrade(id), "student $id") }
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

        assertEquals(opened.distinct(), opened)
        opened.forEach { name -> verify(exactly = 1) { factory.open(name) } }
    }

    @Test
    fun `grades saved by setup are found by a new reader over the same storage`() {
        setup("123,100")

        assertEquals(100, newReader().getGrade("123"))
    }

    @Test
    fun `Guice builds an initializer and a reader that share the same data`() {
        val injector = Guice.createInjector(GradesModule(), LineStorageModule())

        injector.getInstance<GradesInitializer>().setup("123,100")

        assertEquals(100, injector.getInstance<GradesReader>().getGrade("123"))
    }
}
