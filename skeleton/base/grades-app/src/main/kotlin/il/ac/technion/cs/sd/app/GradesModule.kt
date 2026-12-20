package il.ac.technion.cs.sd.app

import dev.misfitlabs.kotlinguice4.KotlinModule
import il.ac.technion.cs.sd.books.lib.StorageLibrary
import il.ac.technion.cs.sd.books.lib.StorageLibraryTable

/** The tests add LineStorageModule themselves, so it is not installed here. */
class GradesModule : KotlinModule() {
    override fun configure() {
        bind<StorageLibrary>().to<StorageLibraryTable>()
        bind<GradesReader>().to<GradesReaderImpl>()
        bind<GradesInitializer>().to<GradesInitializerImpl>()
    }
}
