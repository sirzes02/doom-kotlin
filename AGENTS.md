# DOOM Kotlin port — Guidelines for coding agents

## How we work

- The goal is to learn **Kotlin**. DOOM was already studied in the C++ and Java ports (`../doom c++`, `../doom java`): do not explain how the game works again unless asked; one line of context per file is enough.
- The developer learns by typing the code by hand, following the one in the chat. Before each lesson the agent prepares the files:
  - New files under `src/main`: the header, the `package`, all the comments and KDoc, and under each one the empty structure it belongs to (`class`, `object`, `fun`), without parameters, properties, imports or logic. A function that has to return something gets `TODO()`. `src/main` has to compile like that.
  - Files that already exist: only the new comments, in their place. The chat says where each change goes (in which class or function, after or instead of what) and shows only that change, never the whole file.
  - Tests: written whole by the agent, helpers in `testsupport` included. The developer only runs them. They do not compile until the code of the lesson is typed.
- The chat shows the new files whole, with their comments.
- Explain in Spanish. Code, comments, docs and commits are in English.
- One lesson per file or small group of files, in the order of `docs/ROADMAP.md`. A lesson: the Kotlin features it introduces, the code, why it is written that way (a short comparison with how Java or C++ would say it is welcome, as an explanation, not as a source), what it compiles to when that matters, and its tests. It ends with the commands to test and run; no questions or exercises.
- Introduce each feature when a file needs it, and say when plain code is better than the clever feature.
- Check lesson code before giving it: build and test it on a copy outside the project with `./gradlew check`.
- Read-only inspection, builds and tests need no approval. Staging, committing and pushing do. Installs are given as commands, never run.
- When a lesson is done, propose marking it in `docs/ROADMAP.md`.

## The port

- The original is in `reference/DOOM/linuxdoom-1.10/` (not versioned; `scripts/setup.sh` downloads it). Read it, never edit it.
- Keep the game's behavior, write it as Kotlin (docs/adr/0001): same integer arithmetic, same table values, same order of random numbers. The code is written from scratch, starting from the original C: never migrate, copy or convert code from the Java port, nor take its design as given.
- Every ported file starts with where it comes from, the original copyright and the license:

  ```kotlin
  // Ported from linuxdoom-1.10/m_fixed.h and m_fixed.c
  // Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
  ```

- A deliberate difference from the original gets a comment saying what and why.
- WAD files are copyrighted: never commit them or put their contents in tests. Tests build small WADs in memory.

## Kotlin style

- The formatter is the one of the JetBrains Kotlin extension, on save (official Kotlin style, 120 columns); nothing else formats or checks the format. Code compiles without warnings, extra ones included; `@Suppress` only with its reason next to it.
- PascalCase for types, camelCase for functions, properties and variables, UPPER_SNAKE_CASE for `const val` and constant tables.
- Code lives in the package `doom.<folder>`. Small related types may share a file.
- `val` before `var`; read-only `List` in public APIs, and primitive arrays (`IntArray`, `ByteArray`) for tables and hot loops.
- Functions that need no state go at the top level of a file, not inside an `object`.
- `data class` for plain data, `value class` for numbers with a meaning, `enum class` or `sealed interface` with an exhaustive `when` instead of integer constants.
- Destructure by position with brackets, `val [x, y] = point`, not parentheses.
- Nullable types only when absence is real. No `!!`: use `?.`, `?:`, `requireNotNull` or `checkNotNull`.
- `UByte`, `UShort` and `UInt` where the original is unsigned. `Int` overflow wraps, as the original expects; never `Double`.
- No allocation in the hot loops: a `value class` is boxed when it is nullable, generic or used as an interface.
- No mutable top-level state: the original's globals become properties of an object that is passed around.
- Only `doom.platform` uses AWT, Swing or Java Sound.

## Testing

- JUnit 6 with the assertions of `kotlin.test`, in `src/test/kotlin`, mirroring `src/main/kotlin` (`doom/math/Fixed.kt` → `doom/math/FixedTest.kt`), tagged with the folder (`@Tag("math")`). Test names are sentences between backticks.
- Import `org.junit.jupiter.api.Test`, not `kotlin.test.Test`: it is the same annotation, but the VS Code extension does not see through the alias and its run button fails (`junit/textui/TestRunner`).
- `doom.platform` and `Main.kt` are checked by running the game and are left out of coverage.

## Build workflow

- New clone: `./scripts/setup.sh`. A new tool goes in the `Brewfile`; a new library or plugin in `gradle/libs.versions.toml`.
- Build: `./gradlew build` · Tests: `./gradlew test` (one class: `./gradlew test --tests doom.app.VersionTest`) · Run: `./gradlew run`.
- Everything CI checks: `./gradlew check` · Coverage report: `./gradlew koverHtmlReport`, in `build/reports/kover/html/index.html`.
- CI (`.github/workflows/tests.yml`): `check`. Warnings are errors everywhere; `-PallowWarnings` lifts it for a local try.
- Decisions that shape the project are in `docs/adr/`. A new one gets a new ADR; accepted ones are superseded, not rewritten.
