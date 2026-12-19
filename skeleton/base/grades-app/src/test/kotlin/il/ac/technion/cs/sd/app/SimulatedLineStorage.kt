package il.ac.technion.cs.sd.app

import il.ac.technion.cs.sd.books.external.LineStorage
import il.ac.technion.cs.sd.books.external.LineStorageFactory

/** Counts the time storage operations would take, without really sleeping. */
class SimulatedClock {
    var elapsedMs = 0L
        private set

    fun advance(ms: Long) {
        elapsedMs += ms
    }

    /** Runs [action] and returns its result with the simulated time it took. */
    fun <T> measure(action: () -> T): Pair<T, Long> {
        val start = elapsedMs
        val result = action()
        return result to elapsedMs - start
    }
}

/** In-memory files that charge [clock] according to section 3.4 of the assignment. */
class SimulatedLineStorageFactory(private val clock: SimulatedClock) : LineStorageFactory {
    private val files = mutableMapOf<String, LineStorage>()

    /** open: 100 ms for every file that already exists. */
    override fun open(fileName: String): LineStorage {
        clock.advance(100L * files.size)
        return files.getOrPut(fileName) { SimulatedLineStorage(clock) }
    }
}

class SimulatedLineStorage(private val clock: SimulatedClock) : LineStorage {
    private val lines = mutableListOf<String>()

    /** appendLine: immediate. */
    override fun appendLine(line: String) {
        lines.add(line)
    }

    /** read: 1 ms for every returned character. */
    override fun read(lineNumber: Int): String =
        lines[lineNumber].also { clock.advance(it.length.toLong()) }

    /** numberOfLines: 100 ms. */
    override fun numberOfLines(): Int {
        clock.advance(100)
        return lines.size
    }

    /** Not a primitive operation, so it costs what it takes to do it with numberOfLines and read. */
    override fun asSequence(): Sequence<String> = sequence {
        for (i in 0 until numberOfLines()) yield(read(i))
    }

    /** Not a primitive operation and has no defined cost, so it is treated like appendLine. */
    override fun update(lineNumber: Int, line: String) {
        lines[lineNumber] = line
    }
}
