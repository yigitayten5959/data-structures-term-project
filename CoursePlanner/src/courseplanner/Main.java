package courseplanner;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Console entry point of the University Course Planner (Project 4).
 *
 * Run from the project root:
 *   javac -cp lib/algs4.jar -d out src/courseplanner/*.java
 *   java -cp out;lib/algs4.jar courseplanner.Main
 */
public final class Main {

    private static final Scanner SCANNER = new Scanner(System.in);

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        java.util.Locale.setDefault(java.util.Locale.ROOT);
        CourseCatalog catalog = DatasetLoader.loadMain();
        System.out.println("Loaded main curriculum: " + catalog.courseCount()
                + " courses, " + catalog.dependencyCount() + " prerequisite relationships.");

        boolean running = true;
        while (running) {
            printMenu(catalog);
            String choice = readLine("Choose an option: ");
            try {
                switch (choice) {
                    case "1":
                        printCourses(catalog);
                        break;
                    case "2":
                        addCourseMenu(catalog);
                        break;
                    case "3":
                        removeCourseMenu(catalog);
                        break;
                    case "4":
                        addPrerequisiteMenu(catalog);
                        break;
                    case "5":
                        removePrerequisiteMenu(catalog);
                        break;
                    case "6":
                        prerequisitesMenu(catalog);
                        break;
                    case "7":
                        System.out.println("\n=== Dependency Relationships (Adjacency List: course -> dependents) ===");
                        System.out.print(catalog.dependencyAdjacencyList());
                        break;
                    case "8":
                        dfsOrderMenu(catalog);
                        break;
                    case "9":
                        kahnOrderMenu(catalog);
                        break;
                    case "10":
                        compareMenu(catalog);
                        break;
                    case "11":
                        cycleMenu(catalog);
                        break;
                    case "12":
                        eligibilityMenu(catalog);
                        break;
                    case "13":
                        catalog = loadDatasetMenu(catalog);
                        break;
                    case "14":
                        System.out.println("\n=== algs4 DepthFirstOrder Traversal ===");
                        System.out.println(catalog.depthFirstOrderSummary());
                        break;
                    case "15":
                        System.out.println("\nRunning test suite...");
                        TestSuite.run();
                        break;
                    case "16":
                        System.out.println("\nRunning performance benchmark...");
                        PerformanceBenchmark.run();
                        break;
                    case "0":
                        running = false;
                        System.out.println("Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid option. Please enter a number from the menu.");
                        break;
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            }
        }
        SCANNER.close();
    }

    private static void printMenu(CourseCatalog catalog) {
        System.out.println("\n========== UNIVERSITY COURSE PLANNER ==========");
        System.out.printf("Dataset: %d courses | %d prerequisites%n",
                catalog.courseCount(), catalog.dependencyCount());
        System.out.println("1.  List all courses");
        System.out.println("2.  Add a course");
        System.out.println("3.  Remove a course");
        System.out.println("4.  Define a prerequisite relationship (prerequisite -> course)");
        System.out.println("5.  Remove a prerequisite relationship");
        System.out.println("6.  Show direct prerequisites of a course");
        System.out.println("7.  Show dependency relationships (adjacency list)");
        System.out.println("8.  Generate valid course order (DFS / algs4 Topological)");
        System.out.println("9.  Generate valid course order (Kahn / independent implementation)");
        System.out.println("10. Compare DFS vs Kahn (validity and execution time)");
        System.out.println("11. Detect circular prerequisites");
        System.out.println("12. Check eligible courses (given completed courses)");
        System.out.println("13. Load a different dataset");
        System.out.println("14. Show DepthFirstOrder traversal summary");
        System.out.println("15. Run test suite");
        System.out.println("16. Run performance benchmark");
        System.out.println("0.  Exit");
        System.out.println("===============================================");
    }

    private static void printCourses(CourseCatalog catalog) {
        System.out.println("\n=== All Courses ===");
        if (catalog.courseCount() == 0) {
            System.out.println("No courses in the catalogue.");
            return;
        }
        for (Course course : catalog.getCourses()) {
            System.out.printf("  %-10s %-32s %d cr%n",
                    course.getCode(), course.getTitle(), course.getCredits());
        }
    }

    private static void addCourseMenu(CourseCatalog catalog) {
        String code = readLine("Course code: ");
        String title = readLine("Course title: ");
        Integer credits = readInt("Credits (1-12): ");
        if (credits == null) {
            System.out.println("Credits must be an integer.");
            return;
        }
        Course course = catalog.addCourse(code, title, credits);
        System.out.println("Course added: " + course);
    }

