# DegreeFlow — Complete Degree Completion Planner (Kotlin / XML / SQLite)

**Bahria University MAD Lab project · Native Android Studio · JDK 25 / Gradle 9.1 · Fully offline · No Java application files · No paid services**

This is an independently implemented, customizable Android degree planner based on the supplied Degree Completion Planner App proposal. The former DegreeFlow professional UI/core has been expanded to include missing features rather than replacing the Kotlin/SQLite app with an unrelated GitHub project.

## What's new in the complete edition

**1. Detailed graduation audit:** configurable overall credit requirement and category minimums (Core, General, Elective), plus the individually required course checklist. An audit is complete **only** when every condition is met. Rules are editable in *Graduation → Edit rules* and persist in SQLite. No GPA/waiver/substitution rules are invented.

**2. Graphical prerequisite explorer:** from *Courses → Interactive prerequisite map*, or a course detail page. Pick a course, view prerequisite ancestors and their completed/planned/not-taken statuses, and scroll the graphical node/edge map. This is an actual custom Android Canvas view, not a generated static image.

**3. Smart multi-semester roadmap:** from *Semesters → Auto-generate multi-semester roadmap*, or the home shortcut. Set a starting semester/year and max course credits per term. The algorithm uses current completed courses, prerequisites, semester offerings, required courses, category minima, and overall credits. It includes optional electives as needed to meet the minimum rules and credit target; prerequisite courses are placed before dependent courses (never in the same term). It reports unplaceable courses, missing catalog rules, and credit shortages. Preview only; **Apply** (with explicit confirmation) updates all planned terms transactionally. No cloud/AI API necessary.

**4. Existing polished features preserved:** personalized home with live progress indicator, course catalog search/filter/edit/delete, eligibility badges, manual semester planner, local notification reminders, student name + light/dark/system themes, SQLite offline storage, Kotlin background worker, Material Components UI and grouped academic screens.

## Important — realistic scope

- Contains **fictional DEMO curriculum data**, not Bahria University's official program. A clean new installation uses 26 sample courses: 24 individually required 3-credit subjects (72 credits) and two optional 3-credit electives. Demo target: **78 credits**, with Core **51**, General **21**, Elective **6**. This is for testing the elective auditing workflow and should be replaced with the real curriculum.
- Semester offerings are entered locally, **not synchronized** with Bahria's live course registration. Mark a course completed only after passing it. Graduation status is an educational planning aid, not university clearance.
- A user upgrading from the earlier SQLite database keeps the previous course catalog, completed progress, planned terms and total credit target; the newly added category targets start at zero until the user configures them. **No `DROP TABLE` migration.**
- The auto-plan is a **suggestion based on the entered course catalog**. It does not consider clashes, maximum number of semesters required by institution, academic probation, CGPA, timetable capacity, advanced university substitution/waiver rules, or exact deadlines.

## Run in Android Studio on your Windows machine (JDK 25)

1. Extract the ZIP into a NEW directory. Open the folder that directly contains `app`, `settings.gradle.kts`, `gradlew.bat` and `build.gradle.kts` using **Android Studio → File → Open**. Don't open the containing downloads directory.
2. Confirm **SDK Platform 35** is installed in **Tools → SDK Manager**. On your existing Windows setup the SDK was `C:\Users\admin\AppData\Local\Android\Sdk`.
3. In Android Studio Terminal (PowerShell) in the project root:

```powershell
# Detect the Android SDK and write project-local properties; no paid account needed.
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
if (!(Test-Path $sdk)) { throw "SDK not found; check Android Studio SDK Manager." }
Set-Content "local.properties" -Value "sdk.dir=$($sdk.Replace('\','/'))"

java -version           # Your existing Java 25 should be detected.
.\gradlew.bat assembleDebug
```

The first Gradle run downloads the **official Gradle 9.1.0 wrapper JAR** if necessary (via `setup-wrapper.bat`), then the Gradle distribution and Maven dependencies. Java is needed to run Gradle, but app source code is **Kotlin** (and native XML).

4. A successful build produces `app\build\outputs\apk\debug\app-debug.apk`. Open Android Studio's **Tools → Device Manager**, start an emulator (Android API 24+) or connect a USB-debugging-enabled phone, select the `app` run configuration and click **Run ▶**.
5. To exercise the test suite: `./gradlew.bat testDebugUnitTest` in Windows PowerShell (`.\gradlew.bat testDebugUnitTest`).

**If Gradle can't find Java:** in this Terminal run `java -version` and check `echo $env:JAVA_HOME`; set `JAVA_HOME` to your installed JDK 25 installation root, and prepend its `bin` directory to PATH. No JDK 17 is required for this project configuration.

**If Android SDK not found:** repeat Step 3 to create `local.properties`. If the SDK is elsewhere, use the exact path displayed in Android Studio SDK Manager.

## Proposal requirements and implementation map

| Requirement | Kotlin file/screen |
|---|---|
| Course code, title, credits, category, prerequisites, offerings | `data/Course.kt`, `ui/CourseEditorActivity.kt`, `data/PlannerDatabase.kt` |
| Add, edit, delete, search | `ui/CoursesFragment.kt`, `ui/CourseDetailActivity.kt`, SQLiteOpenHelper |
| Validate prerequisite eligibility, detect cycles | `logic/PlannerLogic.kt` |
| Visual prerequisite map | `ui/PrerequisiteMapActivity.kt`, `ui/PrerequisiteGraphView.kt` |
| Completed credit calculations | `logic/PlannerLogic.kt`, Home/Audit |
| Required + category graduation audit | `logic/DegreeAuditLogic.kt`, `ui/AuditFragment.kt`, `ui/CategoryRulesActivity.kt` |
| Offered terms and manual semester planning | `ui/SemestersFragment.kt` |
| Multi-semester recommended roadmap | `logic/RoadmapLogic.kt`, `ui/RoadmapActivity.kt` |
| Persistent degree targets and course statuses | `data/PlannerDatabase.kt` (SQLite v2, migration) |
| Dashboard/progress/eligible courses | `ui/DashboardFragment.kt`, `DegreeRingView.kt` |
| Activities, fragments, lifecycle, Intent/Bundle | `ui/MainActivity.kt` and navigation activities |
| RecyclerView custom adapters | `ui/CourseAdapter.kt` |
| Notifications / Broadcast Receiver | `reminders/ReminderReceiver.kt`, `ReminderScheduler.kt` |
| Background database work | `PlannerApplication.kt` (single-thread executor) |
| Input validation and tests | `logic/PlannerLogic.kt`, JVM tests in `app/src/test/` |

## Verification

Pure Kotlin `DegreeAuditLogic`, `PlannerLogic`, and `RoadmapLogic` are compiled and exercised against synthetic and demo curricula. Android XML/layout resources are parsed and inspected. **A full Android APK build and emulator runtime are NOT verified in the creation environment** because Android SDK/Gradle dependencies are not installed there. The previous version's successful build reported in this chat does not guarantee this expanded version until it builds on your laptop. Use the validation checklist in `TEST_CHECKLIST.md`.

## License and GitHub research

The repository sources listed in `GITHUB_RESEARCH_AND_CREDITS.md` informed ideas about semester planning. No third-party code was copied into this ZIP. Developer-created code is provided for your educational use. AndroidX/Kotlin/Google Material libraries are separate dependencies; follow their licenses.
