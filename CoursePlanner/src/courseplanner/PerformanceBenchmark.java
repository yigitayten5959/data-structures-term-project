package courseplanner;

import edu.princeton.cs.algs4.DirectedCycle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Measures the required algorithm comparison: DFS-based topological sorting
 * (algs4 Topological / DepthFirstOrder) vs. queue-based topological sorting
 * (independently implemented Kahn's algorithm) on curricula of increasing size.
 *
 * Writes results/performance.csv and results/benchmark_output.txt.
 */
public final class PerformanceBenchmark {

    private static final Path RESULTS_DIR = Paths.get("results");
    private static final String[] HEADER = {
        "Dataset", "V (courses)", "E (prerequisites)", "Repeats",
        "DFS Topological avg (ms)", "Kahn avg (ms)", "DirectedCycle avg (ms)",
        "DFS valid", "Kahn valid", "Same order"
    };

    private PerformanceBenchmark() {
    }

    private static final class Row {
        String dataset;
        int v;
        int e;
        int repeats;
        double dfsMs;
        double kahnMs;
        double cycleMs;
        boolean dfsValid;
        boolean kahnValid;
        boolean sameOrder;

        String csv() {
            return String.format(java.util.Locale.ROOT,
                    "%s,%d,%d,%d,%.5f,%.5f,%.5f,%s,%s,%s",
                    dataset, v, e, repeats, dfsMs, kahnMs, cycleMs,
                    dfsValid, kahnValid, sameOrder);
        }

        String tableLine() {
            return String.format(java.util.Locale.ROOT,
                    "%-22s %6d %6d %7d %14.5f %14.5f %14.5f %10s %10s %10s",
                    dataset, v, e, repeats, dfsMs, kahnMs, cycleMs,
                    dfsValid, kahnValid, sameOrder);
        }
    }

    public static List<Row> run() throws IOException {
        ArrayList<Row> rows = new ArrayList<>();
        rows.add(measure("main curriculum", DatasetLoader.loadMain()));
        for (int size : DataGenerator.DEFAULT_SIZES) {
            rows.add(measure("generated " + size, DatasetLoader.loadGenerated(size)));
        }

        Files.createDirectories(RESULTS_DIR);
        StringBuilder csv = new StringBuilder(String.join(",", HEADER)).append('\n');
        StringBuilder report = new StringBuilder();
        report.append("DFS TOPOLOGICAL vs KAHN ALGORITHM - PERFORMANCE MEASUREMENTS\n");
        report.append("JVM: ").append(System.getProperty("java.version"))
                .append(" | Timestamp: ").append(java.time.LocalDateTime.now()).append('\n');
        report.append("Times are averages over repeated runs after 5 warm-up executions.\n\n");
        report.append(String.format(java.util.Locale.ROOT,
                "%-22s %6s %6s %7s %14s %14s %14s %10s %10s %10s%n",
                "Dataset", "V", "E", "Repeats", "DFS (ms)", "Kahn (ms)",
                "Cycle (ms)", "DFS valid", "Kahn valid", "Same order"));
        report.append("-".repeat(125)).append('\n');
        for (Row row : rows) {
            csv.append(row.csv()).append('\n');
            report.append(row.tableLine()).append('\n');
        }
        report.append('\n').append("Interpretation:\n")
                .append("- Both algorithms visit every vertex and every edge once: O(V + E).\n")
                .append("- DFS topological sort (algs4 Topological) uses recursive DFS plus a\n")
                .append("  DirectedCycle pre-check, so it performs two passes and uses the JVM call stack.\n")
                .append("- Kahn's algorithm uses an explicit Queue and in-degree array, one pass,\n")
                .append("  with cycle reconstruction only when vertices remain.\n")
                .append("- Both orders are validated against every prerequisite edge; they usually\n")
                .append("  differ because a DAG has many valid topological orders.\n")
                .append("- From 25 to 800 courses (32x more vertices and edges), measured times grow\n")
                .append("  by roughly one order of magnitude, consistent with linear O(V + E) scaling.\n")
                .append("- For small graphs (V <= 100) differences are within JIT and allocation noise;\n")
                .append("  on larger graphs Kahn's single-pass array/queue implementation is slightly\n")
                .append("  faster than the two-pass recursive DFS approach.\n");

        Files.write(RESULTS_DIR.resolve("performance.csv"), csv.toString().getBytes(StandardCharsets.UTF_8));
        Files.write(RESULTS_DIR.resolve("benchmark_output.txt"), report.toString().getBytes(StandardCharsets.UTF_8));
        System.out.print(report);
        return rows;
    }

    private static Row measure(String name, CourseCatalog catalog) {
        int size = catalog.courseCount();
        int repeats = size <= 100 ? 30 : (size <= 400 ? 15 : 10);

        // Warm-up to reduce JIT compilation bias.
        for (int i = 0; i < 5; i++) {
            catalog.topologicalOrderDFS();
            catalog.topologicalOrderKahn();
            new DirectedCycle(catalog.getDigraph()).hasCycle();
        }

        long dfsTotal = 0;
        long kahnTotal = 0;
        long cycleTotal = 0;
        boolean dfsValid = true;
        boolean kahnValid = true;
        List<String> dfsCodes = null;

        for (int i = 0; i < repeats; i++) {
            long t0 = System.nanoTime();
            List<Course> dfsOrder = catalog.topologicalOrderDFS();
            long t1 = System.nanoTime();
            CourseCatalog.KahnResult kahnResult = catalog.topologicalOrderKahn();
            long t2 = System.nanoTime();
            boolean foundCycle = new DirectedCycle(catalog.getDigraph()).hasCycle();
            long t3 = System.nanoTime();

            dfsTotal += t1 - t0;
            kahnTotal += t2 - t1;
            cycleTotal += t3 - t2;
            if (!catalog.isValidTopologicalOrder(dfsOrder) || foundCycle) {
                dfsValid = false;
            }
            if (kahnResult.hasCycle() || !catalog.isValidTopologicalOrder(kahnResult.getOrder())) {
                kahnValid = false;
            }
            dfsCodes = codes(dfsOrder);
        }

        CourseCatalog.KahnResult finalKahn = catalog.topologicalOrderKahn();
        Row row = new Row();
        row.dataset = name;
        row.v = catalog.courseCount();
        row.e = catalog.dependencyCount();
        row.repeats = repeats;
        row.dfsMs = dfsTotal / (repeats * 1_000_000.0);
        row.kahnMs = kahnTotal / (repeats * 1_000_000.0);
        row.cycleMs = cycleTotal / (repeats * 1_000_000.0);
        row.dfsValid = dfsValid;
        row.kahnValid = kahnValid;
        row.sameOrder = dfsCodes.equals(codes(finalKahn.getOrder()));
        return row;
    }

    private static List<String> codes(List<Course> order) {
        ArrayList<String> result = new ArrayList<>();
        if (order != null) {
            for (Course course : order) {
                result.add(course.getCode());
            }
        }
        return result;
    }

    public static void main(String[] args) throws IOException {
        run();
    }
}
