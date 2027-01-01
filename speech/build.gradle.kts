import java.io.ByteArrayOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import org.gradle.process.ExecOperations

plugins {
    alias(libs.plugins.android.library)
}

/** The commit of `speech/tinyasr`. The models come from the same commit. */
val tinyAsrCommit = "c2e03f26442ab2e4b9e14c3919a85eede2f86d84"

android {
    namespace = "com.smartearedfox.speech"
    ndkVersion = "30.0.16248370"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

/** Builds TinyASR with Cargo and links it with the JNI wrapper into libfox.so for each processor. */
@CacheableTask
abstract class BuildEngine @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val engine: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val wrapper: RegularFileProperty

    /** Pins the version of Rust. Cargo finds it next to the engine. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val toolchain: RegularFileProperty

    @get:Input
    abstract val ndkVersion: Property<String>

    @get:Input
    abstract val minSdk: Property<Int>

    @get:Internal
    abstract val ndk: DirectoryProperty

    @get:Internal
    abstract val cargoOutput: DirectoryProperty

    @get:OutputDirectory
    abstract val libraries: DirectoryProperty

    @TaskAction
    fun build() {
        val isWindows = System.getProperty("os.name").startsWith("Windows")
        val exe = if (isWindows) ".exe" else ""
        val installedCargo = File(System.getProperty("user.home"), ".cargo/bin/cargo$exe")
        val cargo = if (installedCargo.exists()) installedCargo.path else "cargo"
        // The only folder there is named after the system, for example windows-x86_64.
        val hosts = ndk.dir("toolchains/llvm/prebuilt").get().asFile.listFiles().orEmpty()
        val tools = hosts.single { it.isDirectory }.resolve("bin")
        val engineDir = engine.get().asFile
        for ((target, abi) in listOf("aarch64-linux-android" to "arm64-v8a", "x86_64-linux-android" to "x86_64")) {
            exec.exec {
                workingDir = engineDir
                environment("CARGO_TARGET_DIR", cargoOutput.get().asFile.path)
                commandLine(cargo, "rustc", "--release", "--locked", "--lib", "--features", "c-api")
                args("--target", target, "--crate-type", "staticlib")
            }
            val library = libraries.file("$abi/libfox.so").get().asFile
            library.parentFile.mkdirs()
            exec.exec {
                commandLine(tools.resolve("clang$exe").path, "--target=$target${minSdk.get()}")
                args("-O2", "-Wall", "-Werror", "-fPIC", "-shared", "-s", "-I", engineDir.resolve("include").path)
                args(wrapper.get().asFile.path, cargoOutput.file("$target/release/libtinyasr.a").get().asFile.path)
                args("-lm", "-ldl", "-Wl,-z,max-page-size=16384", "-Wl,--gc-sections", "-Wl,--no-undefined")
                args("-o", library.path)
            }
            checkPageSize(tools.resolve("llvm-readelf$exe"), library)
        }
    }

    /** Phones with memory pages of 16 KB do not load a library aligned to 4 KB. */
    private fun checkPageSize(readElf: File, library: File) {
        val output = ByteArrayOutputStream()
        exec.exec {
            commandLine(readElf.path, "-lW", library.path)
            standardOutput = output
        }
        val segments = output.toString().lines().filter { it.trim().startsWith("LOAD") }
        if (segments.isEmpty() || segments.any { !it.trim().endsWith("0x4000") }) {
            throw GradleException("$library is not aligned to 16 KB pages")
        }
    }
}

/** Downloads the models of the engine and checks them. They are too large for Git. */
@CacheableTask
abstract class DownloadModels : DefaultTask() {
    @get:Input
    abstract val source: Property<String>

    /** File name to the SHA-256 of the unpacked file. */
    @get:Input
    abstract val checksums: MapProperty<String, String>

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @TaskAction
    fun download() {
        for ((name, expected) in checksums.get()) {
            val digest = MessageDigest.getInstance("SHA-256")
            val connection = URI("${source.get()}/$name.gz").toURL().openConnection()
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            val bytes = GZIPInputStream(connection.getInputStream()).use { it.readBytes() }
            val actual = digest.digest(bytes).joinToString("") { "%02x".format(it) }
            if (actual != expected) throw GradleException("$name has SHA-256 $actual, expected $expected")
            assets.file(name).get().asFile.writeBytes(bytes)
        }
    }
}

val buildEngine = tasks.register<BuildEngine>("buildEngine") {
    engine = layout.projectDirectory.dir("tinyasr")
    wrapper = layout.projectDirectory.file("src/main/cpp/fox.c")
    toolchain = layout.projectDirectory.file("rust-toolchain.toml")
    ndkVersion = android.ndkVersion
    minSdk = android.defaultConfig.minSdk
    ndk = androidComponents.sdkComponents.ndkDirectory
    cargoOutput = layout.buildDirectory.dir("cargo")
}

val downloadModels = tasks.register<DownloadModels>("downloadModels") {
    source = "https://raw.githubusercontent.com/dkaraush/tinyasr/$tinyAsrCommit/models"
    checksums = mapOf(
        "en-ru-uk.tzf" to "78ab8bfdf294829dcc804ec9403283bb9ce4e69483ea59812c49ea5934b7ee69",
        "silero_vad.onnx" to "f6f4407b41e05e277e7f5cfd9b9ae957b1dfe763c6076a934734c0b448e09b31",
    )
}

androidComponents.onVariants { variant ->
    variant.sources.jniLibs?.addGeneratedSourceDirectory(buildEngine, BuildEngine::libraries)
    variant.sources.assets?.addGeneratedSourceDirectory(downloadModels, DownloadModels::assets)
}

dependencies {
    api(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
