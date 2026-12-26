package courseplanner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Deterministic generator for curricula of increasing size used in testing and
 * performance measurement. Every generated dependency goes from a lower-indexed
 * course to a higher-indexed course, so the generated graph is guaranteed acyclic
 * (a DAG). The generated data is included in data/generated/ and this generator
 * is part of the submission as required by the assignment brief.
 */
public final class DataGenerator {

    /** Default dataset sizes (number of courses). */
    public static final int[] DEFAULT_SIZES = {25, 50, 100, 200, 400, 800};
    private static final double EDGES_PER_VERTEX = 1.8;
    private static final long DEFAULT_SEED = 20261227L;

    private static final String[] TITLES = {
        "Programming Fundamentals", "Discrete Mathematics", "Data Structures", "Linear Algebra",
        "Computer Organization", "Algorithms", "Operating Systems", "Database Systems",
        "Computer Networks", "Software Engineering", "Digital Logic", "Calculus",
        "Probability and Statistics", "Theory of Computation", "Web Technologies",
        "Human-Computer Interaction", "Artificial Intelligence", "Machine Learning",
        "Distributed Systems", "Computer Security", "Compiler Design", "Data Mining",
        "Cloud Computing", "Computer Graphics", "Embedded Systems", "Operating Systems Lab",
        "Algorithms Lab", "Network Administration", "Software Testing", "Systems Programming",
        "Information Retrieval", "Natural Language Processing", "Robotics", "Virtual Reality",
        "Cryptography", "Bioinformatics", "Parallel Computing", "Mobile Development",
        "Game Development", "Big Data Analytics", "Computer Vision", "Quantum Computing",
        "Database Administration", "Signal Processing", "Software Architecture",
        "Project Management", "Ethics in Computing", "Digital Electronics", "Microprocessors"
    };

    private DataGenerator() {
    }

    /** In-memory representation of one generated curriculum. */
    public static final class GeneratedCurriculum {
        private final int courseCount;
        private final ArrayList<String[]> courseRows;   // code, title, credits
        private final ArrayList<String[]> dependencyRows; // prerequisite, course

        public GeneratedCurriculum(int courseCount, ArrayList<String[]> courseRows,
                                   ArrayList<String[]> dependencyRows) {
            this.courseCount = courseCount;
            this.courseRows = courseRows;
            this.dependencyRows = dependencyRows;
        }

        public int getCourseCount() {
            return courseCount;
        }

        public int getDependencyCount() {
            return dependencyRows.size();
        }

        public ArrayList<String[]> getCourseRows() {
            return courseRows;
        }

        public ArrayList<String[]> getDependencyRows() {
            return dependencyRows;
        }
    }

    /**
     * Generates an acyclic curriculum with n courses and approximately
     * max(40, 1.8 * n) prerequisite relationships.
     */
    public static GeneratedCurriculum generate(int courseCount, long seed) {
        if (courseCount < 2) {
            throw new IllegalArgumentException("Course count must be at least 2.");
        }
        Random random = new Random(seed);
        ArrayList<String[]> courseRows = new ArrayList<>();
        String[] codes = new String[courseCount];
        for (int i = 0; i < courseCount; i++) {
            codes[i] = String.format(Locale.ROOT, "CRS%04d", i + 1);
            String title = TITLES[i % TITLES.length];
            if (i >= TITLES.length) {
                title += " " + (i / TITLES.length + 1);
            }
            int credits = 3 + (i % 2);
            courseRows.add(new String[]{codes[i], title, String.valueOf(credits)});
        }

        int maxPossibleEdges = courseCount * (courseCount - 1) / 2;
        int targetEdges = Math.min(maxPossibleEdges, Math.max(40, (int) Math.round(EDGES_PER_VERTEX * courseCount)));
        ArrayList<String[]> dependencyRows = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        int attempts = 0;
        int maxAttempts = targetEdges * 30;
        while (dependencyRows.size() < targetEdges && attempts < maxAttempts) {
            attempts++;
            int from = random.nextInt(courseCount - 1);
            int to = from + 1 + random.nextInt(courseCount - 1 - from);
            long key = ((long) from << 32) | to;
            if (seen.add(key)) {
                dependencyRows.add(new String[]{codes[from], codes[to]});
            }
        }
        return new GeneratedCurriculum(courseCount, courseRows, dependencyRows);
    }

