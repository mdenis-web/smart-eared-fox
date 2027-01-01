plugins {
    // The version comes from the Kotlin plugin in the root project.
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    testImplementation(libs.junit)
}

// The same name as in the Android modules, so that one command runs the tests of the whole project.
tasks.register("testDebugUnitTest") {
    group = "verification"
    description = "Runs the tests of this module."
    dependsOn(tasks.test)
}
