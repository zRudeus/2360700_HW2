package il.ac.technion.cs.sd.app

import com.google.inject.Scopes
import com.google.inject.Singleton
import dev.misfitlabs.kotlinguice4.KotlinModule
import il.ac.technion.cs.sd.books.external.LineStorageModule

class GradesModule : KotlinModule() {
    override fun configure() {
        install(LineStorageModule())


        bind<GradesReader>()
            .to<GradesReaderImpl>()
            .`in`<Singleton>()
        bind<GradesInitializer>()
            .to<GradesInitializerImpl>()
    }
}

