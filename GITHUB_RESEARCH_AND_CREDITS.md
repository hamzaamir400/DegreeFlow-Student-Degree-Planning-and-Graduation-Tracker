# GitHub research / project provenance

The user requested a professional implementation inspired by existing GitHub academic planning applications. The following GitHub projects were reviewed for feature design and general architecture:

1. **SFU Course Planner** (darineabdelmotalib/cmpt362_GroupProject)
   https://github.com/darineabdelmotalib/cmpt362_GroupProject
   Course requirements, prerequisite trees, profiles, semester planning. No explicit license was found when reviewed. Its code and branding were **not copied**.
2. **Keshu** (huishingcheung/Keshu)
   https://github.com/huishingcheung/Keshu
   GPL-3.0-only; Kotlin, Material 3, offline curriculum / progress tracking and reminders. Designed around a particular university login and Jetpack Compose. The source/brand were **not copied** into this XML-based university lab project.
3. **SDSU Course Planner** (ericvkrog/sdsu-course-planner)
   https://github.com/ericvkrog/sdsu-course-planner
   MIT-licensed prerequisite-aware academic planning app, but web backend / React rather than Android.

**Implementation choice:** Retain the user's earlier independent, working-style native Kotlin/XML/SQLite codebase and substantially redesign the UI and interactions instead of importing a repository that is unlicensed, university-login-specific or based on a different technology stack. This avoids external services and keeps coverage of the proposal's XML, Activities, Fragments and SQLite concepts. App visuals and source are original within this project.

This document is an attribution/research note; it does not assert that this project is a GitHub fork.
