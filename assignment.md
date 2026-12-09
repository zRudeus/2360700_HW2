# Software Design (236700), Winter 2026/27: Homework 2

**Due date:** 26.12.2026 23:55
**TA in charge:** Regev Avraham

## 1. General Notes

- You may submit up to 3 days late. Each late day takes 5 points off the maximum grade: up to 24 hours late, the maximum is 95; 24 to 48 hours late, it is 90; 48 to 72 hours late, it is 85.
- Questions about the assignment are answered only in the assignment forum on Piazza (link on the course website). Do not send email about the assignment; such emails will not be answered.
- Read all the documents and files for the assignment before you start.
- Submit electronically only, through the course website.
- Submit in pairs only.
- The development environment supported by the course staff is IntelliJ IDEA.
- In this assignment you work with Guice for the first time, specifically with the wrapper shown in the tutorial (kotlin-guice), and with MockK. Wherever this document says Guice, it means kotlin-guice.
- Section 2 defines the architecture you will use in all the remaining homework assignments this semester.
- Section 3 presents the applications you must implement in this assignment.

## 2. Architecture

In all the remaining assignments this semester you will implement an **application** on top of a database. Running the application has two stages:

1. **Setup stage:** the application loads data, given in some format from an external source, and builds the database it will use in the second stage. You must store the data persistently, using the storage interfaces defined in the assignment.
2. **Query stage:** the application answers queries about the data and updates the data when needed. This stage has a time limit, so in stage 1 you should store the data in a smart way that allows fast access. The template defines the interfaces of a **primitive data storage system**, an abstraction layer over working with files. You must work only with this system, not with the file system or any other mechanism directly! The system exposes a very small number of basic operations (in this assignment: writing and reading strings; the specific API will change from assignment to assignment). **Note:** you must implement a richer **library on top of the storage interfaces**. You will use this library in this assignment and in future ones, and you will write the application **on top of** it. Ideally, the application is not aware of the underlying storage layer at all. The staff's **tests** are written **on top of** the application layer, and the dependency on the storage layer is used for wiring with Guice.

Invest in your library: in the last assignment, libraries are swapped between students, and the library used most will earn a bonus to the final grade.

### 2.1 Gradle Project Structure

The project consists of a parent module and **five**¹ functional modules, six modules in total, all managed by Gradle:

1. **Parent module** (base²): all modules inherit from this project.
2. **File-system operations library module** (library): this library (which you implement in this assignment) provides general database functionality for the applications you build during the semester, and you will use it in future assignments too.
3. **Application module** (x³-app): contains the business logic of the assignment. The assignment's requirements are given at the application level.
4. **Tests module** (x-test): used by the course staff to test your code. It includes a few basic tests; during the real grading it is replaced with the final tests. Do not change this module.

¹ Don't panic! Splitting into several modules is meant to help you divide the program cleanly into separate parts. The main advantage of modules over packages is that dependencies between modules are much easier to enforce.
² This is the name of the top-level module of the project, a so-called Gradle Multiproject, which contains the other modules. There is no directory by this name.
³ Where x is the application name; in this assignment x = grades, books.

The recommended architecture looks like this:

```
Tests
  ↓
Application
  ↓
Library
  ↓
Primitive data storage system
```

### 2.2 Dependencies Between Projects

To encourage a correct split into modules, Gradle is used to enforce the dependencies between projects. In particular, the tests module depends on the application module, which depends on the library module, which depends on the primitive data storage system. The primitive data storage system is given only as an interface, which you will have to implement yourselves.

As said, the tests project knows only the application project. In general, tasks and tests are defined as requirements **on the application**. To allow testing your code, you will have to implement one or more classes in the application project. You will use Guice to configure the application.

### 2.3 Storage Interfaces in the Project

In this assignment the `LineStorage` and `LineStorageFactory` interfaces are in the local `library` module. They define a basic storage layer. You must implement the storage layer for your own tests and build on top of it a data library shared by both applications. When grading submissions, the course staff will use its own implementation of the basic storage layer, following the timings given below.

Dependencies on Guice, JUnit, Hamkrest, Kotest and MockK are managed in Gradle.

### 2.4 Gradle Directory Structure

For each of the Gradle modules books-app, grades-app and library, use the following directories as needed:

- `src/main/kotlin`: the module's own code.
- `src/main/resources`: configuration, output, input or any other non-code external resource **used by the code itself**.
- `src/test/kotlin`: here you write your unit tests, in each of the modules grades-app, books-app and library. Each module's coverage is computed only from the tests written in that module.
- `src/test/resources`: configuration, output, input or any other non-code external resource **used by your tests**.

When you import the project into your IDE, make sure you import it as a Gradle project!

## 3. Applications

### 3.1 The Grades Application

