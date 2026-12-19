package il.ac.technion.cs.sd.books.app

import com.google.inject.name.Names
import dev.misfitlabs.kotlinguice4.KotlinModule
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable

class BookScoreModule : KotlinModule() {
    override fun configure() {
        bind<StorageLibrary>()
            .annotatedWith(Names.named("reviewsToBooks"))
            .to<StorageLibraryTable>()

        bind<StorageLibrary>()
            .annotatedWith(Names.named("booksToReviews"))
            .to<StorageLibraryTable>()

        bind<BookScoreReader>()
            .to<BookScoreReaderImpl>()

        bind<BookScoreInitializer>()
            .to<BookScoreInitializerImpl>()
    }
}
