# Tools to build and test the project: `brew bundle` (or ./scripts/setup.sh) installs them.
# CI does not use this file: it installs the same JDK with actions/setup-java (.github/workflows/tests.yml).
# Everything else (the Kotlin compiler, JUnit, Spotless, Kover) is downloaded by Gradle, with the versions in
# gradle/libs.versions.toml. Windows, input and sound use the JDK's own AWT and Java Sound: nothing to add for them.
brew "openjdk@25" # Kotlin compiles to JVM bytecode: this is the LTS it targets; keep it the same as `java` in gradle/libs.versions.toml
