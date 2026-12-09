package il.ac.technion.cs.sd.books.app

import dev.misfitlabs.kotlinguice4.KotlinModule

class BookScoreModule : KotlinModule() {
    override fun configure() {

        bind<BookScoreReader>().to<BookScoreReaderImpl>()
        bind<BookScoreInitializer>().to<BookScoreInitializerImpl>()
    }
}
