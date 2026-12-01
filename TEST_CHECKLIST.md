# Functional test checklist — DegreeFlow Complete Edition

## Build, data, and navigation
- [ ] Sync project with JDK 25 + Gradle 9.1.0; confirm `BUILD SUCCESSFUL`.
- [ ] Start emulator, open Home, Courses, Semesters and Graduation without crashes.
- [ ] Create a course, edit it, search it, delete it; restart app and verify SQLite persistence.
- [ ] Course codes are unique; invalid credit hours and circular/missing prerequisites are rejected.
- [ ] Student name and Light/Dark/System setting persist when app restarts.

## Prerequisite map
- [ ] Open Courses → prerequisite map and select a course with indirect prerequisites (e.g., CS301).
- [ ] Confirm all ancestors appear and edges connect prerequisite to dependent course.
- [ ] Completed and planned courses are visually distinguished; scroll wider/taller graphs.
- [ ] Open a course detail page and tap the graphical map button; correct course is selected.

## Graduation and category rules
- [ ] In Graduation, inspect total, category progress cards and pending individually required courses.
- [ ] Edit total/category minima, save, close app and verify values persisted.
- [ ] Reaching total credits alone does not indicate completion when required courses or categories are unmet.
- [ ] Enter invalid negative/very large category totals; validation prevents saving.

## Smart roadmap
- [ ] Tap Semesters → auto-generate roadmap, select Fall 2026, 15 credits/term and generate.
- [ ] Demo curriculum should schedule all 23 remaining courses with 0 warnings (assuming initial seed unchanged).
- [ ] A course requiring CS102 is not in the same or earlier term than CS102.
- [ ] Courses appear only in terms for which their offerings are set.
- [ ] Generated preview leaves saved planned statuses unchanged until Apply confirmation.
- [ ] Applying roadmap saves term/course statuses; closing and reopening maintains them.
- [ ] Cancel the Apply confirmation and confirm saved plan is unchanged.
- [ ] Remove a prerequisite from the catalog or set too high a credit requirement; warnings appear and Apply is disabled.
- [ ] Attempt a credit limit smaller than a single required course; unscheduled warnings appear.

## Notifications and platform
- [ ] Android 13+ asks for notification permission when scheduling reminders.
- [ ] Reminder setup opens properly. Exact notification timing can vary by Android power policy.
- [ ] Screen content is readable in light/dark modes and on a small phone (scrollable screens).
- [ ] Import actual university curriculum before using graduation estimates in a real scenario.
