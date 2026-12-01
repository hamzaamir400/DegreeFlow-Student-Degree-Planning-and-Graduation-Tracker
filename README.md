# DegreeFlow — Student Degree Planner and Graduation Tracker

DegreeFlow is an offline Android app that helps students answer two questions. **Which courses can I take next, and what do I still need to graduate?** It keeps the course catalog, semester plans, and graduation requirements on the device using SQLite.

Built for the Mobile Application Development Lab at Bahria University Karachi Campus.

## What you can do

| Screen | What it does |
| --- | --- |
| **Home** | Review earned credits and see completed, pending, and planned course counts. |
| **Courses** | Add, edit, search, and filter courses. Record completed courses and review prerequisites and semester offerings. |
| **Semesters** | Choose a term and year, plan eligible courses, and set a local reminder for the selected semester plan. |
| **Prerequisite Map** | See which courses must come before a selected course and check their completion statuses. |
| **Roadmap** | Generate a multi-semester plan using prerequisites, course offerings, degree requirements, and a credit limit per term. Review the preview before applying it. |
| **Graduation** | Check the overall credit target, individually required courses, and minimum credits by category. Edit the requirements to match your study plan. |

Only completed courses contribute to earned credits. Applying a confirmed roadmap replaces existing planned terms and preserves completed course records.

## Technology stack

- **Kotlin** for course validation, prerequisite checks, credit calculations, and roadmap generation.
- **Android XML, Material Components, View Binding, and RecyclerView** for the interface.
- **SQLite and SQLiteOpenHelper** for the course catalog, course statuses, and degree rules.
- **AlarmManager and BroadcastReceiver** for local semester reminders.
- **Gradle and JUnit** for the build and unit tests.

## Run locally

The project is configured for **Android SDK 35** and supports devices running **Android API 24 or later**. The Windows setup uses **JDK 25** for Gradle.

1. Clone this repository and open the folder containing `settings.gradle.kts` in Android Studio.
2. Install **Android SDK Platform 35** through **SDK Manager** and configure Android Studio's Gradle JDK.
3. Sync Gradle, select the **app** configuration, and run it on an emulator or a connected Android device.

To build and run unit tests from Windows PowerShell, open the terminal in the project root:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

The first build needs internet access to download Gradle and dependencies. If the wrapper JAR is missing and IDE sync stops, run `.\setup-wrapper.bat` from the project root and sync again. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Project structure

| Path | Responsibility |
| --- | --- |
| `app/src/main/java/com/bahria/degreeplanner/ui/` | Activities, fragments, course list adapter, and custom views |
| `app/src/main/java/com/bahria/degreeplanner/logic/` | Prerequisite validation, roadmap generation, and graduation audit |
| `app/src/main/java/com/bahria/degreeplanner/data/` | Course models and SQLite access |
| `app/src/main/java/com/bahria/degreeplanner/reminders/` | Reminder scheduling and notifications |
| `app/src/main/res/` | Layouts, navigation menus, themes, and other resources |
| `app/src/test/` | Unit tests for planner logic, auditing, and roadmap generation |

See [TEST_CHECKLIST.md](TEST_CHECKLIST.md) for manual checks and [GITHUB_RESEARCH_AND_CREDITS.md](GITHUB_RESEARCH_AND_CREDITS.md) for research references.

## Curriculum and scope

DegreeFlow starts with a **demo curriculum**. For real planning, enter course offerings, prerequisites, and degree rules from your university's published study plan. The app evaluates the records entered on the device. Official course registration and graduation clearance remain with the university.
