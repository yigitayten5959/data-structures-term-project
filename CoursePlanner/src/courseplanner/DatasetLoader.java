package courseplanner;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Convenience methods for loading the bundled CSV datasets. */
public final class DatasetLoader {

    public static final Path MAIN_COURSES = Paths.get("data", "courses.csv");
    public static final Path MAIN_PREREQUISITES = Paths.get("data", "prerequisites.csv");
    public static final Path GENERATED_DIR = Paths.get("data", "generated");
    public static final Path CYCLIC_COURSES = Paths.get("data", "cyclic_courses.csv");
    public static final Path CYCLIC_PREREQUISITES = Paths.get("data", "cyclic_prerequisites.csv");

    private DatasetLoader() {
    }

    public static CourseCatalog load(Path coursesFile, Path prerequisitesFile) throws IOException {
        CourseCatalog catalog = new CourseCatalog();
        catalog.loadFromCsv(coursesFile, prerequisitesFile);
        return catalog;
    }

    public static CourseCatalog loadMain() throws IOException {
        return load(MAIN_COURSES, MAIN_PREREQUISITES);
    }

    public static CourseCatalog loadCyclic() throws IOException {
        return load(CYCLIC_COURSES, CYCLIC_PREREQUISITES);
    }

    public static Path generatedCourses(int size) {
        return GENERATED_DIR.resolve("courses_" + size + ".csv");
    }

    public static Path generatedPrerequisites(int size) {
        return GENERATED_DIR.resolve("prerequisites_" + size + ".csv");
    }

    public static CourseCatalog loadGenerated(int size) throws IOException {
        return load(generatedCourses(size), generatedPrerequisites(size));
    }
}
