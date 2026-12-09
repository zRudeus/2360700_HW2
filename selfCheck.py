"""Grade Exercise 2 ZIP files using the App-test and storage folders in the current directory."""

import argparse
import csv
import json
import os
import re
import shutil
import signal
import stat
import subprocess
import sys
import zipfile
from collections import Counter, defaultdict
from math import fsum
from pathlib import Path, PurePosixPath
from uuid import uuid4
from xml.etree import ElementTree


TEST_MODULES = ("grades-test", "books-test")
PRODUCTION_MODULES = ("grades-app", "books-app", "library")
MODULES = (*PRODUCTION_MODULES, *TEST_MODULES)
STORAGE_PACKAGE = "il.ac.technion.cs.sd.books.external"
ZIP_NAME = re.compile(r"([0-9]{9})(?:-([0-9]{9}))?\.zip", re.IGNORECASE)
DEMO_ZIP_NAME = "submission.zip"
TIMEOUT = 300
STAFF_TEST_TIMEOUT = 900
COVERAGE_MAX_TOTAL = 100 * len(PRODUCTION_MODULES)
COVERAGE_FULL_CREDIT_THRESHOLD = 240
COVERAGE_REDUCED_PENALTY_THRESHOLD = 210
COVERAGE_MAX_PENALTY = 20
TEST_POINTS = 100


class CheckerError(Exception):
    """The checker inputs or environment are invalid."""


class SubmissionError(Exception):
    """The submission could not be built or graded."""


def submission_ids(archive):
    if archive.name.casefold() == DEMO_ZIP_NAME:
        return []
    match = ZIP_NAME.fullmatch(archive.name)
    if not match:
        raise CheckerError(f"Invalid submission filename {archive.name!r}. "
                           "Use ID1.zip or ID1-ID2.zip with nine digits per ID.")
    return [student_id for student_id in match.groups() if student_id is not None]


def find_submissions(directory):
    archives = sorted(path for path in directory.iterdir() if path.is_file() and path.suffix.lower() == ".zip")
    if not archives:
        raise CheckerError("Put one or more ID1.zip or ID1-ID2.zip files in this directory.")
    seen = {}
    for archive in archives:
        ids = submission_ids(archive)
        if not ids and len(archives) != 1:
            raise CheckerError("Use Submission.zip by itself for a demo. Give every ZIP in a batch student IDs.")
        for student_id in ids:
            if student_id in seen:
                raise CheckerError(f"Student ID {student_id} appears more than once in {seen[student_id]} and {archive.name}.")
            seen[student_id] = archive.name
    return archives


def checker_inputs(directory):
    suites = {}
    for module in TEST_MODULES:
        source = directory / "App-test" / module / "src/test"
        if not any(
            path.is_file() and path.suffix in {".kt", ".java"} for path in source.rglob("*")
        ):
            raise CheckerError(f"Missing grading test sources in {source.relative_to(directory)}.")
        suites[module] = source

    storage_root = directory / "storage"
    kotlin_root = storage_root / "src/main/kotlin"
    storage_files = {}
    for source in sorted((kotlin_root if kotlin_root.is_dir() else storage_root).rglob("*.kt")):
        package = re.search(r"^\s*package\s+([\w.]+)\s*$", source.read_text(encoding="utf-8-sig"), re.MULTILINE)
        if not package or not all(part.isidentifier() for part in package[1].split(".")):
            raise CheckerError(f"Missing or invalid Kotlin package declaration in {source}.")
        destination = Path(*package[1].split("."), source.name)
        if destination in storage_files:
            raise CheckerError(f"Duplicate storage source destination {destination}.")
        storage_files[destination] = source

    storage_module = Path(*STORAGE_PACKAGE.split("."), "LineStorageModule.kt")
    if storage_module not in storage_files:
        raise CheckerError(f"Put {STORAGE_PACKAGE}.LineStorageModule in the storage folder.")
    resources = storage_root / "src/main/resources"
    return suites, storage_files, resources


