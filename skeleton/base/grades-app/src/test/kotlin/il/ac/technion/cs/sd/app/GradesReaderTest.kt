package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable
import il.ac.technion.cs.sd.books.lib.writeTable
import io.mockk.spyk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Unit tests: the grades table is written directly, in the form the initializer uses. */
class GradesReaderTest {

    private val factory = spyk<LineStorageFactory>(InMemoryLineStorageFactory())
    private val library = StorageLibraryTable(factory)
    private val reader: GradesReader = GradesReaderImpl(library)

    private fun givenSavedGrades(vararg grades: Pair<String, Int>) =
        library.writeTable(GRADES_TABLE, grades.associate { (id, grade) -> id to listOf("$grade") })

    @ParameterizedTest(name = "getGrade returns a grade of {0}")
    @ValueSource(ints = [0, 7, 56, 100, 999])
    fun `getGrade returns grades of one to three digits`(grade: Int) {
        givenSavedGrades("123" to grade)

        assertEquals(grade, reader.getGrade("123"))
    }

    @Test
    fun `getGrade returns null for an unknown ID`() {
        givenSavedGrades("123" to 100, "125" to 90)

        assertNull(reader.getGrade("124"))
        assertNull(reader.getGrade("12"))
    }

    @Test
    fun `getGrade returns null when nothing was saved`() {
        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `repeated queries open every file once`() {
        givenSavedGrades("123" to 100)

        repeat(3) { reader.getGrade("123"); reader.getGrade("999") }

        verify(exactly = 1) { factory.open("$GRADES_TABLE.keys") }
        verify(exactly = 1) { factory.open("$GRADES_TABLE.values") }
    }
}
