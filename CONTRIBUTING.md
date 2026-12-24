# Contributing

The coding rules are in [AGENTS.md](AGENTS.md) (they apply to people too) and the design decisions in
[docs/adr/](docs/adr/README.md).

## Setting up

`./scripts/setup.sh` installs JDK 25, downloads the original source, turns on the git hooks, builds and runs the
tests. It is safe to run again. Gradle comes with the wrapper (`./gradlew`) and downloads the Kotlin compiler: there is
no Kotlin to install.

VS Code suggests its extensions when you open the folder: **Kotlin** by JetBrains (completion and errors), **Gradle for
Java**, **Run on Save** (formats each Kotlin file with Spotless when you save it) and **EditorConfig**. `Cmd+Shift+B`
builds. IntelliJ IDEA opens the folder as it is.

## Porting a file

1. Look at the original in `reference/DOOM/linuxdoom-1.10/`.
2. Write the Kotlin version in the package [docs/ROADMAP.md](docs/ROADMAP.md) gives, and its test in `src/test/kotlin`.
3. Build and test:

   ```sh
   ./gradlew test
   ```

4. Mark it in the roadmap and commit.

## Before you push

CI runs the same check:

```sh
./gradlew check -PwarningsAsErrors    # format, compiler warnings, tests, coverage minimum (80% of lines)
```

`./gradlew spotlessApply` fixes the formatting; the pre-commit hook does it for the staged files.

## Commits

The commit-msg hook checks the Conventional Commits format, `type(scope): short description`, with the types `feat`,
`fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore` and `revert`. For example:
`feat(math): port fixed-point arithmetic`.