JDK_HELP = (
    "To find JDK 21:\n"
    "  1. Run: java -version\n"
    "     A version other than 21 only means Java 21 is not your default.\n"
    "  2. In IntelliJ, open File > Project Structure > SDKs.\n"
    "     Select JDK 21 and copy its JDK home path. If it is not listed, install or add JDK 21 first.\n"
    '  3. Add this to your self-check command: --java-home "<JDK 21 home path>"\n'
    "     Use the JDK main directory containing bin, not bin or java.exe.\n"
    "     Alternatively, set JAVA_HOME to that directory."
)


def java_environment(java_home=None):
    suffix = ".exe" if os.name == "nt" else ""
    if java_home is None:
        java_home = os.environ.get("JAVA_HOME")
    executable = Path(java_home) / "bin" / f"java{suffix}" if java_home else shutil.which("java")
    if not executable or not Path(executable).is_file():
        raise CheckerError("JDK 21 was not found.\n" + JDK_HELP)
    java = Path(executable).resolve()
    if not java.with_name(f"javac{suffix}").is_file():
        raise CheckerError("A full JDK 21 is required.\n" + JDK_HELP)
    try:
        version = subprocess.run([str(java), "-version"], capture_output=True, timeout=15)
    except (OSError, subprocess.SubprocessError) as error:
        raise CheckerError(f"Cannot check the Java version: {error}\n{JDK_HELP}") from error
    message = (version.stdout + version.stderr).decode("utf-8", errors="replace")
    if version.returncode or not re.search(r'version "21(?:[."]|$)', message):
        raise CheckerError(f"JDK 21 is required.\n{message.strip()}\n{JDK_HELP}")
    env = os.environ.copy()
    env["JAVA_HOME"] = str(java.parent.parent)
    env["PATH"] = str(java.parent) + os.pathsep + env.get("PATH", "")
    return env


def kill_process_tree(process):
    if os.name == "nt":
        subprocess.run(["taskkill.exe", "/PID", str(process.pid), "/T", "/F"],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                       timeout=15, creationflags=subprocess.CREATE_NO_WINDOW)
        if process.poll() is None:
            process.kill()
    else:
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
    process.wait(timeout=15)


def run_gradle(project, results, label, env, *tasks, timeout=TIMEOUT):
    if os.name == "nt":
        command = [os.environ.get("COMSPEC", "cmd.exe"), "/d", "/c", "gradlew.bat"]
        options = {"creationflags": subprocess.CREATE_NO_WINDOW}
    else:
        command = ["sh", "gradlew"]
        options = {"start_new_session": True}
    command.extend(("--no-daemon", "--console=plain", "--continue", *tasks))
    with (results / f"{label}.stdout.txt").open("wb") as stdout, (results / f"{label}.stderr.txt").open("wb") as stderr:
        process = subprocess.Popen(command, cwd=project, env=env, stdin=subprocess.DEVNULL,
                                   stdout=stdout, stderr=stderr, **options)
        timed_out = False
        try:
            process.wait(timeout=timeout)
        except subprocess.TimeoutExpired:
            timed_out = True
            kill_process_tree(process)
        except BaseException:
            kill_process_tree(process)
            raise
    return {"exit_code": process.returncode, "timed_out": timed_out}


