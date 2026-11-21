import com.android.build.api.artifact.SingleArtifact

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Fails the build if the merged manifest asks for anything beyond Hearth's own (internal) permission.
 * This keeps "local-only, no ad-ware" provable: no INTERNET, no privileged or signature permissions.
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
        val allowed = setOf("${appId.get()}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        val bad = declared.filter { it !in allowed }
        if (bad.isNotEmpty()) {
            throw GradleException("Merged manifest requests permissions Hearth must not use: $bad")
        }
    }
}

androidComponents {
    onVariants { variant ->
        val verify = tasks.register<VerifyManifestPermissions>("verify${variant.name.replaceFirstChar { it.uppercase() }}Permissions") {
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            appId.set(variant.applicationId)
        }
        tasks.matching { it.name == "check" }.configureEach { dependsOn(verify) }
    }
}

android {
    namespace = "com.ST.Hearth"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ST.Hearth"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
