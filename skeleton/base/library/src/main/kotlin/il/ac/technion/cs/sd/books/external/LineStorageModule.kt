package il.ac.technion.cs.sd.books.external

import com.google.inject.Provides
import com.google.inject.Singleton
import dev.misfitlabs.kotlinguice4.KotlinModule

class LineStorageModule : KotlinModule() {
    override fun configure() {
        // should return your own implementation of LineStorageFactory
        // when you will submit your code, we will use a different implementation of a module
        // that will return our implementation of LineStorageFactory
        TODO("Implement me!")
    }
}
