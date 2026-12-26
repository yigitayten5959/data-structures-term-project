# Technical Report — University Course Planner

**Data Structures | Individual Term Project (Project 4) | Academic Year 2026/2027**  
**Student:** Yiğit Ayten (Student ID: 1008539)  
**Instructor:** Asst. Prof. Dr. Afan Hasan  
**Teaching Assistants:** Lorik Limani (PhD Student), Viktorija Angelovska (MSc Student)  
**Programming language:** Java 21 | **Required library:** Princeton Algorithms, 4th Edition (`algs4.jar`)  
**GitHub repository:** `https://github.com/<YOUR_USERNAME>/<YOUR_REPOSITORY>` *(replace before submission)*  
**Deadline:** 27 December 2026, 23:59

---

## 1. Introduction and Project Objectives

University curricula consist of courses connected by prerequisite rules: a course can only be taken after its prerequisites have been completed. These rules naturally form a **directed graph** where vertices are courses and an edge `u -> v` means "u must be completed before v". Planning a valid study order is therefore a **topological sorting** problem, while detecting impossible curricula (circular prerequisites) is a **directed cycle detection** problem.

The objective of this project is to build a functional Java console application that:
- applies core Data Structures concepts (graphs, symbol tables, stacks/queues, DFS, topological sorting, cycle detection);
- uses the official Princeton `algs4` library for standard structures and algorithms;
- implements at least one core algorithm independently from scratch (Kahn's queue-based topological sorting, including cycle reconstruction);
- performs the required comparison **DFS-based topological sorting vs. queue-based topological sorting (Kahn's algorithm)** with complexity analysis and measured execution times;
- supports curriculum editing, eligibility queries and thorough testing with edge cases.

## 2. Problem Definition

Given a set of courses `C` (each with code, title and credits) and a set of prerequisite relations `P ⊆ C × C`, the application must answer:

1. **Valid completion order:** find a permutation `v₁, v₂, …, vₙ` of all courses such that for every `(u, v) ∈ P`, `u` appears before `v`. Such an order exists if and only if the digraph is acyclic (a DAG).
2. **Cycle reporting:** if no valid order exists, identify at least one directed cycle and name the courses involved so an administrator can remove a faulty prerequisite.
3. **Eligibility:** given a set of already completed courses `K`, list all courses `c ∉ K` whose direct prerequisites are all in `K`.
4. **Editable curriculum:** allow courses and prerequisite edges to be added and removed, and recompute all queries on the updated graph.

Formally, the problem is topological ordering and cycle detection on a directed graph `G = (V, E)` with `|V| ≥ 25` and `|E| ≥ 40` (assignment minimum), implemented with both a DFS-based approach and an independently implemented Kahn approach.

## 3. Functional Requirements

All seven functional requirements of Project 4 plus additional editing and analysis features are implemented in the menu-driven `Main` class:

| # | Requirement | Implementation |
|---|---|---|
| 1 | Add and remove university courses | Options 2 and 3; `CourseCatalog.addCourse/removeCourse` (removing a course cascades to all edges mentioning it) |
| 2 | Define prerequisite relationships | Option 4; `addPrerequisite` validates existence, self-loops and duplicates |
| 3 | Display prerequisites of a selected course | Option 6; `prerequisitesOf(code)` returns direct incoming edges, plus `dependentsOf(code)` |
| 4 | Generate a valid order for completing courses | Options 8 and 9; `topologicalOrderDFS()` and `topologicalOrderKahn()` |
| 5 | Detect circular prerequisites | Options 10 and 11; `DirectedCycle` and independent DFS on Kahn's remaining vertices, printing course codes |
| 6 | Identify courses students are eligible to take | Option 12; `eligibleCourses(completed)` |
| 7 | Display course dependency relationships | Option 7; `dependencyAdjacencyList()` |
| + | Remove a prerequisite relationship | Option 5; `removePrerequisite` |
| + | Load different datasets | Option 13 (main, cyclic, generated sizes 25–800, custom CSV pair) |
| + | Show `DepthFirstOrder` traversal | Option 14; `depthFirstOrderSummary()` |
| + | Run test suite / benchmark | Options 15 and 16 |

Input validation covers empty codes and titles, credits outside 1–12, duplicate course codes (case-insensitive), unknown course codes in relationships, self-loops, duplicate edges, non-integer menu input, malformed CSV lines and missing files.

## 4. System Design and UML Class Diagram

The design separates the model (`Course`, `CourseCatalog`), persistence/generation (`DatasetLoader`, `DataGenerator`), presentation (`Main`), and verification/measurement (`TestSuite`, `PerformanceBenchmark`).

- **`Course`** — immutable value object identified by its uppercase-normalised code.
- **`CourseCatalog`** — central class holding `ArrayList<Course>`, `ArrayList<Dependency>`, a `SeparateChainingHashST<String, Integer>` mapping codes to vertex indices, and a rebuilt `Digraph`. It exposes both topological algorithms, cycle detection, eligibility and CSV loading.
- **`Main`** — console UI; all business logic stays in `CourseCatalog`.

Full editable source: `UML/class_diagram.puml`; rendered diagram: `UML/class_diagram.png`.

```mermaid
classDiagram
    class Course {
        -String code
        -String title
        -int credits
        +normaliseCode(code) String
        +getCode() String
    }
    class CourseCatalog {
        -ArrayList~Course~ courses
        -ArrayList~Dependency~ dependencies
        -SeparateChainingHashST codeToIndex
        -String[] indexToCode
        -Digraph digraph
        +addCourse(code, title, credits) Course
        +removeCourse(code) boolean
        +addPrerequisite(from, to) AddPrerequisiteResult
        +removePrerequisite(from, to) boolean
        +prerequisitesOf(code) List~Course~
        +eligibleCourses(completed) List~Course~
        +topologicalOrderDFS() List~Course~
        +topologicalOrderKahn() KahnResult
        +directedCycleNames() List~String~
        +depthFirstOrderSummary() String
        +isValidTopologicalOrder(order) boolean
        +loadFromCsv(courses, prereqs) void
        -rebuild() void
        -findCycleAmongRemaining(indegree) List~String~
    }
    class CourseCatalog_Dependency {
        -String from
        -String to
    }
    class CourseCatalog_KahnResult {
        -List~Course~ order
        -List~String~ cycle
        +hasCycle() boolean
    }
    class Main {
        +main(args) void
        -printMenu(catalog) void
    }
    class DatasetLoader {
        +loadMain() CourseCatalog
        +loadGenerated(size) CourseCatalog
        +loadCyclic() CourseCatalog
    }
    class DataGenerator {
        +generate(count, seed) GeneratedCurriculum
        +writeCurriculum(data, courses, prereqs) void
    }
    class TestSuite {
        +run() int
    }
    class PerformanceBenchmark {
        +run() List~Row~
    }
    class Digraph
    class SeparateChainingHashST
    class Topological
    class DepthFirstOrder
    class DirectedCycle
    class Queue

    CourseCatalog "1" *-- "0..*" Course
    CourseCatalog "1" *-- "0..*" Dependency
    CourseCatalog --> Digraph : rebuilds
    CourseCatalog --> SeparateChainingHashST : code to index
    CourseCatalog ..> Topological
    CourseCatalog ..> DepthFirstOrder
    CourseCatalog ..> DirectedCycle
    CourseCatalog ..> Queue
    CourseCatalog ..> KahnResult
    Main --> CourseCatalog
    DatasetLoader ..> CourseCatalog
    DataGenerator ..> CourseCatalog : CSV data
    TestSuite ..> CourseCatalog
    PerformanceBenchmark ..> CourseCatalog
```

**Design decision — graph editing:** `edu.princeton.cs.algs4.Digraph` has no `removeEdge` or `removeVertex`. The catalog therefore stores courses and dependency relations in `ArrayList` fields and rebuilds `codeToIndex`, `indexToCode` and `Digraph` from those lists (`rebuild()`), guaranteeing consistent vertex indices after every edit at O(V + E) cost.

## 5. Selected Algorithms and Data Structures

### algs4 library classes (external code, clearly identified)

| Class | Role and justification |
|---|---|
| `Digraph` | Standard adjacency-list representation of prerequisites; O(V + E) space. |
| `SeparateChainingHashST<String, Integer>` | Symbol table mapping case-normalised course codes to vertex indices; average O(1) lookup, unlike linear scans of an array. |
| `Topological` | DFS-based topological order (returns the reverse postorder of `DepthFirstOrder`); throws on cycles. |
| `DepthFirstOrder` | Provides preorder, postorder and reverse postorder used by `Topological` and exposed in option 14. |
| `DirectedCycle` | DFS-based cycle detection returning the vertices of a directed cycle in edge order. |
| `Queue<Integer>` | FIFO container for Kahn's zero-in-degree vertices (the algorithm itself is written independently). |

### Independently implemented components (student's own code)

| Component | Location | Reason for independent implementation |
|---|---|---|
| **Kahn's topological sorting** | `CourseCatalog.topologicalOrderKahn()` | Explicitly required by the assignment ("you are expected to implement Kahn's algorithm yourself"); uses in-degree counting and a queue of zero-in-degree vertices. |
| **Cycle reconstruction from remaining in-degrees** | `findCycleAmongRemaining()`, `dfsForCycle()` | Named cycle output when Kahn's algorithm cannot remove all vertices; uses a restricted recursive DFS with `marked`, `onStack` and `parent` arrays. |
| Eligibility computation | `eligibleCourses()` | Domain-specific workload; scans prerequisites for each not-yet-completed course. |
| Order validation | `isValidTopologicalOrder()` | Verifies completeness, uniqueness and every edge constraint; used by tests and benchmark. |
| CSV loader and dataset generator | `loadFromCsv()`, `DataGenerator` | Loads/validates all datasets; produces reproducible DAGs for increasing sizes. |

Additional algorithm demonstrated: `CourseCatalog.addPrerequisite()` calls `DirectedCycle` after an edit to warn immediately if a new circular prerequisite was introduced.

## 6. Implementation Details

**Data representation.** `Dependency` is a directed pair `(from, to)` meaning `from` must be completed before `to`. Course codes are normalised to upper case in `Course.normaliseCode()`, so input is case-insensitive. Vertex `i` corresponds to `indexToCode[i]` and `codeToIndex.get(code) == i`.

**DFS-based order (algs4).** `topologicalOrderDFS()` first runs `new DirectedCycle(digraph)` for a clear cycle report, then uses `new Topological(digraph).order()` (reverse postorder from `DepthFirstOrder`). For every edge `u -> v`, reverse postorder places `u` before `v`, giving a valid completion order.

**Kahn's algorithm (independent).** Pseudocode of `topologicalOrderKahn()`:

```
indegree[v] = number of incoming edges of v, for all v in V
Q = new Queue(); enqueue all v with indegree[v] == 0
order = empty list
while Q is not empty:
    v = Q.dequeue(); order.append(v)
    for each w in digraph.adj(v):
        indegree[w]--
        if indegree[w] == 0: Q.enqueue(w)
if |order| < V:
    cycle = DFS on vertices with indegree > 0 to reconstruct a directed cycle
    return KahnResult(order, cycle)
return KahnResult(order, null)
```

When a cycle exists, every vertex that depends (directly or indirectly) on the cycle also keeps `indegree > 0`, so the restricted DFS follows `parent` links back to a vertex on the recursion stack and extracts the actual cycle in edge direction, appending the closing vertex.

**Datasets.** `data/courses.csv` and `data/prerequisites.csv` contain a simulated Computer Science BSc curriculum with **30 courses and 57 prerequisite relationships** (above the required 25/40 minimum). `DataGenerator` produces deterministic DAGs of **25, 50, 100, 200, 400 and 800 courses** with approximately 1.8 edges per vertex (45 to 1440 edges) by only generating edges from lower-indexed to higher-indexed courses. `data/cyclic_*.csv` contains 8 courses with the cycle `CYC101 -> CYC102 -> CYC103 -> CYC101` for cycle tests. Simulation was chosen so that the dataset is reproducible and can be scaled systematically for performance measurements; the generator is included in the submission.

**Evidence files:** `results/test_results.txt`, `results/benchmark_output.txt`, `results/performance.csv` and `results/demo_console.txt` contain recorded executions.

## 7. Algorithm Comparison and Complexity Analysis

Both algorithms solve the same problem on the same `Digraph`, but work differently:

| Aspect | DFS-based (algs4 `Topological` + `DepthFirstOrder`) | Queue-based (independent Kahn) |
|---|---|---|
| Strategy | Recursive DFS; append vertices to reverse postorder | Repeatedly remove zero-in-degree vertices using a FIFO queue |
| Data structures | Recursion stack, `marked[]` | `int[] indegree`, `Queue<Integer>`, `order` |
| Cycle detection | `DirectedCycle` DFS detects a back edge to a vertex `onStack`; `Topological` also rejects cyclic graphs | Stops when fewer than V vertices are dequeued; remaining vertices with `indegree > 0` contain a cycle; private DFS reconstructs its course names |
| Time complexity | O(V + E) for one DFS pass; O(V + E) including the separate `DirectedCycle` check | O(V + E) (in-degree computation + queue processing); cycle reconstruction O(V + E) only when cyclic |
| Space complexity | O(V) for `marked[]`, `edgeTo[]`, `onStack[]`, recursion stack (up to V frames) | O(V) for `indegree[]`, queue and result list |
| Order produced | Reverse postorder of the DFS forest | Deterministic by initial vertex order and zero-in-degree queue |

**Why the orders differ:** a DAG generally has many valid topological orders. DFS chooses the next unvisited vertex according to adjacency order and backtracks, while Kahn processes available (zero-in-degree) courses in vertex order. Both orders are checked with `isValidTopologicalOrder()` against every prerequisite edge; test results confirm both are valid on every dataset, with `Same order = false` for all measured curricula.

**Cycle detection difference:** DFS detects a cycle during traversal when it sees an edge back to a vertex on the current recursion stack. Kahn's algorithm never visits a cycle because no vertex on a cycle reaches in-degree zero; the incomplete result signals the cycle, and our own restricted DFS names the courses involved. Both approaches report the 3-course cycle in the cyclic dataset (possibly starting at a different vertex): `CYC103 -> CYC101 -> CYC102 -> CYC103` (algs4) and `CYC101 -> CYC102 -> CYC103 -> CYC101` (Kahn).

## 8. Testing Methodology and Results

`TestSuite.java` contains **10 test cases / 66 assertions** (`java -cp "out;lib/algs4.jar" courseplanner.TestSuite`), covering normal operations, edge cases, invalid input, disconnected components, duplicate keys, cycles and six dataset sizes:

| # | Test case | What is verified |
|---|---|---|
| 1 | Main curriculum dataset | 30 courses, 57 edges, acyclic, both algorithms valid |
| 2 | Generated curricula (25–800 courses) | All six sizes load and both algorithms return valid orders |
| 3 | Add/remove courses and relationships | Edge removal and cascade deletion on course removal; index consistency |
| 4 | Invalid input and duplicates | Empty code/title, credits out of range, duplicate codes/edges, self-loop, unknown courses |
| 5 | Circular prerequisite detection | `DirectedCycle` and independent Kahn name the cycle; no valid order; removing one edge repairs it |
| 6 | Eligibility | Courses unlocked/blocked according to completed set |
| 7 | Empty and disconnected catalogues | Empty orders, isolated vertices, multiple components |
| 8 | Relationship queries | Direct prerequisites, dependents, adjacency list, `DepthFirstOrder` summary, case-insensitive lookup |
| 9 | CSV parsing errors | Malformed column count and unknown course in CSV rejected with file/line info |
| 10 | Live editing consistency | Adding a cycle-creating edge warns, both algorithms detect it, removal restores validity |

**Result: 66 passed, 0 failed** (full log in `results/test_results.txt`). Sample console evidence for the interactive menu (course listing, DFS/Kahn orders, comparison, eligibility and cyclic dataset detection) is saved in `results/demo_console.txt`.

## 9. Performance Evaluation

`PerformanceBenchmark.java` measures both algorithms on the main curriculum and on generated DAGs of increasing size, after 5 warm-up executions and averaged over 10–30 repetitions. Environment: Java 21.0.13.1, Windows. Raw data: `results/performance.csv`; full output: `results/benchmark_output.txt`; chart: `docs/performance_chart.png`.

| Dataset | V (courses) | E (edges) | Repeats | DFS Topological avg (ms) | Kahn avg (ms) | DirectedCycle avg (ms) | DFS valid | Kahn valid | Same order |
|---|---:|---:|---:|---:|---:|---:|:---:|:---:|:---:|
| main curriculum | 30 | 57 | 30 | 0.02512 | 0.01836 | 0.00270 | true | true | false |
| generated 25 | 25 | 45 | 30 | 0.01139 | 0.01131 | 0.00150 | true | true | false |
| generated 50 | 50 | 90 | 30 | 0.01396 | 0.01614 | 0.00144 | true | true | false |
| generated 100 | 100 | 180 | 30 | 0.02448 | 0.01136 | 0.00278 | true | true | false |
| generated 200 | 200 | 360 | 15 | 0.04410 | 0.02558 | 0.00292 | true | true | false |
| generated 400 | 400 | 720 | 15 | 0.04961 | 0.04415 | 0.00465 | true | true | false |
| generated 800 | 800 | 1440 | 10 | 0.11788 | 0.09072 | 0.01269 | true | true | false |

![Execution time vs. curriculum size](docs/performance_chart.png)

**Interpretation.** Growing the curriculum from 25 to 800 courses (32× more vertices and edges) increases execution time by roughly one order of magnitude (0.011 ms → 0.091–0.118 ms), consistent with the linear **O(V + E)** theoretical cost of both algorithms. For small graphs (V ≤ 100) the absolute times are microsecond-scale and differences are dominated by JIT compilation, object allocation and measurement noise. On larger graphs Kahn's implementation is consistently slightly faster (e.g. 0.091 ms vs. 0.118 ms at V = 800, about 23% less): it performs a single iterative pass using an `int[]` and a queue, whereas the DFS approach performs a separate `DirectedCycle` pass plus a recursive `DepthFirstOrder` traversal, consuming JVM stack frames. The `DirectedCycle` timing column quantifies the overhead of that separate cycle pre-check. Both approaches remain well within interactive response time even for 800 courses.

## 10. Conclusion and Possible Improvements

The University Course Planner fulfils all functional requirements of Project 4 and the common implementation requirements. It uses several algs4 structures correctly (`Digraph`, `SeparateChainingHashST`, `Topological`, `DepthFirstOrder`, `DirectedCycle`, `Queue`), independently implements Kahn's topological sorting with cycle reconstruction, validates input, supports live curriculum editing, and passes 66 test assertions. The required comparison was carried out on seven curricula up to 800 courses and linked to O(V + E) complexity analysis.

Possible improvements:
- **Weighted / preference-aware planning:** assign credits or difficulty weights and recommend a semester-by-semester schedule with a credit limit per term (e.g. using a priority queue).
- **Incremental graph maintenance:** maintain in-degrees incrementally on edge insertion/removal instead of rebuilding the `Digraph` and symbol table after each edit.
- **Full cycle report:** enumerate all strongly connected components with algs4 `KosarajuSCC` to report every circular group of courses, not just one cycle.
- **Graphical interface and visualisation:** render the prerequisite DAG and highlight computed routes/orders.
- **Persistent storage:** save edited curricula back to CSV or a database with full schema validation.

## 11. References

1. R. Sedgewick and K. Wayne, *Algorithms*, 4th Edition, Addison-Wesley, 2011 — https://algs4.cs.princeton.edu/home/
2. Princeton Algorithms, 4th Edition, official library and documentation (`algs4.jar`: `Digraph`, `Topological`, `DepthFirstOrder`, `DirectedCycle`, `SeparateChainingHashST`, `Queue`) — https://algs4.cs.princeton.edu/code/
3. Data Structures Course, *Individual Term Project — Assignment Brief and Project Catalogue 2026/2027*, Asst. Prof. Dr. Afan Hasan, Project 4: University Course Planner (pp. 13–14, 27–31).
4. OpenJDK / Eclipse Adoptium Java 21 documentation — https://adoptium.net/
5. T. H. Cormen, C. E. Leiserson, R. L. Rivest, C. Stein, *Introduction to Algorithms*, 3rd Edition, MIT Press (topological sort, DFS, Kahn's algorithm).
