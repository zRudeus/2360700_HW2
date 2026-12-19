package il.ac.technion.cs.sd.app

import dev.misfitlabs.kotlinguice4.KotlinModule

class GradesModule : KotlinModule() {
    override fun configure() {
        bind<GradesReader>().to<GradesReaderImpl>()
        bind<GradesInitializer>().to<GradesInitializerImpl>()
    }
}


