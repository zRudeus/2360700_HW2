package il.ac.technion.cs.sd.books.external

import com.google.inject.Singleton
import dev.misfitlabs.kotlinguice4.KotlinModule

class LineStorageModule : KotlinModule() {
    override fun configure() {
        bind<LineStorageFactory>().to<InMemoryLineStorageFactory>().`in`<Singleton>()
    }
}
