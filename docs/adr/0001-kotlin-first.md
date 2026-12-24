# 0001. Same behavior, idiomatic Kotlin

- Status: Accepted
- Date: 2026-12-24

## Context

DOOM was already ported to C++ and to Java, so the game is known. This port exists to learn Kotlin. Migrating the Java
version would compile, but it would be Java with another syntax.

## Decision

We will write the port from scratch in Kotlin on the JVM, from the C source of linuxdoom 1.10 and not from the Java
port, keeping what the game computes (fixed-point arithmetic, tables, the
order of random numbers) and choosing the form that teaches the most Kotlin while still being good Kotlin. There is one
package per subsystem. Windows, input and sound use the JDK's AWT and Java Sound.

## Consequences

- Each file is designed again for Kotlin: numbers with their own type, functions outside classes. It takes longer than
  converting code, and that is the point.
- Test values come from the original C.
- Kotlin's conveniences can hide allocations. The loops that draw columns and spans stay with primitive arrays.
- The port derives from GPL v2 code, so it is GPL v2 too.
