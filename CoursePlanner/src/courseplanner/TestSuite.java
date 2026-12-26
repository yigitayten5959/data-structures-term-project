package courseplanner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Executable test suite (10 meaningful test cases covering normal operations,
 * edge cases, cycles, invalid input, disconnected vertices and several dataset
 * sizes). Writes results/test_results.txt as evidence of successful execution.
 */
public final class TestSuite {

    private static final Path RESULT_FILE = Paths.get("results", "test_results.txt");
    private static int passed;
    private static int failed;
    private static final StringBuilder LOG = new StringBuilder();

    private TestSuite() {
    }

    private static void check(boolean condition, String description) {
        if (condition) {
            passed++;
            LOG.append("  [PASS] ").append(description).append('\n');
        } else {
            failed++;
            LOG.append("  [FAIL] ").append(description).append('\n');
        }
    }

    private static void expectException(Runnable action, String description) {
        try {
            action.run();
            check(false, description + " (expected exception, none thrown)");
        } catch (IllegalArgumentException e) {
            check(true, description + " -> " + e.getMessage());
        }
    }

    private static boolean containsCode(List<Course> courses, String code) {
        for (Course c : courses) {
            if (c.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsAll(List<String> list, String... codes) {
        return list != null && list.containsAll(Arrays.asList(codes));
    }

    public static int run() throws IOException {
        passed = 0;
        failed = 0;
        LOG.setLength(0);
        LOG.append("UNIVERSITY COURSE PLANNER - TEST RESULTS\n");
        LOG.append("Timestamp: ").append(java.time.LocalDateTime.now()).append('\n');
        LOG.append("Java: ").append(System.getProperty("java.version")).append("\n\n");

        testMainDataset();
        testGeneratedDatasetSizes();
        testAddRemoveOperations();
        testInvalidInputAndDuplicates();
        testCycleDetection();
        testEligibility();
        testEmptyAndDisconnectedCatalog();
        testRelationshipQueries();
        testCsvValidation();
        testEditingPreservesConsistency();

        LOG.append('\n').append("TOTAL: ").append(passed).append(" passed, ")
                .append(failed).append(" failed\n");
        Files.createDirectories(RESULT_FILE.toAbsolutePath().getParent());
        Files.write(RESULT_FILE, LOG.toString().getBytes(StandardCharsets.UTF_8));
        System.out.print(LOG);
        return failed;
    }

    private static void testMainDataset() throws IOException {
        LOG.append("Test 1: Main curriculum dataset and both topological algorithms\n");
        CourseCatalog catalog = DatasetLoader.loadMain();
        check(catalog.courseCount() == 30, "30 courses loaded (actual " + catalog.courseCount() + ")");
        check(catalog.dependencyCount() >= 40,
                "at least 40 prerequisites loaded (actual " + catalog.dependencyCount() + ")");
        check(catalog.directedCycleNames() == null, "no directed cycle in main curriculum");
        List<Course> dfs = catalog.topologicalOrderDFS();
        CourseCatalog.KahnResult kahn = catalog.topologicalOrderKahn();
        check(catalog.isValidTopologicalOrder(dfs), "algs4 Topological produces a valid order");
        check(!kahn.hasCycle() && catalog.isValidTopologicalOrder(kahn.getOrder()),
                "independent Kahn algorithm produces a valid order");
    }

    private static void testGeneratedDatasetSizes() throws IOException {
        LOG.append("Test 2: Generated curricula of increasing size\n");
        for (int size : DataGenerator.DEFAULT_SIZES) {
            CourseCatalog catalog = DatasetLoader.loadGenerated(size);
            List<Course> dfs = catalog.topologicalOrderDFS();
            CourseCatalog.KahnResult kahn = catalog.topologicalOrderKahn();
            check(catalog.courseCount() == size && catalog.dependencyCount() >= 40,
                    "size " + size + ": " + catalog.courseCount() + " courses, "
                            + catalog.dependencyCount() + " prerequisites (>= 40)");
            check(catalog.isValidTopologicalOrder(dfs)
                            && !kahn.hasCycle()
                            && catalog.isValidTopologicalOrder(kahn.getOrder()),
                    "size " + size + ": both algorithms return valid orders");
        }
    }

    private static void testAddRemoveOperations() {
        LOG.append("Test 3: Add/remove courses and prerequisite relationships\n");
        CourseCatalog catalog = new CourseCatalog();
        catalog.addCourse("CS101", "Intro to Programming", 4);
        catalog.addCourse("CS102", "Data Structures", 4);
        catalog.addCourse("CS201", "OOP", 4);
        CourseCatalog.AddPrerequisiteResult r1 = catalog.addPrerequisite("CS101", "CS102");
        CourseCatalog.AddPrerequisiteResult r2 = catalog.addPrerequisite("CS102", "CS201");
        check(r1.isAdded() && r2.isAdded(), "two prerequisite relationships added");
        check(catalog.dependencyCount() == 2, "dependency count is 2");
        check(catalog.removePrerequisite("CS102", "CS201")
                        && catalog.dependencyCount() == 1,
                "prerequisite removed");
        check(catalog.removeCourse("CS101")
                        && catalog.courseCount() == 2
                        && catalog.dependencyCount() == 0,
                "removing a course cascades to its dependent edges");
        check(catalog.indexOf("CS101") == -1 && !catalog.hasCourse("CS101"),
                "removed course no longer exists in the hash symbol table");
        check(catalog.isValidTopologicalOrder(catalog.topologicalOrderKahn().getOrder()),
                "orders stay valid after edits");
    }

    private static void testInvalidInputAndDuplicates() {
        LOG.append("Test 4: Input validation and duplicate keys\n");
        CourseCatalog catalog = new CourseCatalog();
        catalog.addCourse("CS101", "Intro", 4);
        expectException(() -> catalog.addCourse("cs101", "Duplicate", 3), "duplicate course code (case-insensitive)");
        expectException(() -> catalog.addCourse("", "Empty", 3), "empty course code");
        expectException(() -> catalog.addCourse("CS102", "", 3), "empty course title");
        expectException(() -> catalog.addCourse("CS102", "Bad credits", 0), "credits outside 1..12");
        catalog.addCourse("CS102", "Data Structures", 4);
        check(!catalog.addPrerequisite("UNKNOWN", "CS102").isAdded(), "unknown prerequisite rejected");
        check(!catalog.addPrerequisite("CS101", "UNKNOWN").isAdded(), "unknown target course rejected");
        check(!catalog.addPrerequisite("CS101", "CS101").isAdded(), "self-loop rejected");
        check(catalog.addPrerequisite("CS101", "CS102").isAdded(), "valid prerequisite accepted");
        check(!catalog.addPrerequisite("CS101", "CS102").isAdded(), "duplicate prerequisite rejected");
        check(catalog.courseCount() == 2 && catalog.dependencyCount() == 1,
                "invalid operations left catalogue unchanged");
    }

    private static void testCycleDetection() throws IOException {
        LOG.append("Test 5: Circular prerequisite detection (algs4 and independent Kahn)\n");
        CourseCatalog catalog = DatasetLoader.loadCyclic();
        List<String> dfsCycle = catalog.directedCycleNames();
        CourseCatalog.KahnResult kahn = catalog.topologicalOrderKahn();
        check(containsAll(dfsCycle, "CYC101", "CYC102", "CYC103"),
                "algs4 DirectedCycle names the cycle: " + dfsCycle);
        check(containsAll(kahn.getCycle(), "CYC101", "CYC102", "CYC103"),
                "independent Kahn cycle reconstruction names the cycle: " + kahn.getCycle());
        check(catalog.topologicalOrderDFS() == null, "DFS topological sort refuses cyclic graph");
        check(kahn.getOrder().size() < catalog.courseCount(), "Kahn cannot finish a cyclic graph");
        check(!catalog.isValidTopologicalOrder(null), "null order is not a valid topological order");

        check(catalog.removePrerequisite("CYC103", "CYC101"), "cycle-breaking edge removed");
        CourseCatalog.KahnResult afterKahn = catalog.topologicalOrderKahn();
        check(catalog.directedCycleNames() == null
                        && catalog.isValidTopologicalOrder(catalog.topologicalOrderDFS())
                        && !afterKahn.hasCycle()
                        && catalog.isValidTopologicalOrder(afterKahn.getOrder()),
                "removing one edge restores a valid acyclic curriculum");
    }

    private static void testEligibility() throws IOException {
        LOG.append("Test 6: Eligibility check based on completed courses\n");
        CourseCatalog catalog = DatasetLoader.loadMain();
        List<Course> eligible = catalog.eligibleCourses(Arrays.asList("MATH101", "CS101", "ENG101"));
        check(containsCode(eligible, "MATH202"), "MATH202 (no prerequisites) is eligible");
        check(containsCode(eligible, "CS201"), "CS201 (needs CS101) is eligible");
        check(containsCode(eligible, "MATH102"), "MATH102 (needs MATH101) is eligible");
        check(!containsCode(eligible, "CS102"), "CS102 (needs MATH202) is not yet eligible");
        check(!containsCode(eligible, "CS202"), "CS202 (needs CS102, CS201, MATH202) is not eligible");
        check(!containsCode(eligible, "CS101"), "completed courses are not listed as eligible");

        List<Course> afterMore = catalog.eligibleCourses(
                Arrays.asList("MATH101", "MATH102", "MATH201", "CS101",
                        "CS102", "CS201", "CS202", "MATH202"));
        check(containsCode(afterMore, "CS301"), "CS301 becomes eligible after CS202 and MATH201");
        check(!containsCode(afterMore, "CS401"), "CS401 still blocked by CS301");
    }

    private static void testEmptyAndDisconnectedCatalog() {
        LOG.append("Test 7: Empty catalogue and disconnected components\n");
        CourseCatalog empty = new CourseCatalog();
        check(empty.topologicalOrderDFS() != null && empty.topologicalOrderDFS().isEmpty(),
                "empty catalogue has an empty valid DFS order");
        check(empty.topologicalOrderKahn().getOrder().isEmpty()
                        && !empty.topologicalOrderKahn().hasCycle(),
                "empty catalogue has an empty valid Kahn order");
        check(empty.eligibleCourses(Collections.singletonList("UNKNOWN")).isEmpty(),
                "empty catalogue has no eligible courses");

        CourseCatalog disconnected = new CourseCatalog();
        disconnected.addCourse("A", "Isolated A", 3);
        disconnected.addCourse("B", "Isolated B", 3);
        disconnected.addCourse("C", "Isolated C", 3);
        check(disconnected.eligibleCourses(Collections.emptyList()).size() == 3,
                "all disconnected courses are eligible with empty completed list");
        check(disconnected.isValidTopologicalOrder(disconnected.topologicalOrderKahn().getOrder()),
                "disconnected catalogue has a valid Kahn order");
        disconnected.addPrerequisite("A", "B");
        check(disconnected.isValidTopologicalOrder(disconnected.topologicalOrderDFS())
                        && disconnected.isValidTopologicalOrder(disconnected.topologicalOrderKahn().getOrder()),
                "orders remain valid with disconnected component C and edge A -> B");
    }

    private static void testRelationshipQueries() throws IOException {
        LOG.append("Test 8: Direct prerequisites, dependents and traversal orders\n");
        CourseCatalog catalog = DatasetLoader.loadMain();
        List<Course> prereqs = catalog.prerequisitesOf("CS202");
        check(containsCode(prereqs, "CS102") && containsCode(prereqs, "CS201")
                        && containsCode(prereqs, "MATH202") && prereqs.size() == 3,
                "CS202 has exactly 3 direct prerequisites");
        List<Course> dependents = catalog.dependentsOf("CS301");
        check(containsCode(dependents, "CS401") && containsCode(dependents, "CS402"),
                "dependents of CS301 include CS401 and CS402");
        String cs101Adjacency = Arrays.stream(catalog.dependencyAdjacencyList().split("\\R"))
                .filter(line -> line.startsWith("CS101")).findFirst().orElse("");
        check(cs101Adjacency.contains("CS102") && cs101Adjacency.contains("CS201"),
                "adjacency list shows outgoing dependencies: " + cs101Adjacency.trim());
        check(catalog.depthFirstOrderSummary().contains("reverse postorder:"),
                "DepthFirstOrder summary includes reverse postorder");
        check(catalog.getCourse("cs101").getTitle().equals("Introduction to Programming"),
                "case-insensitive hash symbol table lookup works");
    }

    private static void testCsvValidation() throws IOException {
        LOG.append("Test 9: CSV parsing errors\n");
        Path dir = Paths.get("results");
        Files.createDirectories(dir);
        Path badCourses = dir.resolve("_bad_courses.csv");
        Path badPrereqs = dir.resolve("_bad_prereqs.csv");
        Files.write(badCourses, "code,title,credits\nCS101,Intro\n".getBytes(StandardCharsets.UTF_8));
        expectException(() -> {
            try {
                DatasetLoader.load(badCourses, DatasetLoader.MAIN_PREREQUISITES);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }, "malformed course line rejected with line number");

        Files.write(badCourses, "code,title,credits\nCS101,Intro,4\n"
                .getBytes(StandardCharsets.UTF_8));
        Files.write(badPrereqs, "prerequisite,course\nCS101,NO_SUCH_COURSE\n"
                .getBytes(StandardCharsets.UTF_8));
        expectException(() -> {
            try {
                DatasetLoader.load(badCourses, badPrereqs);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }, "unknown course in prerequisite CSV rejected");
        Files.deleteIfExists(badCourses);
        Files.deleteIfExists(badPrereqs);
    }

    private static void testEditingPreservesConsistency() throws IOException {
        LOG.append("Test 10: Live editing keeps both algorithms consistent\n");
        CourseCatalog catalog = DatasetLoader.loadMain();
        catalog.addCourse("CS411", "Special Topics", 3);
        CourseCatalog.AddPrerequisiteResult acyclic = catalog.addPrerequisite("CS301", "CS411");
        check(acyclic.isAdded() && acyclic.getCycle() == null,
                "adding acyclic prerequisite succeeds without warning");
        CourseCatalog.AddPrerequisiteResult cyclic = catalog.addPrerequisite("CS411", "CS101");
        check(cyclic.isAdded() && cyclic.getCycle() != null,
                "adding cycle-creating prerequisite warns with cycle: " + cyclic.getCycle());
        check(catalog.topologicalOrderDFS() == null && catalog.topologicalOrderKahn().hasCycle(),
                "both algorithms detect the newly created cycle");
        check(catalog.removePrerequisite("CS411", "CS101"), "cycle removed");
        check(catalog.isValidTopologicalOrder(catalog.topologicalOrderDFS())
                        && catalog.isValidTopologicalOrder(catalog.topologicalOrderKahn().getOrder()),
                "both algorithms recover to valid orders after cycle removal");
    }

    public static void main(String[] args) throws IOException {
        int failures = run();
        if (failures > 0) {
            System.exit(1);
        }
    }
}
