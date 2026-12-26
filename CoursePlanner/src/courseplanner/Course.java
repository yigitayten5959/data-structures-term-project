package courseplanner;

import java.util.Objects;

/**
 * Immutable model of a university course.
 *
 * The course code is the natural key: it is used in the algs4 hash symbol table
 * and in all CSV datasets. Codes are normalised to upper case so that "cs101" and
 * "CS101" always refer to the same course.
 */
public final class Course implements Comparable<Course> {

    private final String code;
    private final String title;
    private final int credits;

    public Course(String code, String title, int credits) {
        String normalisedCode = normaliseCode(code);
        if (normalisedCode.isEmpty()) {
            throw new IllegalArgumentException("Course code cannot be empty.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Course title cannot be empty.");
        }
        if (credits < 1 || credits > 12) {
            throw new IllegalArgumentException("Credits must be between 1 and 12.");
        }
        this.code = normalisedCode;
        this.title = title.trim();
        this.credits = credits;
    }

    /** Normalises a course code for case-insensitive lookup. Returns "" for null/blank input. */
    public static String normaliseCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public int getCredits() {
        return credits;
    }

    @Override
    public int compareTo(Course other) {
        return this.code.compareTo(other.code);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Course)) {
            return false;
        }
        return code.equals(((Course) other).code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    @Override
    public String toString() {
        return code + " - " + title + " (" + credits + " cr)";
    }
}
