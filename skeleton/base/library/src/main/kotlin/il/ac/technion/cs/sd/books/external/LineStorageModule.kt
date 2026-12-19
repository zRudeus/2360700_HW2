package il.ac.technion.cs.sd.books.external

import com.google.inject.Singleton
import dev.misfitlabs.kotlinguice4.KotlinModule
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable

class LineStorageModule : KotlinModule() {
    override fun configure() {
        bind<LineStorageFactory>()
            .to<InMemoryLineStorageFactory>()
            .`in`<Singleton>()

        bind<StorageLibrary>()
            .to<StorageLibraryTable>()
            .`in`<Singleton>()
    }
}