    public static void writeCurriculum(GeneratedCurriculum data, Path coursesFile,
                                       Path prerequisitesFile) throws IOException {
        Files.createDirectories(coursesFile.toAbsolutePath().getParent());
        Files.createDirectories(prerequisitesFile.toAbsolutePath().getParent());
        StringBuilder courses = new StringBuilder("# Generated acyclic curriculum ("
                + data.getCourseCount() + " courses, seed " + DEFAULT_SEED + ")\n");
        courses.append("code,title,credits\n");
        for (String[] row : data.getCourseRows()) {
            courses.append(row[0]).append(',').append(row[1]).append(',').append(row[2]).append('\n');
        }
        StringBuilder prereqs = new StringBuilder("# Generated prerequisites ("
                + data.getDependencyCount() + " relationships; DAG)\n");
        prereqs.append("prerequisite,course\n");
        for (String[] row : data.getDependencyRows()) {
            prereqs.append(row[0]).append(',').append(row[1]).append('\n');
        }
        Files.write(coursesFile, courses.toString().getBytes(StandardCharsets.UTF_8));
        Files.write(prerequisitesFile, prereqs.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Writes a deliberately cyclic curriculum used by the cycle-detection tests. */
    public static void writeCyclicCurriculum(Path directory) throws IOException {
        Files.createDirectories(directory);
        String courses = "# Cyclic test curriculum (8 courses)\n"
                + "code,title,credits\n"
                + "CYC101,Systems Thinking,3\n"
                + "CYC102,Foundations of Computing,4\n"
                + "CYC103,Applied Logic,3\n"
                + "CYC104,Advanced Systems,4\n"
                + "CYC105,Integration Methods,3\n"
                + "CYC106,Validation and Verification,3\n"
                + "CYC107,Independent Study,3\n"
                + "CYC108,Final Synthesis,4\n";
        String prereqs = "# Cyclic test prerequisites: CYC101 -> CYC102 -> CYC103 -> CYC101 is a cycle\n"
                + "prerequisite,course\n"
                + "CYC101,CYC102\n"
                + "CYC102,CYC103\n"
                + "CYC103,CYC101\n"
                + "CYC103,CYC104\n"
                + "CYC104,CYC105\n"
                + "CYC105,CYC106\n"
                + "CYC107,CYC108\n"
                + "CYC106,CYC108\n";
        Files.write(directory.resolve("cyclic_courses.csv"), courses.getBytes(StandardCharsets.UTF_8));
        Files.write(directory.resolve("cyclic_prerequisites.csv"), prereqs.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Usage: java -cp out:lib/algs4.jar courseplanner.DataGenerator [outputDir] [sizes]
     * Default outputDir = data/generated, sizes = 25,50,100,200,400,800.
     */
    public static void main(String[] args) throws IOException {
        Path outputDir = args.length >= 1 ? Paths.get(args[0]) : Paths.get("data", "generated");
        int[] sizes = DEFAULT_SIZES;
        if (args.length >= 2) {
            String[] parts = args[1].split(",");
            sizes = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                sizes[i] = Integer.parseInt(parts[i].trim());
            }
        }
        for (int size : sizes) {
            GeneratedCurriculum data = generate(size, DEFAULT_SEED + size);
            Path courseFile = outputDir.resolve("courses_" + size + ".csv");
            Path prereqFile = outputDir.resolve("prerequisites_" + size + ".csv");
            writeCurriculum(data, courseFile, prereqFile);
            System.out.printf("Generated %d courses / %d prerequisites -> %s, %s%n",
                    data.getCourseCount(), data.getDependencyCount(), courseFile, prereqFile);
        }
        Path cyclicDir = outputDir.getParent() == null ? outputDir : outputDir.getParent();
        writeCyclicCurriculum(cyclicDir);
        System.out.println("Generated cyclic dataset (cyclic_courses.csv, cyclic_prerequisites.csv) in "
                + cyclicDir);
    }
}