    private static void removeCourseMenu(CourseCatalog catalog) {
        String code = readLine("Course code to remove: ");
        if (catalog.removeCourse(code)) {
            System.out.println("Course " + Course.normaliseCode(code)
                    + " and its dependent relationships were removed.");
        } else {
            System.out.println("Course not found: " + Course.normaliseCode(code));
        }
    }

    private static void addPrerequisiteMenu(CourseCatalog catalog) {
        String from = readLine("Prerequisite course code: ");
        String to = readLine("Course code that requires it: ");
        CourseCatalog.AddPrerequisiteResult result = catalog.addPrerequisite(from, to);
        System.out.println(result.getMessage());
        if (result.getCycle() != null) {
            System.out.println("Cycle: " + String.join(" -> ", result.getCycle()));
        }
    }

    private static void removePrerequisiteMenu(CourseCatalog catalog) {
        String from = readLine("Prerequisite course code: ");
        String to = readLine("Target course code: ");
        if (catalog.removePrerequisite(from, to)) {
            System.out.println("Removed prerequisite: " + Course.normaliseCode(from)
                    + " -> " + Course.normaliseCode(to));
        } else {
            System.out.println("Prerequisite relationship not found.");
        }
    }

    private static void prerequisitesMenu(CourseCatalog catalog) {
        String code = readLine("Course code: ");
        if (!catalog.hasCourse(code)) {
            System.out.println("Unknown course: " + Course.normaliseCode(code));
            return;
        }
        List<Course> prerequisites = catalog.prerequisitesOf(code);
        System.out.println("\n=== Direct prerequisites of " + Course.normaliseCode(code) + " ===");
        if (prerequisites.isEmpty()) {
            System.out.println("  (none - course can be taken immediately)");
        } else {
            for (Course c : prerequisites) {
                System.out.println("  " + c);
            }
        }
        List<Course> dependents = catalog.dependentsOf(code);
        System.out.println("Courses that require it: "
                + (dependents.isEmpty() ? "(none)" : joinCodes(dependents)));
    }

    private static void dfsOrderMenu(CourseCatalog catalog) {
        long t0 = System.nanoTime();
        List<Course> order = catalog.topologicalOrderDFS();
        long elapsed = System.nanoTime() - t0;
        System.out.println("\n=== Valid Course Order (DFS / algs4 Topological) ===");
        if (order == null) {
            System.out.println("No valid order: circular prerequisites exist.");
            printCycle(catalog.directedCycleNames());
        } else {
            printOrder(order);
            System.out.printf("Valid: %s | Time: %.4f ms%n",
                    catalog.isValidTopologicalOrder(order), elapsed / 1_000_000.0);
        }
    }

    private static void kahnOrderMenu(CourseCatalog catalog) {
        long t0 = System.nanoTime();
        CourseCatalog.KahnResult result = catalog.topologicalOrderKahn();
        long elapsed = System.nanoTime() - t0;
        System.out.println("\n=== Valid Course Order (Kahn - independently implemented) ===");
        if (result.hasCycle()) {
            System.out.println("No valid order: circular prerequisites exist.");
            printCycle(result.getCycle());
        } else {
            printOrder(result.getOrder());
            System.out.printf("Valid: %s | Time: %.4f ms%n",
                    catalog.isValidTopologicalOrder(result.getOrder()), elapsed / 1_000_000.0);
        }
    }

    private static void compareMenu(CourseCatalog catalog) {
        long t0 = System.nanoTime();
        List<Course> dfs = catalog.topologicalOrderDFS();
        long dfsNs = System.nanoTime() - t0;
        t0 = System.nanoTime();
        CourseCatalog.KahnResult kahn = catalog.topologicalOrderKahn();
        long kahnNs = System.nanoTime() - t0;
        t0 = System.nanoTime();
        List<String> dfsCycle = catalog.directedCycleNames();
        long cycleNs = System.nanoTime() - t0;

        System.out.println("\n=== DFS (algs4 Topological) vs Kahn (independent) ===");
        System.out.printf("Courses: %d | Prerequisites: %d%n",
                catalog.courseCount(), catalog.dependencyCount());
        System.out.printf("DFS:  %s | %.5f ms%n",
                dfs == null ? "CYCLE" : "valid=" + catalog.isValidTopologicalOrder(dfs),
                dfsNs / 1_000_000.0);
        System.out.printf("Kahn: %s | %.5f ms%n",
                kahn.hasCycle() ? "CYCLE" : "valid=" + catalog.isValidTopologicalOrder(kahn.getOrder()),
                kahnNs / 1_000_000.0);
        System.out.printf("DirectedCycle check: %.5f ms%n", cycleNs / 1_000_000.0);

        if (dfs == null || kahn.hasCycle()) {
            System.out.println("Circular prerequisites detected:");
            printCycle(dfsCycle != null ? dfsCycle : kahn.getCycle());
        } else {
            boolean same = joinCodes(dfs).equals(joinCodes(kahn.getOrder()));
            System.out.println("Orders identical: " + same + " (both are valid topological orders)");
            System.out.println("DFS order:  " + joinCodes(dfs));
            System.out.println("Kahn order: " + joinCodes(kahn.getOrder()));
            System.out.println("Both algorithms run in O(V + E); see results/performance.csv for timings.");
        }
    }