def extract_project(archive, destination):
    reserved = {"CON", "PRN", "AUX", "NUL", *(f"COM{i}" for i in range(1, 10)), *(f"LPT{i}" for i in range(1, 10))}
    ignored = {"__macosx", "build", "out", ".gradle", ".idea", ".kotlin", ".git"}
    try:
        with zipfile.ZipFile(archive) as source:
            entries = source.infolist()
            if len(entries) > 10000 or sum(entry.file_size for entry in entries) > 256 * 1024 * 1024:
                raise SubmissionError("Archive exceeds 10,000 entries or 256 MiB uncompressed.")
            seen = set()
            for entry in entries:
                parts = PurePosixPath(entry.filename.replace("\\", "/")).parts
                if (not parts or any(part in {"/", "//", ".."} or ":" in part or part.endswith((".", " "))
                                     or part.split(".")[0].upper() in reserved for part in parts)):
                    raise SubmissionError(f"Unsafe archive path: {entry.filename}")
                kind = stat.S_IFMT(entry.external_attr >> 16)
                if kind not in (0, stat.S_IFREG, stat.S_IFDIR):
                    raise SubmissionError(f"Archive links and special files are not supported: {entry.filename}")
                key = tuple(part.casefold() for part in parts)
                if key in seen:
                    raise SubmissionError(f"Duplicate archive path: {entry.filename}")
                seen.add(key)
                if ignored.intersection(key if entry.is_dir() else key[:-1]):
                    continue
                target = destination.joinpath(*parts)
                if not target.resolve().is_relative_to(destination.resolve()):
                    raise SubmissionError(f"Unsafe archive path: {entry.filename}")
                if entry.is_dir():
                    target.mkdir(parents=True, exist_ok=True)
                else:
                    target.parent.mkdir(parents=True, exist_ok=True)
                    with source.open(entry) as data, target.open("xb") as output:
                        shutil.copyfileobj(data, output)
    except (zipfile.BadZipFile, RuntimeError, NotImplementedError, ValueError, FileExistsError, NotADirectoryError) as error:
        raise SubmissionError(f"Cannot extract ZIP: {error}") from error

    project = destination
    if not (project / "settings.gradle.kts").is_file() and (destination / "base").is_dir():
        project = destination / "base"
    required = ["gradlew", "gradlew.bat", "gradle/wrapper/gradle-wrapper.jar",
                "gradle/wrapper/gradle-wrapper.properties", "build.gradle.kts", "settings.gradle.kts"]
    required.extend(f"{module}/build.gradle.kts" for module in MODULES)
    missing = [name for name in required if not (project / name).is_file()]
    if missing:
        raise SubmissionError("Missing project files: " + ", ".join(missing))
    return project


def remove_project_tree(project, directory):
    if not directory.resolve().is_relative_to(project.resolve()) or directory.resolve() == project.resolve():
        raise SubmissionError(f"Unexpected project directory: {directory}")
    if directory.exists():
        shutil.rmtree(directory)


def install_grading_inputs(project, suites, storage_files, storage_resources):
    for module, source in suites.items():
        destination = project / module / "src/test"
        remove_project_tree(project, destination)
        shutil.copytree(source, destination)
        remove_project_tree(project, project / module / "build/test-results/test")
        remove_project_tree(project, project / module / "build/reports/tests/test")
    main = project / "library/src/main"
    for relative, source in storage_files.items():
        destination = main / "kotlin" / relative
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)
    if storage_resources.is_dir():
        shutil.copytree(storage_resources, main / "resources", dirs_exist_ok=True)


def coverage_counter(node):
    counter = node.find("counter[@type='LINE']")
    if counter is None:
        return None
    covered, missed = int(counter.attrib["covered"]), int(counter.attrib["missed"])
    return 100 * covered / (covered + missed) if covered + missed else None


def collect_coverage(project, results):
    coverage = {}
    for module in PRODUCTION_MODULES:
        source = project / module / "build/reports/jacoco/test"
        xml_path = source / "jacocoTestReport.xml"
        if not xml_path.is_file():
            coverage[module] = {"line_coverage": None, "classes": {}}
            continue
        report = ElementTree.parse(xml_path).getroot()
        classes = {node.attrib["name"].replace("/", "."): percent
                   for node in report.findall(".//class")
                   if (percent := coverage_counter(node)) is not None}
        coverage[module] = {"line_coverage": coverage_counter(report), "classes": classes}
        shutil.copytree(source, results / "coverage" / module)
    return coverage


def collect_tests(project, results):
    tests = []
    missing = []
    occurrences = Counter()
    for module in TEST_MODULES:
        source = project / module / "build/test-results/test"
        reports = sorted(source.glob("TEST-*.xml"))
        cases = []
        for report in reports:
            cases.extend(ElementTree.parse(report).getroot().findall("testcase"))
        if not cases or any(case.get("name") in {"initializationError", "executionError"}
                            or "Gradle Test Executor" in case.get("classname", "") for case in cases):
            missing.append(module)
        if reports:
            destination = results / "junit" / module
            destination.mkdir(parents=True)
            for report in reports:
                shutil.copy2(report, destination)
        for case in cases:
            name = f"{module}::{case.get('classname', '')}::{case.get('name', '')}"
            occurrences[name] += 1
            key = name if occurrences[name] == 1 else f"{name} [#{occurrences[name]}]"
            failure = case.find("failure")
            if failure is None:
                failure = case.find("error")
            status = "failed" if failure is not None else "skipped" if case.find("skipped") is not None else "passed"
            tests.append({"id": key, "module": module, "status": status,
                          "details": (failure.get("message") or failure.text or "").strip() if failure is not None else ""})
        html = project / module / "build/reports/tests/test"
        if html.is_dir():
            shutil.copytree(html, results / "test-html" / module)
    return tests, missing


