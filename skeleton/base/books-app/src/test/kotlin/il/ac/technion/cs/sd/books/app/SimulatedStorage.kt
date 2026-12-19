package il.ac.technion.cs.sd.books.app

import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

/** Virtual time: storage operations advance it instead of sleeping. */
class SimulatedClock {
    var nowMs = 0L
        private set

    fun advance(ms: Long) {
        nowMs += ms
    }

    /** Runs [action] and returns its result with the virtual time it took. */
    fun <T> measure(action: () -> T): Pair<T, Long> {
        val start = nowMs
        val result = action()
        return result to nowMs - start
    }
}

/** In-memory storage that charges [clock] with the times given in section 3.4 of the assignment. */
class SimulatedLineStorageFactory(private val clock: SimulatedClock = SimulatedClock()) : LineStorageFactory {
    private val files = mutableMapOf<String, LineStorage>()

    override fun open(fileName: String): LineStorage {
        chargeOpen()
        return files.getOrPut(fileName) { SimulatedLineStorage(clock) }
    }

    /** Not defined in the assignment; charged like [open]. */
    override fun openIfExists(fileName: String): LineStorage? {
        chargeOpen()
        return files[fileName]
    }

    private fun chargeOpen() = clock.advance(100L * files.size)
}

private class SimulatedLineStorage(private val clock: SimulatedClock) : LineStorage {
    private val lines = ArrayList<String>(1)

    override fun appendLine(line: String) {
        lines.add(line)
    }

    override fun read(lineNumber: Int): String =
        lines[lineNumber].also { clock.advance(it.length.toLong()) }

    override fun numberOfLines(): Int {
        clock.advance(100)
        return lines.size
    }

    /** Not defined in the assignment; charged as numberOfLines followed by a read of every line used. */
    override fun asSequence(): Sequence<String> = sequence {
        for (i in 0 until numberOfLines()) yield(read(i))
    }

    /** Not defined in the assignment; free, like [appendLine]. */
    override fun update(lineNumber: Int, line: String) {
        lines[lineNumber] = line
    }
}
