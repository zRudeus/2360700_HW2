# Exercise 2

## Authors

- Name and student ID
- Name and student ID

## Design and data structures

Describe the shared storage library, how the two applications use it, and the main design decisions and data structures.

## Complexity

Give the time and space complexity of setup and queries for both applications. Explain any assumptions that affect the bounds.

## Testing

Write your unit tests in `grades-app/src/test/kotlin`, `books-app/src/test/kotlin`, and `library/src/test/kotlin`. Each module's own tests determine its coverage. The supplied examples are in `grades-test` and `books-test`.

Summarize the cases you tested, which edge cases did you test, how you used MockK to check storage access. 

Run `gradlew.bat studentCoverage --continue` on Windows or `./gradlew studentCoverage --continue` on Linux or macOS. Each of the three modules writes its report under `build/reports/jacoco/test/` when it has tests.

## Difficulties

Describe any technical or design difficulties you encountered and how you addressed them.