def total_coverage(coverage):
    return fsum(
        coverage.get(module, {}).get("line_coverage") or 0
        for module in PRODUCTION_MODULES
    )


def coverage_penalty(total):
    if total >= COVERAGE_FULL_CREDIT_THRESHOLD:
        return 0
    if total >= COVERAGE_REDUCED_PENALTY_THRESHOLD:
        return COVERAGE_MAX_PENALTY//2
    return COVERAGE_MAX_PENALTY


def grade_submission(archive, destination, results, inputs, env):
    report = {"submission": archive.name, "ids": submission_ids(archive),
              "grade": 0, "max_grade": TEST_POINTS, "test_points": 0,
              "coverage_total": 0, "coverage_penalty": COVERAGE_MAX_PENALTY,
              "tests": [], "coverage": {}}
    try:
        print("  Extracting and building the submitted project...", flush=True)
        project = extract_project(archive, destination)
        report["build"] = run_gradle(project, results, "build", env, "assemble")
        if report["build"]["exit_code"] != 0:
            reason = "build_timeout" if report["build"]["timed_out"] else "build_failed"
            report.update(error_type=reason, message="The submission did not build. See the build logs.")
            return report
        print("  Measuring coverage from the app and library unit tests...", flush=True)
        report["coverage_run"] = run_gradle(project, results, "student-coverage", env, ":studentUnitCoverage")
        try:
            report["coverage"] = collect_coverage(project, results)
        except (ElementTree.ParseError, OSError, KeyError, ValueError) as error:
            report["coverage_error"] = str(error)

        print("  Replacing the supplied examples in the test modules and running the grading tests...", flush=True)
        install_grading_inputs(project, *inputs)
        report["test_run"] = run_gradle(project, results, "staff-tests", env, "--rerun-tasks",
                                       *(f":{module}:test" for module in TEST_MODULES),
                                       timeout=STAFF_TEST_TIMEOUT)
        tests, missing = collect_tests(project, results)
        report["tests"] = tests
        if report["test_run"]["timed_out"]:
            report.update(error_type="test_timeout", message="The grading test run timed out.")
        elif missing or (report["test_run"]["exit_code"] != 0 and not any(case["status"] == "failed" for case in tests)):
            report.update(error_type="test_run_failed",
                          message="The grading test run did not produce complete results. See the staff-test logs."
                          + (f" Incomplete modules: {', '.join(missing)}." if missing else ""))
        else:
            points = TEST_POINTS / len(tests)
            for case in tests:
                case.update(max_points=points, points=points if case["status"] == "passed" else 0)
            report["test_points"] = TEST_POINTS * sum(case["status"] == "passed" for case in tests) / len(tests)
    except SubmissionError as error:
        report.update(error_type="submission_error", message=str(error))
    except (OSError, subprocess.SubprocessError, ElementTree.ParseError) as error:
        report.update(error_type="checker_error", message=str(error))
    total = total_coverage(report["coverage"])
    penalty = coverage_penalty(total)
    report["grade"] = round(max(0, report["test_points"] - penalty), 2)
    report["test_points"] = round(report["test_points"], 2)
    report["coverage_total"] = total
    report["coverage_penalty"] = penalty
    return report


