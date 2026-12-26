# University Course Planner — Data Structures Individual Term Project (Project 4)

**Course:** Data Structures (2026/2027)  
**Instructor:** Asst. Prof. Dr. Afan Hasan  
**Student:** Yiğit Ayten — Student ID: 1008539  
**Programming language:** Java 21 (console application)  
**Required library:** Princeton Algorithms, 4th Edition (`lib/algs4.jar`)  
**Required algorithm comparison:** DFS-based topological sorting (algs4 `Topological` / `DepthFirstOrder`) vs. queue-based topological sorting (Kahn's algorithm, implemented independently)

> GitHub repository: `https://github.com/<YOUR_USERNAME>/<YOUR_REPOSITORY>`  
> *(Replace this placeholder with your individual repository URL before submission.)*

---

## 1. Project Overview

A university curriculum is a directed graph: an edge `A -> B` means "course A must be completed before course B". A valid order in which a student can complete all courses is a **topological order** of that DAG. If the graph contains a directed cycle (e.g. `A -> B -> C -> A`), no valid completion order exists.

The application loads curricula from CSV files, supports editing courses and prerequisites, validates input, computes valid completion orders with two different algorithms, detects circular prerequisites by naming the courses involved, and determines which courses a student is eligible to take given completed courses.

### Functional requirements coverage

| # | Assignment requirement (Project 4) | Where implemented |
|---|---|---|
| 1 | Add and remove university courses | `Main` options 2, 3; `CourseCatalog.addCourse/removeCourse` |
| 2 | Define prerequisite relationships | `Main` option 4; `CourseCatalog.addPrerequisite` |
| 3 | Display prerequisites of a selected course | `Main` option 6; `CourseCatalog.prerequisitesOf` |
| 4 | Generate a valid order for completing courses | `Main` options 8, 9, 10; `topologicalOrderDFS`, `topologicalOrderKahn` |
| 5 | Detect circular prerequisites | `Main` options 10, 11; `DirectedCycle` + independent Kahn cycle reconstruction |
| 6 | Identify courses students are eligible to take | `Main` option 12; `CourseCatalog.eligibleCourses` |
| 7 | Display course dependency relationships | `Main` option 7; `CourseCatalog.dependencyAdjacencyList` |
| + | Remove a prerequisite relationship | `Main` option 5; `CourseCatalog.removePrerequisite` |
| + | Show `DepthFirstOrder` traversal orders | `Main` option 14; `CourseCatalog.depthFirstOrderSummary` |
| + | Run tests / performance benchmark from menu | `Main` options 15, 16 |

---

## 2. Project Structure

```
CoursePlanner/
├── lib/
│   └── algs4.jar                 # Official Princeton Algorithms 4th ed. library (external)
├── src/courseplanner/
│   ├── Main.java                 # Console menu and input validation
│   ├── Course.java               # Immutable course model (code, title, credits)
│   ├── CourseCatalog.java        # Domain model, algs4 usage + independent Kahn algorithm
│   ├── DatasetLoader.java        # CSV dataset loading helpers
│   ├── DataGenerator.java        # Deterministic curriculum/dataset generator
│   ├── TestSuite.java            # 10 test cases (66 assertions)
│   └── PerformanceBenchmark.java # DFS vs Kahn timing measurements
├── data/
│   ├── courses.csv               # Main curriculum (30 courses)
│   ├── prerequisites.csv         # Main curriculum (57 prerequisite relationships)
│   ├── cyclic_courses.csv        # 8-course cyclic test dataset
│   ├── cyclic_prerequisites.csv  # Contains cycle CYC101 -> CYC102 -> CYC103 -> CYC101
│   └── generated/                # Generated DAG datasets (25, 50, 100, 200, 400, 800 courses)
├── results/
│   ├── performance.csv           # Raw timing table
│   ├── benchmark_output.txt      # Full benchmark output
│   ├── test_results.txt          # Test suite evidence
│   └── demo_console.txt          # Evidence of interactive menu execution
├── docs/
│   └── performance_chart.png     # Execution time vs. curriculum size chart
├── UML/
│   ├── class_diagram.puml        # PlantUML source
│   └── class_diagram.png         # Rendered UML diagram
├── REPORT.md                     # Technical report (all 11 required sections)
├── build.bat                     # Windows: compile all sources
├── run.bat                       # Windows: compile + run the application
├── .gitignore
└── README.md
```

---

## 3. Algorithms and Data Structures

### Princeton algs4 library classes used (external code)
| Class | Role |
|---|---|
| `Digraph` | Stores courses as vertices and prerequisite relations as directed edges |
| `SeparateChainingHashST<String, Integer>` | Maps course codes to vertex indices for fast lookup |
| `Topological` | DFS-based topological order (reverse postorder) |
| `DepthFirstOrder` | Preorder, postorder and reverse postorder traversal |
| `DirectedCycle` | Detects a directed cycle and returns its vertices |
| `Queue<Integer>` | FIFO queue used by Kahn's algorithm (algs4 container only) |

### Independently implemented (student's own code)
| Component | File / Method | Complexity |
|---|---|---|
| **Kahn's queue-based topological sorting** | `CourseCatalog.topologicalOrderKahn()` | O(V + E) time, O(V) space |
| **Cycle reconstruction from remaining in-degrees** | `CourseCatalog.findCycleAmongRemaining()` / `dfsForCycle()` | O(V + E) worst case, only on cyclic graphs |
| Graph rebuilding after edits | `CourseCatalog.rebuild()` (algs4 `Digraph` has no edge removal) | O(V + E) |
| Eligibility check | `CourseCatalog.eligibleCourses()` | O(V + E) |
| CSV parser and dataset generator | `CourseCatalog.loadFromCsv()`, `DataGenerator` | O(V + E), O(V + E) |
| Order validation, test suite, benchmark | `isValidTopologicalOrder()`, `TestSuite`, `PerformanceBenchmark` | O(V + E) |

**Key design decision:** because `edu.princeton.cs.algs4.Digraph` provides no `removeEdge`/`removeVertex`, courses and dependency relations are stored in plain lists (`ArrayList<Course>`, `ArrayList<Dependency>`) and the `Digraph` plus `SeparateChainingHashST` are rebuilt from those lists after every edit. This keeps edits simple and guarantees that vertex indices always stay consistent.

---

## 4. Installation and Execution

### Requirements
- JDK 17 or newer (developed and tested with **Java 21.0.13**, Eclipse Adoptium)
- The bundled `lib/algs4.jar` (from https://algs4.cs.princeton.edu/code/)

### Windows (PowerShell / Command Prompt)
From the `CoursePlanner/` directory:

```powershell
javac -encoding UTF-8 -cp lib\algs4.jar -d out src\courseplanner\*.java
java -cp "out;lib\algs4.jar" courseplanner.Main
```

Or simply double-click / run `run.bat` (it compiles and starts the menu).

### macOS / Linux
```bash
javac -encoding UTF-8 -cp lib/algs4.jar -d out src/courseplanner/*.java
java -cp "out:lib/algs4.jar" courseplanner.Main
```

> On Windows the classpath separator is `;`; on macOS/Linux it is `:`.

### Regenerating datasets
```powershell
java -cp "out;lib\algs4.jar" courseplanner.DataGenerator
java -cp "out;lib\algs4.jar" courseplanner.DataGenerator data\generated 25,50,100
```
The generator uses a fixed seed so the datasets are reproducible, and writes both the acyclic curricula (`courses_N.csv`, `prerequisites_N.csv`) and the cyclic dataset (`data/cyclic_*.csv`).

### CSV format
- `courses.csv`: header `code,title,credits`, one course per line.
- `prerequisites.csv`: header `prerequisite,course`, meaning `prerequisite -> course`.
- Lines starting with `#` and empty lines are ignored. Codes are case-insensitive (normalised to uppercase).

---

## 5. Testing

```powershell
java -cp "out;lib\algs4.jar" courseplanner.TestSuite
```
Or choose menu option **15**.

The suite contains **10 test cases / 66 checks** and covers: the main dataset, all six generated sizes, add/remove operations (including cascade removal), invalid input and duplicate keys, circular prerequisite detection (both algorithms), eligibility, empty and disconnected catalogues, relationship queries, CSV parsing errors, and live editing consistency. Output is written to `results/test_results.txt`.

**Current result:** `66 passed, 0 failed`.

---

## 6. Performance Evaluation

```powershell
java -cp "out;lib\algs4.jar" courseplanner.PerformanceBenchmark
```
Or choose menu option **16**. Results are written to `results/performance.csv` and `results/benchmark_output.txt`.

Latest measurement (Java 21.0.13, averages after 5 warm-up runs):

| Dataset | V | E | DFS Topological (ms) | Kahn (ms) | Both valid |
|---|---:|---:|---:|---:|:---:|
| main curriculum | 30 | 57 | 0.02512 | 0.01836 | yes |
| generated 25 | 25 | 45 | 0.01139 | 0.01131 | yes |
| generated 50 | 50 | 90 | 0.01396 | 0.01614 | yes |
| generated 100 | 100 | 180 | 0.02448 | 0.01136 | yes |
| generated 200 | 200 | 360 | 0.04410 | 0.02558 | yes |
| generated 400 | 400 | 720 | 0.04961 | 0.04415 | yes |
| generated 800 | 800 | 1440 | 0.11788 | 0.09072 | yes |

Both algorithms are **O(V + E)** and return valid (usually different) topological orders. Kahn's single-pass array/queue implementation is slightly faster on larger curricula, while DFS performs two passes (cycle check + recursive DFS) and uses the JVM call stack. Full complexity analysis and interpretation are in `REPORT.md`.

---

## 7. GitHub Setup

Git is not installed by default on this machine. To create your individual repository:

1. Create an empty **public** repository on GitHub named e.g. `data-structures-course-planner`.
2. Install Git for Windows (https://git-scm.com/download/win) if needed.
3. Inside `CoursePlanner/`, run:

```powershell
git init
git add .
git commit -m "Initial commit: University Course Planner (Project 4)"
git branch -M main
git remote add origin https://github.com/<YOUR_USERNAME>/<YOUR_REPOSITORY>.git
git push -u origin main
```
4. Replace the placeholder GitHub URL in `README.md` and `REPORT.md` with your repository URL and commit that change too.

---

## 8. Submission Checklist

- [x] Java source code organised in packages (`courseplanner`) and classes
- [x] Datasets (main, cyclic, six generated sizes) + `DataGenerator.java`
- [x] README with installation, execution and test instructions
- [x] Test files (`TestSuite.java`) and instructions; `results/test_results.txt`
- [x] Performance measurements (`results/performance.csv`, chart, console evidence)
- [x] Technical report with all 11 required sections (`REPORT.md`)
- [ ] Link to individual GitHub repository (fill in your URL, then push)
- [ ] Create one ZIP containing `CoursePlanner/`, upload to OneDrive, share with teaching staff, and submit the OneDrive link via the Microsoft Forms link in the assignment brief (deadline **27 December 2026, 23:59**)

---

## Kısa Türkçe Kullanım Notu

Proje klasöründe PowerShell ile:
1. Derle: `javac -encoding UTF-8 -cp lib\algs4.jar -d out src\courseplanner\*.java`
2. Çalıştır: `java -cp "out;lib\algs4.jar" courseplanner.Main`
3. Menüden **8** (DFS sıralama), **9** (Kahn sıralama), **10** (karşılaştırma), **11** (döngü tespiti), **12** (alınabilir dersler), **13** (veri seti değiştirme: `c` döngülü veri seti), **15** (testler) ve **16** (performans) seçeneklerini kullanabilirsiniz.
4. Teslim için `README.md` ve `REPORT.md` içindeki GitHub bağlantı yer tutucusunu kendi reponuzla değiştirip tüm `CoursePlanner` klasörünü tek ZIP olarak OneDrive'a yükleyin.
