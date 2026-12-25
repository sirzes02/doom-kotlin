# Contributing

The coding rules are in [AGENTS.md](AGENTS.md) (they apply to people too) and the design decisions in
[docs/adr/](docs/adr/README.md).

## Setting up

`./scripts/setup.sh` installs JDK 25, downloads the original source, turns on the git hooks, builds and runs the
tests. It is safe to run again. Gradle comes with the wrapper (`./gradlew`) and downloads the Kotlin compiler: there is
no Kotlin to install.

VS Code suggests its extensions when you open the folder: **Kotlin** by JetBrains (completion, errors, and the format of
each file when you save it), **Gradle for Java** and **EditorConfig**. Each VS Code profile has its own extensions:
install them in the one you use here. `Cmd+Shift+B` builds. IntelliJ IDEA opens the folder as it is.

The task **Compile on save** starts with the folder, once you allow automatic tasks, and shows the compiler's warnings in
the editor. The Kotlin extension alone does not report them.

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
./gradlew check    # compiler warnings, tests, coverage minimum (80% of lines)
```

## Commits

The commit-msg hook checks the Conventional Commits format, `type(scope): short description`, with the types `feat`,
`fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore` and `revert`. For example:
`feat(math): port fixed-point arithmetic`.