def write_json(path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def write_feedback(results, report):
    write_json(results / "report.json", report)
    lines = [report["submission"], f"Score: {report['grade']:g}/100",
             f"Grading tests: {report['test_points']:g}/{TEST_POINTS}",
             f"Total line coverage: {report['coverage_total']:.8g}/{COVERAGE_MAX_TOTAL}",
             f"Coverage penalty: {report['coverage_penalty']} points"]
    if report.get("message"):
        lines.append(report["message"])
    lines.extend(("", "Grading tests"))
    for case in report["tests"]:
        points = f" ({case['points']:.4g}/{case['max_points']:.4g})" if "points" in case else ""
        lines.append(f"{case['id']}: {case['status']}{points}")
        if case["details"]:
            lines.append(case["details"])
    lines.extend(("", "Student line coverage by module"))
    coverage_run = report.get("coverage_run")
    if coverage_run and coverage_run["exit_code"] != 0:
        problem = "timed out" if coverage_run["timed_out"] else "reported errors"
        lines.append(f"The coverage run {problem}. See the student-coverage logs.")
    if report.get("coverage_error"):
        lines.append(f"Could not read the coverage reports: {report['coverage_error']}")
    for module in PRODUCTION_MODULES:
        data = report["coverage"].get(module, {})
        percent = data.get("line_coverage")
        lines.append(f"{module}: {f'{percent:.8g}%' if percent is not None else 'unavailable'}")
    (results / "summary.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")


def write_aggregate_reports(output, reports):
    all_results = defaultdict(dict)
    for report in reports:
        for case in report["tests"]:
            all_results[case["id"]][report["submission"]] = case
    statuses = ("passed", "failed", "timeout", "not run", "skipped")
    statistics = []
    with (output / "test_statistics.csv").open("w", encoding="utf-8", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["test", "total pass", "total failed", "total timeout", "total not run", "total skipped",
                         *(Path(report["submission"]).stem for report in reports)])
        for name, results in sorted(all_results.items()):
            groups = defaultdict(list)
            outcomes = []
            for report in reports:
                archive = report["submission"]
                case = results.get(archive)
                status = case["status"] if case else "timeout" if report.get("error_type") == "test_timeout" else "not run"
                details = case["details"] if case else report.get("message", "")
                groups[(status, details)].append(archive)
                outcomes.append(status)
            counts = Counter(outcomes)
            writer.writerow([name, *(counts[status] for status in statuses), *outcomes])
            statistics.append({"id": name, "counts": dict(counts),
                               "result_groups": [{"status": status, "details": details, "submissions": submissions}
                                                 for (status, details), submissions in groups.items()]})
    write_json(output / "test_report.json", {"submission_count": len(reports), "tests": statistics})


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java-home", type=Path,
                        help="JDK 21 directory to use for this run. Overrides JAVA_HOME and Java on PATH.")
    args = parser.parse_args(argv)
    try:
        directory = Path.cwd()
        archives = find_submissions(directory)
        inputs = checker_inputs(directory)
        env = java_environment(args.java_home)
        output_root = directory / "selfCheck-results"
        output_root.mkdir(exist_ok=True)
        output = output_root / f"run-{uuid4().hex[:12]}"
        output.mkdir()
        feedback = output / "feedback"
        feedback.mkdir()
        reports = []
        with (output / "grades.csv").open("w", encoding="utf-8", newline="") as stream:
            writer = csv.writer(stream)
            writer.writerow(["ID", "Grade", "Submission", "Error"])
            for index, archive in enumerate(archives, 1):
                print(f"[{index}/{len(archives)}] {archive.name}", flush=True)
                work = output / "build" / archive.stem
                results = feedback / archive.stem
                results.mkdir(parents=True)
                report = grade_submission(archive, work / "project", results, inputs, env)
                reports.append(report)
                write_feedback(results, report)
                for student_id in report["ids"] or [""]:
                    writer.writerow([student_id, f"{report['grade']:g}", archive.name, report.get("message", "")])
                stream.flush()
                print(f"  Score: {report['grade']:g}/100 "
                      f"(tests {report['test_points']:g}/{TEST_POINTS}, "
                      f"coverage {report['coverage_total']:.8g}/{COVERAGE_MAX_TOTAL}, "
                      f"coverage penalty {report['coverage_penalty']} points)")
                if report.get("message"):
                    print(f"  {report['message']}")
        write_aggregate_reports(output, reports)
        print(f"Results: {output}")
        return 0
    except (CheckerError, OSError, subprocess.SubprocessError, UnicodeError) as error:
        print(f"Checker error: {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
