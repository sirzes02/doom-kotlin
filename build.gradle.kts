plugins {
    application
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
}

group = "doom"
version = "1.10"

repositories {
    mavenCentral()
}

dependencies {
    // Coroutines are not in the standard library, only what they are built with. They play the sound (doom.platform)
    implementation(libs.kotlinx.coroutines)

    // kotlin.test: assertions written for Kotlin, run by JUnit
    testImplementation(kotlin("test"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// A warning stops the build everywhere: terminal, editor and CI. To try something half done: -PallowWarnings
val allowWarnings = providers.gradleProperty("allowWarnings").isPresent

kotlin {
    // The JDK that compiles, tests and runs the game, whatever JDK started Gradle (settings.gradle.kts downloads it if
    // needed)
    jvmToolchain(libs.versions.java.get().toInt())

    compilerOptions {
        // The checks that are off by default: unused values, `var` that could be `val`, redundant code...
        extraWarnings = true
        allWarningsAsErrors = !allowWarnings
    }
}

application {
    // The functions outside any class of Main.kt are compiled to a class called MainKt
    mainClass = "doom.MainKt"
    applicationName = "doom"
}

// ./gradlew run starts in the project folder, so relative paths such as wads/doom1.wad work as they do in a terminal
tasks.named<JavaExec>("run") {
    workingDir = rootDir
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Coverage: the platform layer (window, keyboard, sound) and main are checked by running the game, not by tests.
// `check` fails below the minimum line coverage; override it with -PminLineCoverage=NN
kover {
    reports {
        filters {
            excludes {
                classes("doom.MainKt", "doom.platform.*")
            }
        }
        verify {
            rule {
                minBound(providers.gradleProperty("minLineCoverage").orElse("80").get().toInt())
            }
        }
    }
}
