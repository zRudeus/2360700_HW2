package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/** Unit tests: everything below [GradesReaderImpl] is mocked. */
@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class GradesReaderTest {

    private val bucket = mockk<LineStorage>()
    private val library = mockk<StorageLibrary>()
    private val reader: GradesReader = GradesReaderImpl(library)

    private fun givenBucketContains(vararg lines: String) {
        every { library.open(any()) } returns bucket
        every { library.openIfExists(any()) } returns bucket
        every { bucket.numberOfLines() } returns lines.size
        every { bucket.read(any()) } answers { lines[firstArg()] }
        every { bucket.asSequence() } answers { lines.asSequence() }
        every { bucket.appendLine(any()) } returns Unit
        every { bucket.update(any(), any()) } returns Unit
    }

    // ---------- getGrade ----------

    @Test
    fun `getGrade returns the grade of a saved student`() {
        givenBucketContains("123 100")

        assertEquals(100, reader.getGrade("123"))
    }

    @Test
    fun `getGrade returns null when the student's bucket was never created`() {
        every { library.openIfExists(any()) } returns null

        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `getGrade returns null when the bucket holds only other students`() {
        givenBucketContains("124 90", "125 80")

        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `getGrade returns null when the bucket is empty`() {
        givenBucketContains()

        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `getGrade finds students at the start, middle and end of a bucket`() {
        givenBucketContains("121 10", "122 20", "123 30")

        assertEquals(10, reader.getGrade("121"))
        assertEquals(20, reader.getGrade("122"))
        assertEquals(30, reader.getGrade("123"))
    }

    @Test
    fun `getGrade does not match an ID that is only a prefix or suffix of a saved ID`() {
        givenBucketContains("1234 90", "0123 80")

        assertNull(reader.getGrade("123"))
    }

    @Test
    fun `getGrade treats IDs that differ only by leading zeros as different students`() {
        givenBucketContains("44 10", "044 20")

        assertEquals(10, reader.getGrade("44"))
        assertEquals(20, reader.getGrade("044"))
    }

    @ParameterizedTest(name = "getGrade returns a grade of {0}")
    @ValueSource(ints = [0, 7, 56, 100, 999])
    fun `getGrade returns grades of one to three digits`(grade: Int) {
        givenBucketContains("123 $grade")

        assertEquals(grade, reader.getGrade("123"))
    }

    @Test
    fun `getGrade looks in exactly one bucket and looks it up once`() {
        givenBucketContains("123 100")

        reader.getGrade("123")

        verify(exactly = 1) { library.openIfExists(any()) }
    }

    @Test
    fun `getGrade never creates a bucket or changes stored data`() {
        givenBucketContains("123 100")

        reader.getGrade("123")
        reader.getGrade("999")

        verify(exactly = 0) {
            library.open(any())
            bucket.appendLine(any())
            bucket.update(any(), any())
        }
    }

    // ---------- setGrade ----------

    @Test
    fun `setGrade appends one line and updates nothing when the student is new`() {
        givenBucketContains("124 90")

        reader.setGrade("123", "100")

        verify(exactly = 1) { bucket.appendLine(any()) }
        verify(exactly = 0) { bucket.update(any(), any()) }
    }

    @Test
    fun `setGrade updates only the student's own line when the student already exists`() {
        givenBucketContains("122 10", "123 20", "124 30")

        reader.setGrade("123", "100")

        verify(exactly = 1) { bucket.update(any(), any()) }
        verify(exactly = 1) { bucket.update(1, any()) }
        verify(exactly = 0) { bucket.appendLine(any()) }
    }

    @Test
    fun `setGrade does not overwrite a student whose ID only starts with the new ID`() {
        givenBucketContains("1234 90")

        reader.setGrade("123", "100")

        verify(exactly = 1) { bucket.appendLine(any()) }
        verify(exactly = 0) { bucket.update(any(), any()) }
    }

    @Test
    fun `setGrade opens exactly one bucket and opens it once`() {
        givenBucketContains()

        reader.setGrade("123", "100")

        verify(exactly = 1) { library.open(any()) }
    }

    @Test
    fun `getGrade can read back the line that setGrade wrote`() {
        givenBucketContains()
        val written = slot<String>()
        every { bucket.appendLine(capture(written)) } returns Unit

        reader.setGrade("123", "100")
        every { bucket.asSequence() } answers { sequenceOf(written.captured) }

        assertEquals(100, reader.getGrade("123"))
    }

    @Test
    fun `getGrade looks in the same bucket that setGrade wrote to`() {
        givenBucketContains()
        val writtenTo = slot<String>()
        val readFrom = slot<String>()
        every { library.open(capture(writtenTo)) } returns bucket
        every { library.openIfExists(capture(readFrom)) } returns bucket

        reader.setGrade("123456789", "100")
        reader.getGrade("123456789")

        assertEquals(writtenTo.captured, readFrom.captured)
    }
}
