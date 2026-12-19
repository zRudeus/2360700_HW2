package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.InMemoryLineStorage
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.put
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Unit tests: the library is mocked, and its file is filled with [put], as the initializer does. */
class GradesReaderTest {

    private val library = mockk<StorageLibrary>()
    private val reader: GradesReader = GradesReaderImpl(library)

    private fun givenSavedGrades(vararg grades: Pair<String, Int>) {
        val file = InMemoryLineStorage()
        grades.forEach { (id, grade) -> put(file, id, "$grade") }
        every { library.openIfExists(any()) } returns file
        every { library.open(any()) } returns file
    }

    @ParameterizedTest(name = "getGrade returns a grade of {0}")
    @ValueSource(ints = [0, 7, 56, 100, 999])
    fun `getGrade returns grades of one to three digits`(grade: Int) {
        givenSavedGrades("123" to grade)

        assertEquals(grade, reader.getGrade("123"))
    }

    @Test
    fun `getGrade returns null when the student has no file`() {
        every { library.openIfExists(any()) } returns null
        every { library.open(any()) } returns InMemoryLineStorage()

        assertNull(reader.getGrade("123"))
    }
}
