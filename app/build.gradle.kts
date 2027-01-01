import com.android.build.api.artifact.SingleArtifact

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.smartearedfox"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.smartearedfox"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // x86_64 is for emulators.
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            ndk { abiFilters += "arm64-v8a" }
            optimization {
                enable = true
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        // The app shows the same documents as the site, without the internet.
        named("main") { assets.directories += "$rootDir/docs/legal" }
    }

    androidResources {
        generateLocaleConfig = true
    }

    bundle {
        language {
            // The language can be changed in the app, so every copy needs all of them.
            enableSplit = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

aboutLibraries {
    // The engine and its models are not Gradle dependencies.
    collect { configPath = file("../config/licenses") }
}

room {
    schemaDirectory("$projectDir/schemas")
}

/** Fails if the app or any of its libraries asks for network access: the voice and notes stay on the phone. */
abstract class CheckNoNetwork : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @TaskAction
    fun check() {
        val text = manifest.get().asFile.readText()
        val found = listOf("INTERNET", "ACCESS_NETWORK_STATE").filter { "android.permission.$it\"" in text }
        if (found.isNotEmpty()) throw GradleException("The merged manifest asks for $found, see AGENTS.md.")
    }
}

val checkNoNetwork = tasks.register("checkNoNetwork") {
    group = "verification"
    description = "Checks that no build of the app asks for network access."
}

androidComponents.onVariants { variant ->
    val name = variant.name.replaceFirstChar(Char::uppercase)
    val check = tasks.register<CheckNoNetwork>("check${name}NoNetwork") {
        manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
    }
    checkNoNetwork.configure { dependsOn(check) }
}

dependencies {
    implementation(project(":parser"))
    implementation(project(":speech"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.jetbrains.markdown)
    implementation(libs.aboutlibraries.core)
    implementation(libs.timber)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    constraints {
        implementation(libs.kotlinx.serialization.core) {
            because("Lifecycle brings an older one, and the tests of migrations do not work with it")
        }
    }
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
