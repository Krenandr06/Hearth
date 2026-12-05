import com.android.build.api.artifact.SingleArtifact
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
}

/**
 * Fails the build if the merged manifest asks for anything beyond Hearth's own (internal) permission.
 * This keeps "local-only, no ad-ware" provable: no INTERNET, no privileged, secure-settings, location,
 * notification-listener or accessibility permissions. The only one allowed is read-only READ_EPG_DATA,
 * and the only accessibility service is Hearth's own Home/Apps-button redirect (HomeRedirectService).
 */
abstract class VerifyManifestPermissions : DefaultTask() {
    @get:InputFile
    abstract val manifest: RegularFileProperty

    @get:Input
    abstract val appId: Property<String>

    @TaskAction
    fun verify() {
        val text = manifest.get().asFile.readText()
        val declared = Regex("<uses-permission[^>]*android:name=\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()
        // READ_EPG_DATA: read-only channel listing for the Live TV check (openspec change add-inputs-rail).
        val allowed = setOf(
            "${appId.get()}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            "com.android.providers.tv.permission.READ_EPG_DATA",
        )
        val bad = declared.filter { it !in allowed }
        if (bad.isNotEmpty()) {
            throw GradleException("Merged manifest requests permissions Hearth must not use: $bad")
        }
        // The one accessibility service allowed is Hearth's own Home/Apps-button redirect.
        val boundServices = Regex("<service\\b[^>]*>").findAll(text).map { it.value }
            .filter { Regex("BIND_(ACCESSIBILITY_SERVICE|NOTIFICATION_LISTENER_SERVICE)").containsMatchIn(it) }
            .filterNot { it.contains("BIND_ACCESSIBILITY_SERVICE") && it.contains("android:name=\"com.ST.Hearth.redirect.HomeRedirectService\"") }
            .toList()
        if (boundServices.isNotEmpty()) {
            throw GradleException("Merged manifest declares services Hearth must not have: $boundServices")
        }
    }
}

/** Fails the build if an APK carries native code: the target TV is 32-bit ARM only, and Hearth needs none. */
abstract class VerifyNoNativeLibs : DefaultTask() {
    @get:InputDirectory
    abstract val apkDir: DirectoryProperty

    @TaskAction
    fun verify() {
        val apks = apkDir.get().asFile.walk().filter { it.extension == "apk" }.toList()
        if (apks.isEmpty()) throw GradleException("No APK found in ${apkDir.get().asFile}")
        for (apk in apks) {
            ZipFile(apk).use { zip ->
                val libs = zip.entries().asSequence().map { it.name }.filter { it.startsWith("lib/") }.toList()
                if (libs.isNotEmpty()) throw GradleException("${apk.name} contains native libraries: $libs")
            }
        }
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val permissions = tasks.register<VerifyManifestPermissions>("verify${name}Permissions") {
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            appId.set(variant.applicationId)
        }
        val nativeLibs = tasks.register<VerifyNoNativeLibs>("verify${name}NoNativeLibs") {
            apkDir.set(variant.artifacts.get(SingleArtifact.APK))
        }
        tasks.matching { it.name == "check" }.configureEach { dependsOn(permissions, nativeLibs) }
    }
}

android {
    namespace = "com.ST.Hearth"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ST.Hearth"
        // Sony BRAVIA target runs Android TV 9 (API 28), 32-bit ARM.
        minSdk = 28
        // 35 keeps Back delivered as a key event (no predictive-back opt-in) on newer emulators.
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            isShrinkResources = true
            // Sideloaded over ADB, never published: debug-key signing lets it install over a debug build.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    packaging {
        resources {
            excludes += listOf("kotlin/**", "META-INF/*.version", "META-INF/*.kotlin_module", "DebugProbesKt.bin")
        }
    }
    lint {
        // minSdk 28 cannot be tested on an Apple Silicon emulator, so lint is the guard against newer APIs.
        error += listOf("NewApi", "InlinedApi")
        abortOnError = true
    }
}

dependencies {
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.dynamicanimation)
    testImplementation(libs.junit)
}
