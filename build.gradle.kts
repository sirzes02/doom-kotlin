plugins {
    application
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.spotless)
    alias(libs.plugins.kover)
}

group = "doom"
version = "1.10"

repositories {
    mavenCentral()
}

dependencies {
    // kotlin.test: assertions written for Kotlin, run by JUnit
    testImplementation(kotlin("test"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// -PwarningsAsErrors turns the warnings into errors, as CI does; locally they are only reported, so a lesson can be
// half done
val warningsAsErrors = providers.gradleProperty("warningsAsErrors").isPresent

kotlin {
    // The JDK that compiles, tests and runs the game, whatever JDK started Gradle (settings.gradle.kts downloads it if
    // needed)
    jvmToolchain(libs.versions.java.get().toInt())

    compilerOptions {
        // The checks that are off by default: unused values, `var` that could be `val`, redundant code...
        extraWarnings = true
        allWarningsAsErrors = warningsAsErrors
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

// Formatting: ./gradlew spotlessApply formats, ./gradlew spotlessCheck (part of `check`) only reports
spotless {
    kotlin {
        target("src/**/*.kt")
        // Tables of numbers keep their rows between // spotless:off and // spotless:on
        toggleOffOn()
        // ktfmt cannot read `val [x, y] = point` yet: it gets `val (ᐁx, y) = point`, and the brackets come back after.
        // The mark is a letter nobody uses, so the name is still valid. Remove both steps when ktfmt learns the syntax.
        replaceRegex("hide brackets", """(?<=[\s({])\[(\s*\w[^\[\]()]*)](?=\s*(?:=(?!=)|in\b|->))""", "(ᐁ$1)")
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle().configure { it.setMaxWidth(120) }
        replaceRegex("restore brackets", """\((\s*)ᐁ([^()]*)\)""", "[$1$2]")
    }
    kotlinGradle {
        target("*.gradle.kts")
        trimTrailingWhitespace()
        endWithNewline()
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
