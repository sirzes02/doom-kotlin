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

It looks for the game data in `wads/doom1.wad`. The options of the original go in `--args`:

```sh
./gradlew run --args="-warp 1 3 -skill 4"
```

| Option                                               | What it does                                                 |
| ---------------------------------------------------- | ------------------------------------------------------------ |
| `-iwad FILE`, `-file FILES`                          | Other game data, and what goes over it                       |
| `-warp E M` (in DOOM II, `-warp N`), `-episode E`    | Begins there                                                 |
| `-skill 1..5`, `-nomonsters`, `-fast`, `-respawn`    | How hard it is                                               |
| `-loadgame 0..5`                                     | Goes on with a saved game                                    |
| `-record NAME`, `-playdemo NAME`, `-timedemo NAME`   | Demos: those of the WAD, or files such as `NAME.lmp`         |
| `-grabmouse`, `-nosound`, `-turbo PERCENT`           | Plays with the mouse, in silence, or faster                  |
| `-config FILE`                                       | Other settings than those of `saves/doom.cfg`                |
| `-lumps`, `-picture NAME`, `-map NAME`, `-walk NAME` | Not in the original: to look inside the WAD, and to begin in a map |

Arrows or WASD walk and turn, Q and E step aside, Control or F shoots, the space opens doors, Shift runs, 1 to 8 change the
weapon, Tab opens the automap, Esc the menus, and F12 is the pause. The saved games and the settings are in `saves/`.

## Layout

| Folder            | What it holds                                                  |
| ----------------- | -------------------------------------------------------------- |
| `src/main/kotlin` | The port, one package per subsystem (`doom.math`, `doom.wad`…) |
| `src/test/kotlin` | Tests, mirroring `src/main/kotlin`                             |
| `reference/DOOM`  | The original C source, to read (not versioned)                 |
| `wads/`           | Your own game data, such as `doom1.wad` (not versioned)        |
| `saves/`          | Your saved games and settings (not versioned)                  |
| `docs/`           | Roadmap and design decisions ([docs/adr/](docs/adr/README.md)) |

How to work on it: [CONTRIBUTING.md](CONTRIBUTING.md).

## License

GNU GPL v2, like the original source ([LICENSE](LICENSE)). DOOM is copyright (C) 1993-1996 id Software, Inc. The game
data (WAD files) is not covered by it and is not included.
