# Exercise 2

## Authors

- Artur, 342743036
- Liad, 326227352

## Design and data structures

**Storage layer.** `LineStorage` and `LineStorageFactory` match the given interfaces exactly. `InMemoryLineStorage(Factory)` is our implementation for development; `LineStorageModule` binds only the factory, so the staff module can replace it.

**Library (`library` module).**
- `StorageLibraryTable` wraps the factory and remembers open files, so each file name is opened at most once per library instance (`open` is expensive: 100 ms per file created).
- `Table` is a read-only sorted map from a key to a list of lines, kept in two files:
  - `<name>.keys`: one line `start count key` per key, sorted by key. The key is last so it may contain spaces.
  - `<name>.values`: the lines of every key, one key after another.
  A lookup is a binary search over `.keys`, then `count` reads from `.values` starting at `start`.
- `writeTable(name, entries)` sorts the keys and writes both files once. `readTable(name)` opens them.

The applications only know `StorageLibrary`, `writeTable`, `readTable` and `Table`.

**Grades.** Setup parses the CSV into a map (a later row replaces an earlier one) and writes the table `grades` with one line, the grade, per ID. `getGrade` is one lookup.

**BookScore.** Setup parses the XML with the JDK DOM parser (no extra dependency) into two maps, reviewer → (book → score) and book → (reviewer → score); a later review of the same pair replaces the earlier one. It writes two tables, `reviewers` and `books`, each in its own `StorageLibrary` (bound by `@Named`). Each line is `score otherId`: the score goes first because IDs may contain spaces. Every query is one lookup in the right table, then sorting, a map or an average in memory.

Both applications use only 2 (Grades) or 4 (BookScore) files, so `open` stays cheap, and their file names do not overlap.

## Complexity

Let n be the number of keys in a table (students, reviewers or books), k the number of lines of the key looked up (1 for Grades, at most 100 for BookScore), and L the length of a line.

- **Setup:** O(N log N) time for N records (building the maps, then sorting the keys), and O(N) memory, since all records are kept in memory before writing. Setup time is not limited.
- **Query:** one `numberOfLines` per table (100 ms, once per reader), O(log n) reads of key lines, and k reads of value lines, each costing L ms.
  - Grades, n = 10⁶: about 20 reads of up to ~20 characters, plus opening 2 files: well under 1 s.
  - BookScore, n ≤ 10⁶: about 20 key reads plus at most 100 value reads of up to ~13 characters: under 2 s per query, under 10 s for five queries, against a 30 s limit.

Reading a table assumes it was written exactly once (each setup runs in its own injector).

## Testing

- **library:** `TableTest` (lookup of every key in a large table, missing keys, an empty or never-written table, keys with spaces and leading zeros, and a MockK spy checking that a lookup in 1,024 keys reads at most 11 key lines and exactly 1 value line); `StorageLibraryTableTest` (MockK: each file is opened once); tests for the in-memory storage and `LineStorageModule`.
- **grades-app / books-app:**
  - Unit tests for the initializer (the table contents: last value wins, blank lines and CRLF, leading zeros, escaped and non-English XML IDs, reviewers without reviews) and the reader (every query, missing reviewers/books/IDs, sorting, non-rounded averages).
  - MockK: the factory is wrapped in `spyk`, and the tests verify that every file is opened exactly once across all the queries (section 3.6).
  - Integration tests compare every query to a direct calculation on random input. Module tests check the Guice wiring, including with a storage module that binds only the factory.
  - Timing tests use a simulated clock with the costs of section 3.4: Grades with 10⁶ students, BookScore with 100 reviews per reviewer and per book.

Line coverage (`studentCoverage`): 100% in library, grades-app and books-app.

## Difficulties

- The storage API has no update or delete, so "last value wins" is resolved in memory during setup, and the files are written once, already sorted.
- `open` costs grow with the number of files, so one file per student or reviewer was far too slow. We moved to a few large sorted files with binary search.
- IDs may contain spaces, so we put the key last on each key line and the score first on each value line.
