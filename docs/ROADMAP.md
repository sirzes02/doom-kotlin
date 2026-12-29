# Roadmap

The files of `reference/DOOM/linuxdoom-1.10/`, in the order we port them, with the part of Kotlin each one teaches.
Everything is written from scratch from the original C, not migrated from the Java port.
Mark a file when its Kotlin version and tests are done. Names and features may change when we reach them.

## Phase 1: foundations — the basics of the language

At the end: the arithmetic of the whole game.

- [x] `doomdef.h` (VERSION) → `doom.app` (`Version.kt`, `Main.kt`): `fun`, `val` and `const val`, top-level functions, string templates
- [x] `m_fixed` → `doom.math.Fixed`: `value class`, operator overloading, extension functions, `companion object`
- [x] `m_random` → `doom.math.Random`: classes, primary constructors, properties with `private set`, `require`, `IntArray`
- [x] `m_bbox` → `doom.math.BoundingBox`: `data class`, `copy`, named arguments, `if` as an expression
- [x] `tables`, `r_main` (R_PointToAngle) → `doom.math.Angle`: `UInt`, computed properties, platform types, reading resources with `useLines`
- [x] `m_argv` → `doom.app.Arguments`: null safety (`?.`, `?:`, smart casts), `let`, `takeIf`, `operator` `get` and `contains`, lists
- [x] `doomtype.h`, `m_swap`, `z_zone`: nothing to port, Kotlin and the JVM replace them

## Phase 2: the WAD file — data and collections

At the end: a program that lists the contents of `doom1.wad`.

- [x] `w_wad` → `doom.wad.Wad`, `Lump`: Java interoperability (`ByteBuffer`, `Path`), exceptions, `try` as an expression, maps, destructuring, function references
- [x] `doomdata.h` → `doom.wad.MapData`: generic and `inline` functions, lambdas with receiver, `enum class`, local functions, `internal`

## Phase 3: pictures — functions as values

At the end: the title screen saved as an image file.

- [x] `v_video` → `doom.video.Screen`, `Patch`, `Palette`: `buildList`, scope functions, `get` and `set` with two indexes, default arguments

## Phase 4: window and input — working with Java

At the end: the title screen in a window.

- [x] `d_event.h` → `doom.app.Event`, `Key`: `sealed interface`, `data object`, exhaustive `when`, secondary constructors
- [x] `i_system` → `doom.app.TicClock`: functions as parameters
- [x] `i_video`, `i_main` → `doom.platform.Window`, `doom.Main`: extending Java classes, `object` expressions, SAM conversions, `use`, returning from a lambda

## Phase 5: the renderer — fast Kotlin

At the end: walking through E1M1 in 3D, without collisions.

- [x] `r_defs.h`, `p_setup` → `doom.play` (`Level`, `Bsp`, `LevelBuilder`): `lateinit`, objects that refer to each other, `===`, recursive `sealed` types, `tailrec`
- [x] `r_main`, `r_bsp` → `doom.render` (`View`, `Viewport`, `ClosedColumns`, `BspWalker`): smart casts, `inline` functions without allocations, returning from a lambda, `fun interface`
- [x] `r_data`, `r_draw` (the walls) → `doom.render` (`Texture`, `Textures`, `ColorMaps`, `Canvas`): `by lazy`, hot loops, bytecode of `for` over ranges
- [x] `r_segs`, `r_plane`, `r_sky`, `r_draw` (R_DrawSpan) → `doom.render` (`Walls`, `Planes`, `PlanePainter`, `Flats`, `Sky`, `Renderer`): interface functions with a body, inner classes, explicit backing fields, smart casts and mutable properties
- [x] `r_things`, `r_segs` (R_RenderMaskedSegRange) → `doom.render` (`Sprites`, `SpritePainter`, `DrawnWall`), `doom.play` (`Thing`, `Looks`): class delegation, sorting, `Comparable`, `groupBy`

## Phase 6: the simulation — designing with types

At the end: the game can be played.

