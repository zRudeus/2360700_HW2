package il.ac.technion.cs.sd.app

import com.google.inject.Scopes
import dev.misfitlabs.kotlinguice4.KotlinModule
import il.ac.technion.cs.sd.books.external.LineStorageModule

class GradesModule : KotlinModule() {
    override fun configure() {
        install(LineStorageModule())

        bind<GradesReader>()
            .to<GradesReaderImpl>()
            .`in`(Scopes.SINGLETON)

        bind<GradesInitializer>()
            .to<GradesInitializerImpl>()
    }
}