    private static void cycleMenu(CourseCatalog catalog) {
        System.out.println("\n=== Circular Prerequisite Detection ===");
        List<String> cycle = catalog.directedCycleNames();
        CourseCatalog.KahnResult kahn = catalog.topologicalOrderKahn();
        if (cycle == null && !kahn.hasCycle()) {
            System.out.println("No circular prerequisites found. The curriculum is a DAG.");
            return;
        }
        System.out.println("Cycle found by algs4 DirectedCycle: "
                + (cycle == null ? "none" : String.join(" -> ", cycle)));
        System.out.println("Cycle found by independent Kahn reconstruction: "
                + (kahn.getCycle() == null ? "none" : String.join(" -> ", kahn.getCycle())));
        System.out.println("Remove one of the listed prerequisite relationships to make the curriculum valid.");
    }

    private static void eligibilityMenu(CourseCatalog catalog) {
        String input = readLine("Enter completed course codes (comma-separated, or press Enter for none): ");
        ArrayList<String> completed = new ArrayList<>();
        if (!input.isEmpty()) {
            for (String part : input.split(",")) {
                String code = Course.normaliseCode(part);
                if (!code.isEmpty()) {
                    if (!catalog.hasCourse(code)) {
                        System.out.println("Ignoring unknown course code: " + code);
                    }
                    completed.add(code);
                }
            }
        }
        List<Course> eligible = catalog.eligibleCourses(completed);
        System.out.println("\n=== Courses you are eligible to take ===");
        if (eligible.isEmpty()) {
            System.out.println("  (none)");
        } else {
            for (Course course : eligible) {
                System.out.println("  " + course);
            }
        }
        System.out.println("Total eligible: " + eligible.size());
    }

    private static CourseCatalog loadDatasetMenu(CourseCatalog current) throws IOException {
        System.out.println("\n=== Load Dataset ===");
        System.out.println("m = main curriculum | c = cyclic test dataset | g = generated size | p = custom CSV pair");
        String kind = readLine("Choose dataset type: ").toLowerCase(java.util.Locale.ROOT);
        try {
            switch (kind) {
                case "m":
                    return reload(DatasetLoader.loadMain(), "main curriculum");
                case "c":
                    return reload(DatasetLoader.loadCyclic(), "cyclic test dataset");
                case "g": {
                    Integer size = readInt("Course count (25, 50, 100, 200, 400, 800): ");
                    if (size == null) {
                        System.out.println("Invalid size.");
                        return current;
                    }
                    return reload(DatasetLoader.loadGenerated(size), "generated " + size);
                }
                case "p": {
                    Path courses = Paths.get(readLine("Path to courses CSV: "));
                    Path prereqs = Paths.get(readLine("Path to prerequisites CSV: "));
                    return reload(DatasetLoader.load(courses, prereqs), "custom dataset");
                }
                default:
                    System.out.println("Unknown dataset type.");
                    return current;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error loading dataset: " + e.getMessage());
            return current;
        }
    }

    private static CourseCatalog reload(CourseCatalog catalog, String label) {
        System.out.println("Loaded " + label + ": " + catalog.courseCount()
                + " courses, " + catalog.dependencyCount() + " prerequisites.");
        return catalog;
    }

    private static void printOrder(List<Course> order) {
        int position = 1;
        for (Course course : order) {
            System.out.printf("  %2d. %s%n", position++, course.getCode());
        }
    }

    private static void printCycle(List<String> cycle) {
        if (cycle == null || cycle.isEmpty()) {
            System.out.println("  (no cycle reported)");
        } else {
            System.out.println("  " + String.join(" -> ", cycle));
        }
    }

    private static String joinCodes(List<Course> courses) {
        ArrayList<String> codes = new ArrayList<>();
        for (Course c : courses) {
            codes.add(c.getCode());
        }
        return String.join(", ", codes);
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return SCANNER.hasNextLine() ? SCANNER.nextLine().trim() : "";
    }

    private static Integer readInt(String prompt) {
        String input = readLine(prompt);
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