- [x] `info`, `sounds.h` (the names) → `doom.play` (`State`, `ThingType`, `ThingFlag`, `Action`), `doom.sound.Sound`: `enum class` with properties, lambdas that delay a reference, property references, `generateSequence`
- [x] `d_think.h`, `p_tick`, `p_lights`, `p_mobj` (the states) → `doom.play` (`Thinkers`, `World`, `Lights`, `Thing`): abstract classes, `open`, `protected`, custom iterators
- [x] `p_maputl`, `p_map` (where a thing fits), `p_setup` (the block map) → `doom.play` (`BlockMap`, `Movement`): `EnumSet`, higher-order functions, constructor parameters that become properties
- [x] `p_mobj` (momentum, gravity), `p_map` (sliding), `p_maputl` (what a line crosses) → `doom.play` (`Momentum`, `Path`): `sequence` and `yield`, operations of `Sequence`, `infix` functions
- [x] `p_sight`, `p_map` (aiming, shots), `p_mobj` (smoke and blood) → `doom.play` (`Sight`, `Attack`, `Reject`): generics with `out`, guards in `when`, ranges of any type, local extensions
- [x] `p_inter` (damage and death), `p_map` (explosions) → `doom.play` (`Damage`): default values that use other parameters, null as a meaning, sets of flags
- [x] `d_player.h`, `d_ticcmd.h`, `p_user`, `g_game` (from the keys to the commands) → `doom.play`, `doom.game.Controls`: property delegates
- [x] `d_items`, `p_pspr`, `r_things` (the weapon) → `doom.play.Arsenal`, `doom.render.WeaponPainter`: `inner` classes, `EnumMap`
- [x] `p_mobj` (the missiles), `p_pspr` (the weapons that shoot them), `r_draw` (the shadows) → `doom.play` (`Missile`), `doom.render` (`Fuzz`): `this` with the name of an extension, overloads, a string as a table. The colors of the other players are left out: there are no network games
- [x] `p_inter` (what is picked up), `st_stuff` (the color of the screen) → `doom.play` (`Items`, `Armor`, `Power`), `doom.render` (`Tint`): live views of a map, functions whose result says if they did something, nested enums
- [x] `p_enemy` (the monsters of DOOM) → `doom.play` (`Monster`, `MonsterAttack`, `Noise`, `Direction`): sequences that decide as they go, recursive local functions, properties that hold a function
- [x] `p_enemy` (the monsters that are only in DOOM II) → `doom.play` (`Revenant`, `Mancubus`, `PainElemental`, `ArchVile`): references to properties, `inline` functions with `try`/`finally`, `vararg`. The last boss comes with the teleports, and what happens when the bosses die, with the floors
- [x] `p_doors` (the doors that are opened by hand), `p_map` (using the lines, the things between a floor and a ceiling that move), `p_floor` (`T_MovePlane`), `p_switch` (what the monsters can use) → `doom.play` (`Door`, `MovingSector`, `Use`): `sealed` hierarchies as states with their own data, `data object`, `vararg` in the constructor of an enum
- [x] `p_plats`, `p_doors` (those with a tag), `p_switch`, `p_spec` (what the lines turn on when they are crossed, used or shot) → `doom.play` (`Platform`, `Switch`, `LineAction`): function types with receiver as data, `buildMap`, local functions with default values, `copy`, an `enum` whose values hold objects
- [x] `p_floor`, `p_ceilng`, `p_spec` (the donut) → `doom.play` (`Floor`, `Ceiling`, `SectorMover`): `inline` functions with `reified` types, lambdas that remember, `final override`, lambdas with receiver as parameters
- [x] `p_telept`, `p_lights` (what the lines turn on), `p_spec` (animations, walls that move, floors that hurt, secrets) → `doom.play` (`Teleport`, `ScrollingWall`), `doom.render` (`Cycles`): `typealias`, `operator` overloads, sublists as views, `firstNotNullOfOrNull`
- [x] `p_enemy` (the last boss, the death of the bosses) → `doom.play` (`LastBoss`, `BossDeath`): iterators without end with `iterator`, pairs as keys of a map, `when` with ranges, progressions with `step`

## Phase 7: the game around it — building a DSL

At the end: menus, status bar, levels one after another, saved games.

- [x] `g_game`, `d_main`, `g_game` (demos) → `doom.game` (`Game`, `Doom`, `Stage`, `Demo`, `Edition`, `MapName`), `doom.Display`: nested `sealed` interfaces, `Sequence` as a script of what comes next, properties with a private `set` that does something
- [x] `m_menu`, `m_cheat` → `doom.ui`, `doom.game` (`DoomMenus`, `CheatCodes`): type-safe builders (`@DslMarker`), `invoke` on a text
- [x] `m_misc` (the settings) → `doom.game.Settings`: property delegates that sign themselves up, `ReadWriteProperty`
- [x] `st_lib`, `st_stuff`, `hu_lib`, `hu_stuff`, `am_map`, `wi_stuff`, `f_finale`, `f_wipe`, `dstrings`, `r_draw` (the frame of the view) → `doom.ui` (`StatusBar`, `Face`, `Hud`, `Automap`, `Intermission`, `Finale`, `Cast`, `Wipe`, `ViewBorder`): context parameters, `sealed` types that say what is seen, `trimIndent`, `do … while`
- [x] `p_saveg` → `doom.game` (`SavedGame`, `SaveSlots`, `LevelLog`), another way: [adr/0002](adr/0002-saved-games-by-replay.md): streams of Java with extension functions, `reified` types with `enumValues`, `use`

## Phase 8: sound — coroutines

At the end: sound effects and music, with Java Sound.

- [x] `s_sound`, `sounds`, `i_sound` → `doom.sound` (`SoundEffects`, `Mixer`, `Voice`, `Song`, `Jukebox`), `doom.platform` (`Speakers`, `MusicPlayer`): coroutines, compared with a plain thread: scopes, `Channel`, `async`, `StateFlow`, cancellation; `@Volatile`

Left out: network games (`d_net`, `i_net`), the joystick, the low detail, the screenshots, and the keys in the file of
settings.
