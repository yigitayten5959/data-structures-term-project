package courseplanner;

import edu.princeton.cs.algs4.DepthFirstOrder;
import edu.princeton.cs.algs4.Digraph;
import edu.princeton.cs.algs4.DirectedCycle;
import edu.princeton.cs.algs4.Queue;
import edu.princeton.cs.algs4.SeparateChainingHashST;
import edu.princeton.cs.algs4.Topological;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Central domain class of the University Course Planner.
 *
 * A directed edge u -> v means "u is a direct prerequisite of v", therefore a
 * topological order of the Digraph is a valid order in which to complete courses.
 *
 * algs4 library classes used here:
 *   Digraph, SeparateChainingHashST, Topological, DepthFirstOrder, DirectedCycle, Queue
 *
 * Independently implemented core algorithm:
 *   {@link #topologicalOrderKahn()} - queue-based (Kahn) topological sorting with
 *   independent cycle reconstruction from the remaining in-degrees.
 *
 * Because algs4 Digraph has no removeEdge/removeVertex method, all courses and
 * dependencies are kept in plain lists and the Digraph is rebuilt after edits.
 */
public class CourseCatalog {

    /** Directed prerequisite relation: from -> to ("from must be completed before to"). */
    public static final class Dependency {
        private final String from;
        private final String to;

        public Dependency(String from, String to) {
            this.from = Course.normaliseCode(from);
            this.to = Course.normaliseCode(to);
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Dependency)) {
                return false;
            }
            Dependency d = (Dependency) other;
            return from.equals(d.from) && to.equals(d.to);
        }

        @Override
        public int hashCode() {
            return Objects.hash(from, to);
        }

        @Override
        public String toString() {
            return from + " -> " + to;
        }
    }

    /** Result of the independently implemented Kahn algorithm. */
    public static final class KahnResult {
        private final List<Course> order;
        private final List<String> cycle;

        public KahnResult(List<Course> order, List<String> cycle) {
            this.order = Collections.unmodifiableList(new ArrayList<>(order));
            this.cycle = cycle == null ? null : Collections.unmodifiableList(new ArrayList<>(cycle));
        }

        public List<Course> getOrder() {
            return order;
        }

        /** Null / empty when acyclic; otherwise the course codes around a directed cycle. */
        public List<String> getCycle() {
            return cycle;
        }

        public boolean hasCycle() {
            return cycle != null && !cycle.isEmpty();
        }
    }

    /** Outcome of adding a prerequisite, including a warning when a cycle is created. */
    public static final class AddPrerequisiteResult {
        private final boolean added;
        private final String message;
        private final List<String> cycle;

        public AddPrerequisiteResult(boolean added, String message, List<String> cycle) {
            this.added = added;
            this.message = message;
            this.cycle = cycle;
        }

        public boolean isAdded() {
            return added;
        }

        public String getMessage() {
            return message;
        }

        public List<String> getCycle() {
            return cycle;
        }
    }

    private final ArrayList<Course> courses = new ArrayList<>();
    private final ArrayList<Dependency> dependencies = new ArrayList<>();
    private SeparateChainingHashST<String, Integer> codeToIndex = new SeparateChainingHashST<>();
    private String[] indexToCode = new String[0];
    private Digraph digraph = new Digraph(0);

    // ---------------------------------------------------------------------
    // Basic queries
    // ---------------------------------------------------------------------

    public int courseCount() {
        return courses.size();
    }

    public int dependencyCount() {
        return dependencies.size();
    }

    public Digraph getDigraph() {
        return digraph;
    }

    public List<Course> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    public List<Dependency> getDependencies() {
        return Collections.unmodifiableList(dependencies);
    }

    public boolean hasCourse(String code) {
        return codeToIndex.contains(Course.normaliseCode(code));
    }

    public int indexOf(String code) {
        Integer index = codeToIndex.get(Course.normaliseCode(code));
        return index == null ? -1 : index;
    }

    public Course getCourse(String code) {
        int index = indexOf(code);
        return index < 0 ? null : courses.get(index);
    }

    public String codeAt(int vertex) {
        return indexToCode[vertex];
    }

    // ---------------------------------------------------------------------
    // Editing: courses and prerequisite relationships
    // ---------------------------------------------------------------------

    public Course addCourse(String code, String title, int credits) {
        String key = Course.normaliseCode(code);
        if (key.isEmpty()) {
            throw new IllegalArgumentException("Course code cannot be empty.");
        }
        if (hasCourse(key)) {
            throw new IllegalArgumentException("Duplicate course code: " + key);
        }
        Course course = new Course(key, title, credits);
        courses.add(course);
        rebuild();
        return course;
    }

    /** Removes a course and every prerequisite relation that mentions it. */
    public boolean removeCourse(String code) {
        String key = Course.normaliseCode(code);
        int index = indexOf(key);
        if (index < 0) {
            return false;
        }
        courses.remove(index);
        dependencies.removeIf(d -> d.getFrom().equals(key) || d.getTo().equals(key));
        rebuild();
        return true;
    }

    /**
     * Adds a prerequisite edge from -> to. Cycles are NOT rejected immediately:
     * they are detected and reported so that the cycle-detection requirement can
     * be demonstrated on a live catalogue.
     */
    public AddPrerequisiteResult addPrerequisite(String fromCode, String toCode) {
        String from = Course.normaliseCode(fromCode);
        String to = Course.normaliseCode(toCode);
        if (!hasCourse(from)) {
            return new AddPrerequisiteResult(false, "Unknown prerequisite course: " + from, null);
        }
        if (!hasCourse(to)) {
            return new AddPrerequisiteResult(false, "Unknown target course: " + to, null);
        }
        if (from.equals(to)) {
            return new AddPrerequisiteResult(false, "A course cannot be a prerequisite of itself: " + from, null);
        }
        Dependency dependency = new Dependency(from, to);
        if (dependencies.contains(dependency)) {
            return new AddPrerequisiteResult(false, "Duplicate prerequisite: " + dependency, null);
        }
        dependencies.add(dependency);
        rebuild();
        List<String> cycle = directedCycleNames();
        if (cycle != null) {
            return new AddPrerequisiteResult(true,
                    "Added " + dependency + " (WARNING: circular prerequisite detected)", cycle);
        }
        return new AddPrerequisiteResult(true, "Added prerequisite: " + dependency, null);
    }

    public boolean removePrerequisite(String fromCode, String toCode) {
        Dependency d = new Dependency(fromCode, toCode);
        boolean removed = dependencies.remove(d);
        if (removed) {
            rebuild();
        }
        return removed;
    }

    public void clear() {
        courses.clear();
        dependencies.clear();
        rebuild();
    }

    /** Rebuilds the symbol table, index mapping and algs4 Digraph from the lists. */
    private void rebuild() {
        codeToIndex = new SeparateChainingHashST<>();
        indexToCode = new String[courses.size()];
        for (int i = 0; i < courses.size(); i++) {
            String code = courses.get(i).getCode();
            indexToCode[i] = code;
            codeToIndex.put(code, i);
        }
        digraph = new Digraph(courses.size());
        for (Dependency d : dependencies) {
            Integer from = codeToIndex.get(d.getFrom());
            Integer to = codeToIndex.get(d.getTo());
            if (from == null || to == null) {
                throw new IllegalStateException("Dependency references missing course: " + d);
            }
            digraph.addEdge(from, to);
        }
    }

    // ---------------------------------------------------------------------
    // Relationship queries
    // ---------------------------------------------------------------------

    /** Direct prerequisites (incoming edges) of a course, in catalogue order. */
    public List<Course> prerequisitesOf(String code) {
        String key = Course.normaliseCode(code);
        if (!hasCourse(key)) {
            throw new IllegalArgumentException("Unknown course: " + key);
        }
        ArrayList<Course> result = new ArrayList<>();
        for (Dependency d : dependencies) {
            if (d.getTo().equals(key)) {
                result.add(getCourse(d.getFrom()));
            }
        }
        result.sort(null);
        return result;
    }

    /** Direct dependents (outgoing edges) of a course. */
    public List<Course> dependentsOf(String code) {
        String key = Course.normaliseCode(code);
        if (!hasCourse(key)) {
            throw new IllegalArgumentException("Unknown course: " + key);
        }
        ArrayList<Course> result = new ArrayList<>();
        for (Dependency d : dependencies) {
            if (d.getFrom().equals(key)) {
                result.add(getCourse(d.getTo()));
            }
        }
        result.sort(null);
        return result;
    }

    /** Dependency relationships as an adjacency list of outgoing edges. */
    public String dependencyAdjacencyList() {
        StringBuilder sb = new StringBuilder();
        for (int v = 0; v < courses.size(); v++) {
            sb.append(String.format("%-10s -> ", indexToCode[v]));
            boolean first = true;
            for (int w : digraph.adj(v)) {
                if (!first) {
                    sb.append(", ");
                }
                sb.append(indexToCode[w]);
                first = false;
            }
            if (first) {
                sb.append("(none)");
            }
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }

    /** Returns courses not yet completed whose direct prerequisites are all completed. */
    public List<Course> eligibleCourses(Collection<String> completedCodes) {
        Set<String> completed = new HashSet<>();
        for (String code : completedCodes) {
            String key = Course.normaliseCode(code);
            if (hasCourse(key)) {
                completed.add(key);
            }
        }
        ArrayList<Course> eligible = new ArrayList<>();
        for (Course course : courses) {
            if (completed.contains(course.getCode())) {
                continue;
            }
            boolean ready = true;
            for (Dependency d : dependencies) {
                if (d.getTo().equals(course.getCode()) && !completed.contains(d.getFrom())) {
                    ready = false;
                    break;
                }
            }
            if (ready) {
                eligible.add(course);
            }
        }
        return eligible;
    }

    // ---------------------------------------------------------------------
    // Algorithms (algs4) and independently implemented Kahn algorithm
    // ---------------------------------------------------------------------

    /**
     * DFS-based topological sorting using algs4 Topological (which returns the
     * reverse postorder computed by algs4 DepthFirstOrder).
     * Returns null when the prerequisite graph contains a directed cycle.
     */
    public List<Course> topologicalOrderDFS() {
        if (new DirectedCycle(digraph).hasCycle()) {
            return null;
        }
        Topological topological = new Topological(digraph);
        ArrayList<Course> order = new ArrayList<>();
        for (int v : topological.order()) {
            order.add(courses.get(v));
        }
        return order;
    }

    /** Exposes algs4 DepthFirstOrder traversal orders for analysis and display. */
    public String depthFirstOrderSummary() {
        DepthFirstOrder dfo = new DepthFirstOrder(digraph);
        return "preorder:        " + codes(dfo.pre())
                + System.lineSeparator()
                + "postorder:       " + codes(dfo.post())
                + System.lineSeparator()
                + "reverse postorder: " + codes(dfo.reversePost());
    }

    /**
     * Independently implemented queue-based topological sorting (Kahn's algorithm),
     * written from scratch rather than calling algs4 Topological / TopologicalX.
     *
     * Steps:
     *   1. Compute the in-degree of every vertex by scanning the adjacency lists.
     *   2. Enqueue all vertices with in-degree 0.
     *   3. Remove a zero in-degree vertex, append it to the order, and decrement
     *      the in-degree of each neighbour; enqueue neighbours reaching 0.
     *   4. If fewer than V vertices were removed, the remaining vertices contain
     *      a directed cycle; extract and name that cycle with a private DFS.
     *
     * Time O(V + E), space O(V).
     */
    public KahnResult topologicalOrderKahn() {
        int vertices = courses.size();
        int[] indegree = new int[vertices];
        for (int v = 0; v < vertices; v++) {
            for (int w : digraph.adj(v)) {
                indegree[w]++;
            }
        }

        Queue<Integer> queue = new Queue<>();
        for (int v = 0; v < vertices; v++) {
            if (indegree[v] == 0) {
                queue.enqueue(v);
            }
        }

        ArrayList<Course> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            int v = queue.dequeue();
            order.add(courses.get(v));
            for (int w : digraph.adj(v)) {
                indegree[w]--;
                if (indegree[w] == 0) {
                    queue.enqueue(w);
                }
            }
        }

        List<String> cycle = null;
        if (order.size() != vertices) {
            cycle = findCycleAmongRemaining(indegree);
        }
        return new KahnResult(order, cycle);
    }

    /**
     * Independent cycle reconstruction on the subgraph induced by vertices that
     * Kahn's algorithm could not remove (indegree > 0).
     */
    private List<String> findCycleAmongRemaining(int[] indegree) {
        int vertices = indegree.length;
        boolean[] marked = new boolean[vertices];
        boolean[] onStack = new boolean[vertices];
        int[] parent = new int[vertices];
        Arrays.fill(parent, -1);
        for (int start = 0; start < vertices; start++) {
            if (indegree[start] > 0 && !marked[start]) {
                List<String> cycle = dfsForCycle(start, indegree, marked, onStack, parent);
                if (cycle != null) {
                    return cycle;
                }
            }
        }
        return null;
    }

    private List<String> dfsForCycle(int v, int[] indegree, boolean[] marked,
                                     boolean[] onStack, int[] parent) {
        marked[v] = true;
        onStack[v] = true;
        for (int w : digraph.adj(v)) {
            if (indegree[w] <= 0) {
                continue;
            }
            if (!marked[w]) {
                parent[w] = v;
                List<String> found = dfsForCycle(w, indegree, marked, onStack, parent);
                if (found != null) {
                    return found;
                }
            } else if (onStack[w]) {
                ArrayList<Integer> cycle = new ArrayList<>();
                int x = v;
                while (x != w && x != -1) {
                    cycle.add(x);
                    x = parent[x];
                }
                cycle.add(w);
                Collections.reverse(cycle);
                ArrayList<String> named = new ArrayList<>();
                for (int vertex : cycle) {
                    named.add(indexToCode[vertex]);
                }
                named.add(indexToCode[w]);
                return named;
            }
        }
        onStack[v] = false;
        return null;
    }

    /** Cycle detection using algs4 DirectedCycle; returns null when acyclic. */
    public List<String> directedCycleNames() {
        DirectedCycle detector = new DirectedCycle(digraph);
        if (!detector.hasCycle()) {
            return null;
        }
        // algs4 DirectedCycle.cycle() iterates in cycle-edge order and repeats
        // the starting vertex at the end.
        Iterable<Integer> cycle = detector.cycle();
        ArrayList<String> named = new ArrayList<>();
        for (int vertex : cycle) {
            named.add(indexToCode[vertex]);
        }
        return named;
    }

    /** Verifies that an order contains every course exactly once and respects all edges. */
    public boolean isValidTopologicalOrder(List<Course> order) {
        if (order == null || order.size() != courses.size()) {
            return false;
        }
        SeparateChainingHashST<String, Integer> position = new SeparateChainingHashST<>();
        for (int i = 0; i < order.size(); i++) {
            Course c = order.get(i);
            if (c == null || !hasCourse(c.getCode()) || position.contains(c.getCode())) {
                return false;
            }
            position.put(c.getCode(), i);
        }
        for (Dependency d : dependencies) {
            if (position.get(d.getFrom()) >= position.get(d.getTo())) {
                return false;
            }
        }
        return true;
    }

    private List<String> codes(Iterable<Integer> vertices) {
        ArrayList<String> result = new ArrayList<>();
        for (int v : vertices) {
            result.add(indexToCode[v]);
        }
        return result;
    }

    // ---------------------------------------------------------------------
    // CSV persistence
    // ---------------------------------------------------------------------

    /** Loads courses (code,title,credits) and prerequisites (prerequisite,course). */
    public void loadFromCsv(Path coursesFile, Path prerequisitesFile) throws IOException {
        ArrayList<Course> loadedCourses = new ArrayList<>();
        ArrayList<Dependency> loadedDependencies = new ArrayList<>();
        Set<String> known = new HashSet<>();

        int lineNumber = 0;
        for (String line : Files.readAllLines(coursesFile, StandardCharsets.UTF_8)) {
            lineNumber++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("code,")) {
                continue; // header
            }
            String[] fields = trimmed.split(",", -1);
            if (fields.length != 3) {
                throw new IllegalArgumentException(coursesFile + ":" + lineNumber
                        + " expected 3 columns (code,title,credits), got: " + trimmed);
            }
            Course course = new Course(fields[0], fields[1], Integer.parseInt(fields[2].trim()));
            if (!known.add(course.getCode())) {
                throw new IllegalArgumentException(coursesFile + ":" + lineNumber
                        + " duplicate course code: " + course.getCode());
            }
            loadedCourses.add(course);
        }

        lineNumber = 0;
        for (String line : Files.readAllLines(prerequisitesFile, StandardCharsets.UTF_8)) {
            lineNumber++;
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (trimmed.toLowerCase(java.util.Locale.ROOT).startsWith("prerequisite,")) {
                continue; // header
            }
            String[] fields = trimmed.split(",", -1);
            if (fields.length != 2) {
                throw new IllegalArgumentException(prerequisitesFile + ":" + lineNumber
                        + " expected 2 columns (prerequisite,course), got: " + trimmed);
            }
            String from = Course.normaliseCode(fields[0]);
            String to = Course.normaliseCode(fields[1]);
            if (!known.contains(from) || !known.contains(to)) {
                throw new IllegalArgumentException(prerequisitesFile + ":" + lineNumber
                        + " unknown course in dependency " + from + " -> " + to);
            }
            Dependency d = new Dependency(from, to);
            if (!loadedDependencies.add(d)) {
                throw new IllegalArgumentException(prerequisitesFile + ":" + lineNumber
                        + " duplicate dependency: " + d);
            }
        }

        clear();
        courses.addAll(loadedCourses);
        dependencies.addAll(loadedDependencies);
        rebuild();
    }
}