A basic "application" that stores students' ID numbers and grades and lets them retrieve them efficiently later. The application's lifetime has two parts:

1. Data-loading stage: in this stage the application receives the input as a string.
2. Service stage: in this stage the application receives a student ID as input and must return that student's grades.
   You must use the storage interfaces defined below. Between the initialization stage and the query stage, store the data only through these interfaces.
   You must implement the `GradesInitializer` and `GradesReader` interfaces so that the staff's tests can test your code. Read the code for the exact signatures.

#### 3.1.1 Application Input

The input is a string in CSV format (fields separated by commas). Each line contains a student's ID number and their grade in the course. You may assume a student ID has at most 9 digits and a grade is a natural number with at most 3 digits. A student may appear several times; in that case the last grade counts.

### 3.2 The BookScore Application

An "application" for writing book reviews (giving books a score). This application also has two stages:

1. Data-loading stage: the application receives the input as a string in **XML** format (note: not CSV as in Grades).
2. Service stage: the application supports several queries about reviews, reviewers and books.

You must implement the `BookScoreInitializer` and `BookScoreReader` interfaces so that the staff's tests can test your code. Go over the queries in the next section, and read the code and its documentation for the exact signatures.

#### 3.2.1 Application Input

The input is a string in XML format. Study the attached examples to understand the format. It is strongly recommended **not** to parse the XML yourselves, and to use a third-party library for it (all libraries must be imported through Gradle).

Every element at the root of the XML is of type `Reviewer`, and every `Reviewer` contains zero or more book `Reviews`. A `Reviewer` may appear several times, with reviews of the same books or of new books. There is no special element for books. If the same `Reviewer` has several reviews of the same book, the **last** review counts.

You may assume that Reviewer and book IDs consist of at least 1 and at most 10 characters, and that a book's score is an integer from 1 to 10.

#### 3.2.2 Queries

You must support several queries in the application. Queries are about a reviewer or about a book:

1. Check whether a given reviewer wrote a review of a given book
2. All books a given reviewer reviewed
3. The score a given reviewer gave a given book
4. All scores a given reviewer gave to books
5. The average score of a given reviewer
6. All reviewers of a given book
7. All scores reviewers gave a given book
8. The average score given to a given book

### 3.3 Storage Interfaces

The following storage interfaces support multiple files.

```kotlin
interface LineStorageFactory {
    fun open(fileName: String): LineStorage
}

interface LineStorage {
    fun appendLine(line: String)
    fun read(lineNumber: Int): String
    fun numberOfLines(): Int
}
```

`open` returns the file with the given name. An empty file is created the **first** time it is opened.

`appendLine()` adds a line at the **end** of the file. `read()` returns the content of a given line (the first line is, of course, number 0). `numberOfLines()` returns the total number of lines in the file.

The objects are obtained through Guice, via the `LineStorageModule` module. See the details below.

### 3.4 Time Limits

`open` takes time linear in the number of files created: 100 ms per file. For example, if you created ten files, the function returns after one second when opening the 11th file, and after 0 seconds when creating the first file (since no file has been created yet).

`append` completes immediately.

`read` takes time **linear** in the length of the returned line: 1 ms per character. For example, if the returned content is "123foobar", the function returns after 9 ms. Note that the time does not depend on the line **number**. `numberOfLines` returns after 100 ms.

These timings describe the library's built-in behavior, and you should treat them as given. In addition, the grades application must support up to **one million** students, and each test must take at most **10 seconds**. Each test includes at most one retrieval.

The books application must support up to **one million** reviewers and up to **one hundred thousand** books. Each reviewer writes up to **one hundred** reviews, and each book has up to **one hundred** reviewers. Each test must take at most **30 seconds**, and each test includes up to **five** different queries.

In general, the time limit covers only the time needed to answer the queries, **not** the time needed for setup.

### 3.5 Implementing the Storage Library

For development and testing you must implement `LineStorage` and `LineStorageFactory`. Use an implementation that simulates the operation timings above to check that you meet the time limits. The staff's tests will use the course staff's implementation.

### 3.6 Unit Tests

In this assignment you must write unit tests for every logical unit⁴ you implement. In particular, you must use MockK to verify that `open` is called **exactly** once per parameter (that is, `open("aa")` and `open("bb")` is legal, but `open("aa")` twice is not) in every call to `BookScoreReader`, and in every unit test that depends directly or indirectly on `LineStorage`.

You must make sure you reach line coverage of **more than 80%** in each of the two application modules and in the library module.

⁴ A logical unit is any class that performs some computation. There is no need to test objects that only hold data (POJOs), that is, that contain only getters or setters.

### 3.7 Dependency Injection and Guice

