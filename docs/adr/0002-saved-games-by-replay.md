# 0002. Saved games that are played again

- Status: Accepted
- Date: 2026-12-29

## Context

`p_saveg.c` writes how everything is: each thing, each sector, each door that moves. For that it needs to read and write
by hand the inside of every type of `doom.play`, private properties included, and all of them would have to be kept in
step for ever. And it still leaves things out: whom each monster was after, for example, so a loaded game does not go
on exactly as it would have done.

The game has no chance in it: the random numbers are a table, and time is counted in tics. That is why a demo is only a
list of commands.

## Decision

We will keep in a saved game how the level began (map, rules, what the player had, the place in the table of random numbers) and
all that the player ordered since then, cheats included (`LevelLog`). To load it is to play the level again without
drawing it (`SavedGame.resume`). At the end, the time, the place and the health of the player and the random number have
to be those that were saved; if they are not, the game is not loaded.

## Consequences

- What is loaded is the same game, down to the target of each monster.
- `doom.play` knows nothing about files, and a new kind of thinker needs no work to be saved.
- Loading takes longer the more time has been spent in the level: about a second for half an hour on an Apple laptop. The
  files are small, about 12 kB for that half hour.
- A change in the rules of the game makes the old files useless, and so does another WAD. They are refused with a
  message. The files of the original cannot be read either.
