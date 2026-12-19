package il.ac.technion.cs.sd.books.app

import com.google.inject.AbstractModule
import com.google.inject.Guice
import com.google.inject.Injector
import com.google.inject.Key
import com.google.inject.name.Names
import dev.misfitlabs.kotlinguice4.getInstance
import il.ac.technion.cs.sd.books.external.LineStorageFactory
import il.ac.technion.cs.sd.books.external.LineStorageModule
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Checks the Guice wiring, with the same modules the staff tests use. */
class BookScoreModuleTest {

    private fun newInjector(): Injector = Guice.createInjector(BookScoreModule(), LineStorageModule())

    private fun Injector.library(name: String): StorageLibrary =
        getInstance(Key.get(StorageLibrary::class.java, Names.named(name)))

    @Test
    fun `Guice can build the initializer and the reader`() {
        val injector = newInjector()

        assertDoesNotThrow { injector.getInstance<BookScoreInitializer>() }
        assertDoesNotThrow { injector.getInstance<BookScoreReader>() }
    }

    @Test
    fun `the two directions use different libraries`() {
        val injector = newInjector()

        assertNotSame(injector.library("reviewsToBooks"), injector.library("booksToReviews"))
    }

    @Test
    fun `reviews by a reviewer are not mixed with reviews of a book with the same ID`() {
        val injector = newInjector()

        injector.getInstance<BookScoreInitializer>().setup(xmlOf(Review("42", "Foobar", 10), Review("123", "42", 3)))

        val reader = injector.getInstance<BookScoreReader>()
        assertEquals(mapOf("Foobar" to 10), reader.getAllReviewsByReviewer("42"))
        assertEquals(mapOf("123" to 3), reader.getReviewsForBook("42"))
    }

    @Test
    fun `the injected initializer and reader share the same data`() {
        val injector = newInjector()

        injector.getInstance<BookScoreInitializer>().setup(xmlOf(Review("123", "Foobar", 10)))

        val reader = injector.getInstance<BookScoreReader>()
        assertEquals(10, reader.getScore("123", "Foobar"))
        assertEquals(listOf("123"), reader.getReviewers("Foobar"))
    }

    /** Section 3.7 requires LineStorageModule to bind only LineStorageFactory, and the staff replaces it. */
    @Test
    fun `the application works with a storage module that binds only the factory`() {
        val storageModule = object : AbstractModule() {
            override fun configure() =
                bind(LineStorageFactory::class.java).toInstance(SimulatedLineStorageFactory())
        }
        val injector = Guice.createInjector(BookScoreModule(), storageModule)

        injector.getInstance<BookScoreInitializer>().setup(xmlOf(Review("123", "Foobar", 10)))

        assertEquals(10, injector.getInstance<BookScoreReader>().getScore("123", "Foobar"))
    }

    @Test
    fun `different injectors do not share data`() {
        newInjector().getInstance<BookScoreInitializer>().setup(xmlOf(Review("123", "Foobar", 10)))

        assertNull(newInjector().getInstance<BookScoreReader>().getScore("123", "Foobar"))
    }
}