You must wire the system with Guice: you **must** use dependency injection and `@Inject` in every class where dependency injection is relevant. In addition, you must implement the `GradesModule` and `BookScoreModule` classes found in the application modules. The tests create an injector with the application module and with `LineStorageModule`.

In `GradesModule` you must provide **at least** bindings for `GradesReader` and `GradesInitializer`.
In `BookScoreModule` you must provide **at least** bindings for `BookScoreReader` and `BookScoreInitializer`.

The `library` module provides a skeleton of `LineStorageModule`. In it, bind `LineStorageFactory` to your implementation. `LineStorage` instances are obtained by calling `open`.

### 3.8 Additional Notes

- This assignment also grades the quality of your tests. For every logical unit you write, you must write a set of JUnit tests that verifies its behavior. Make sure your tests meet the standards taught in class.
- If you write your tests with Kotest, install the plugin in IntelliJ IDEA: go to File -> Settings -> Plugins, open the Marketplace tab, search for "kotest" and install it.
- In general, you are **not required** to use what was taught in class. However, it is **recommended**: many years of experience have shown that correct use of the principles taught leads to faster development that is also more correct (in terms of design).
- You have a lot of freedom in designing the system. Most design questions you encounter have **no** right/wrong answer, so discussion and consultation between partners is **critical** for internalizing the material and getting the most out of the course.
- You must build the applications on top of a general library. Think hard about how to split the work between the applications and the library. If you write too much code on the library side, you may waste time building an "overly generic" interface instead of solving the problem directly.
- All external libraries must be imported through Gradle only, using its dependencies mechanism.
- If you want to import additional libraries (for example, an XML parsing library), think about where it is best to declare the dependency so as to minimize its exposure.

## 4. Future Assignments

- This assignment is the first of three (iterations) in which we will work on and refine our data library.
- In each assignment you will build a separate application on top of the library. The general architecture is kept across the homework assignments. Designing the code according to the criteria taught in class will help you in future assignments.
- In the last assignment of the series you will have to choose another student's library and work with it. The more students choose to work with your library, the more bonus points you can get toward the final grade.

## 5. Submission Instructions

Fill in `base/README.md` with the submitters' details, design decisions, data structures, complexity, a test summary, and difficulties.

To check your tests' coverage, run the matching command from `base`:

```
gradlew.bat studentCoverage --continue      (Windows)
./gradlew studentCoverage --continue        (Linux/macOS)
```

For each of the three code modules, the report is in `./build/reports/jacoco/test`.

*(The PDF includes a screenshot of a "Technion Confessions" post asking "How do you know it's this?", with a reply from Regev Avraham: "Most of the staff, the simulator also comes with a selfCheck file; run it and see that everything works.")*

To create the submission zip, run the following command from the `base` directory. Gradle will create `submission.zip` in the `base` directory. On Windows:

```
gradlew.bat submission
```

On Linux or macOS:

```
./gradlew submission
```

If you create the archive manually, follow these steps:

1. Make a copy of the project's parent directory (`base`).
2. In the copy, delete the following directories:
   a. In `base`, delete the directories `.gradle`, `.idea`, `.kotlin`.
   b. Keep the files in `base/gradle/wrapper` and the `gradlew` and `gradlew.bat` scripts in the copy.
   c. Delete the `build` directory in `base` and in every module.
3. Create a ZIP archive of the contents of `base`. The project files and module directories should be directly at the root of the archive.

Copy the archive into the check directory under the name `submission.zip`, and run there:

```
python selfCheck.py
```

The check directory needs the following files and directories:

- `App-test`: contains the two test packages. Keep the test code and Resources at these paths:
  - `App-test/grades-test/src/test`
  - `App-test/books-test/src/test`
- `selfCheck.py`: our script.
- `storage`: contains the storage implementation for testing, including `LineStorageModule`, in the package defined in the skeleton.
- `submission.zip`: your submission.

The script measures line coverage in each of the three code modules from that module's unit tests. It then replaces, in a copy of the project, the tests in the grades-test and books-test modules with the staff tests from `App-test` and runs them to verify that your implementation works. (Note: the example tests supplied with the assignment.) The staff tests determine the test grade out of 100. If coverage in any of the three code modules is 80% or less, or there is no coverage report for it, you get a 10-point penalty. The grade and reports are saved in the `selfCheck-results` directory.

## 6. Pre-Submission Checklist

- You implemented all four application interfaces and the shared data library.
- Both application capabilities run on the same backend and do not overwrite each other's data.
- All data needed for queries is stored only through the provided storage interfaces.
- You wrote tests for every logical unit, and MockK tests for a single call to `open` as defined in the assignment.
- All tests pass, you checked performance, and you filled in `README.md`.
- You created the archive and ran selfCheck on it.

**Good luck!**
