import com.android.build.api.variant.ApplicationVariant
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.fallbackmanual"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.fallbackmanual"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        // "Report a problem" by email: the address to send to, set in gradle.properties (reportEmail) or
        // with -PreportEmail=... . Empty hides the email option; reporting on GitHub is always offered.
        val reportEmail = providers.gradleProperty("reportEmail").orElse("").get()
        require(reportEmail.isEmpty() || Regex("^[^@\\s\"]+@[^@\\s\"]+\\.[^@\\s\"]+$").matches(reportEmail)) { "reportEmail is not an email address" }
        buildConfigField("String", "REPORT_EMAIL", "\"$reportEmail\"")
    }

    // Public test key for repeatable debug installs. Never use it to sign releases.
    val stableDebugKeystore = layout.buildDirectory.file("signing/fallback-debug.p12")
    val prepareDebugKeystore = tasks.register("prepareDebugKeystore") {
        val encoded = layout.projectDirectory.file("debug-keystore.b64")
        inputs.file(encoded)
        outputs.file(stableDebugKeystore)
        doLast {
            val output = stableDebugKeystore.get().asFile
            output.parentFile.mkdirs()
            output.writeBytes(Base64.getMimeDecoder().decode(encoded.asFile.readText()))
        }
    }
    signingConfigs {
        getByName("debug") {
            storeFile = stableDebugKeystore.get().asFile
            storeType = "PKCS12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    tasks.matching { it.name == "validateSigningDebug" }.configureEach {
        dependsOn(prepareDebugKeystore)
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.76.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.76.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Robolectric runs on the desktop JVM, so the app's Android SQLite library can't load there.
// Give it the desktop (linux x64) build of the same bundled SQLite instead.
val sqliteNativeJvm by configurations.creating
dependencies { sqliteNativeJvm("androidx.sqlite:sqlite-bundled-jvm:2.5.2") { isTransitive = false } }
val extractSqliteNative by tasks.registering(Sync::class) {
    from({ sqliteNativeJvm.map { zipTree(it) } }) { include("natives/linux_x64/*.so"); eachFile { path = name } }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("sqlite-native"))
}
// A small fixture knowledge base (tests/fixtures/knowledge) with a placeholder picture, so screen
// tests can show pictures without adding any to the real manual.
val buildFixtureDb by tasks.registering(Exec::class) {
    val out = layout.buildDirectory.file("fixture/knowledge.db")
    inputs.dir(repoRoot.dir("tests/fixtures/knowledge"))
    inputs.dir(repoRoot.dir("tools"))
    outputs.file(out)
    workingDir = repoRoot.asFile
    commandLine("python3", "-m", "tools.build_kb", "--quiet", "--knowledge", "tests/fixtures/knowledge",
        "--out", out.get().asFile.absolutePath)
}

tasks.withType<Test>().configureEach {
    dependsOn(extractSqliteNative, buildFixtureDb)
    // Print the whole failure (e.g. which text a screen test waited for), not just its class, in CI logs.
    testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    systemProperty("fixture.db", layout.buildDirectory.file("fixture/knowledge.db").get().asFile.absolutePath)
    systemProperty("java.library.path", layout.buildDirectory.dir("sqlite-native").get().asFile.absolutePath)
    systemProperty("roborazzi.test.record", "true")
    systemProperty("screenshots.dir", rootProject.layout.projectDirectory.dir("../docs/screenshots").asFile.absolutePath)
}

/**
 * Compiles knowledge/ into knowledge.db with tools/build_kb.py and adds it to the APK's assets.
 * Release builds pass --release: every article that passes the checks is included, each with its
 * review state (knowledge/README.md, "Review and publication"), and the app hides its
 * development-build note.
 */
abstract class BuildKnowledgeDb : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val knowledgeDir: DirectoryProperty

    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val toolsDir: DirectoryProperty

    @get:Input
    abstract val release: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val execOps: ExecOperations

    @TaskAction
    fun build() {
        val out = outputDir.get().file("knowledge.db").asFile
        val args = mutableListOf("python3", "-m", "tools.build_kb", "--quiet", "--out", out.absolutePath)
        if (release.get()) args += "--release"
        execOps.exec {
            workingDir = knowledgeDir.get().asFile.parentFile
            commandLine(args)
        }
    }
}

val repoRoot = rootProject.layout.projectDirectory.dir("..")

androidComponents {
    onVariants { variant: ApplicationVariant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val task = tasks.register<BuildKnowledgeDb>("buildKnowledgeDb$name") {
            knowledgeDir.set(repoRoot.dir("knowledge"))
            toolsDir.set(repoRoot.dir("tools"))
            release.set(variant.buildType == "release")
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, BuildKnowledgeDb::outputDir)
    }
}
