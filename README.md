# DOOM in Kotlin

A port of id Software's [DOOM source code](https://github.com/id-Software/DOOM) (linuxdoom 1.10, C) to Kotlin on the
JVM, written from scratch, file by file, to learn the language.

What is done, what comes next and which part of Kotlin each step teaches: [docs/ROADMAP.md](docs/ROADMAP.md).

## Getting started

Needs macOS with [Homebrew](https://brew.sh).

```sh
./scripts/setup.sh    # JDK 25, original source, git hooks, build and tests
./gradlew run
```

## Layout

| Folder            | What it holds                                                  |
| ----------------- | -------------------------------------------------------------- |
| `src/main/kotlin` | The port, one package per subsystem (`doom.math`, `doom.wad`…) |
| `src/test/kotlin` | Tests, mirroring `src/main/kotlin`                             |
| `reference/DOOM`  | The original C source, to read (not versioned)                 |
| `wads/`           | Your own game data, such as `doom1.wad` (not versioned)        |
| `docs/`           | Roadmap and design decisions ([docs/adr/](docs/adr/README.md)) |

How to work on it: [CONTRIBUTING.md](CONTRIBUTING.md).

## License

GNU GPL v2, like the original source ([LICENSE](LICENSE)). DOOM is copyright (C) 1993-1996 id Software, Inc. The game
data (WAD files) is not covered by it and is not included.
