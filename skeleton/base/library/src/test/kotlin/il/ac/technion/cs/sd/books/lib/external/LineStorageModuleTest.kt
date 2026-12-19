package il.ac.technion.cs.sd.books.lib.external

import com.google.inject.Guice
import dev.misfitlabs.kotlinguice4.getInstance
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageModule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/** Checks the binding section 3.7 requires: LineStorageFactory. */
class LineStorageModuleTest {

    private fun newFactory() = Guice.createInjector(LineStorageModule()).getInstance<LineStorageFactory>()

    @Test
    fun `the storage factory is shared`() {
        val injector = Guice.createInjector(LineStorageModule())

        assertSame(injector.getInstance<LineStorageFactory>(), injector.getInstance<LineStorageFactory>())
    }

    @Test
    fun `the injected factory opens files that keep their lines`() {
        val file = newFactory().open("file")

        file.appendLine("line")

        assertEquals("line", file.read(0))
    }

    @Test
    fun `different injectors do not share files`() {
        newFactory().open("file").appendLine("line")

        assertEquals(0, newFactory().open("file").numberOfLines())
    }
}
