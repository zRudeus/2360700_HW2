package il.ac.technion.cs.sd.app

import com.google.inject.AbstractModule
import com.google.inject.Guice
import com.google.inject.Injector
import com.google.inject.util.Modules
import dev.misfitlabs.kotlinguice4.getInstance
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageModule
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Checks the Guice wiring, with the same modules the staff tests use. */
class GradesModuleTest {

    private fun newInjector(): Injector = Guice.createInjector(GradesModule(), LineStorageModule())

    /** The same modules, with the staff's storage replaced by one that follows sections 3.3 and 3.4. */
    private fun newInjectorOver(factory: LineStorageFactory): Injector =
        Guice.createInjector(
            Modules.override(GradesModule(), LineStorageModule()).with(object : AbstractModule() {
                override fun configure() = bind(LineStorageFactory::class.java).toInstance(factory)
            })
        )

    @Test
    fun `Guice can build the initializer and the reader`() {
        val injector = newInjector()

        assertDoesNotThrow { injector.getInstance<GradesInitializer>() }
        assertDoesNotThrow { injector.getInstance<GradesReader>() }
    }

    @Test
    fun `the injected initializer and reader share the same data`() {
        val injector = newInjector()

        injector.getInstance<GradesInitializer>().setup("123,100")

        assertEquals(100, injector.getInstance<GradesReader>().getGrade("123"))
    }



    @Test
    fun `different injectors do not share data`() {
        newInjector().getInstance<GradesInitializer>().setup("123,100")

        assertNull(newInjector().getInstance<GradesReader>().getGrade("123"))
    }
}
