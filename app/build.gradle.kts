import java.util.Properties

plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("androidx.room")
}

val localProperties = Properties().apply {
    rootProject.file("local.properties")
        .takeIf { it.isFile }
        ?.inputStream()
        ?.use(::load)
}

fun signingValue(name: String): String? = providers.gradleProperty(name)
    .orElse(providers.environmentVariable(name))
    .orNull
    ?.takeIf(String::isNotBlank)

val releaseStorePath = signingValue("ANITABI_STORE_FILE")
val releaseStorePassword = signingValue("ANITABI_STORE_PASSWORD")
val releaseKeyAlias = signingValue("ANITABI_KEY_ALIAS")
val releaseKeyPassword = signingValue("ANITABI_KEY_PASSWORD")
val releaseSigningValues = listOf(
    releaseStorePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
)
val releaseSigningReady = releaseSigningValues.all { it != null }
// Every key for a route or map service is typed in by the user and lives on the phone only. This one
// is the exception: AMap's location SDK takes a key bound to this package and its signing certificate,
// so only whoever signs the APK can apply for it, and it is no secret once shipped. Builds without it
// leave AMap location switched off.
val amapApiKey = (
    signingValue("ANITABI_AMAP_API_KEY")
        ?: localProperties.getProperty("ANITABI_AMAP_API_KEY")
    ).orEmpty().trim()
require(amapApiKey.isEmpty() || Regex("[0-9A-Za-z]{16,64}").matches(amapApiKey)) {
    "ANITABI_AMAP_API_KEY must be an AMap Android key"
}
val discoveryProfiling = providers.gradleProperty("ANITABI_DISCOVERY_PROFILING").orNull == "true"
val draftRecoveryFixture = providers.gradleProperty("ANITABI_DRAFT_RECOVERY_FIXTURE").orNull == "true"
// Debug builds are signed with another key, so a release can never replace them; they check for
// updates only when asked in Settings, unless this is set for a local test of the automatic path.
val autoUpdateInDebug = providers.gradleProperty("ANITABI_AUTO_UPDATE").orNull == "true"
// Profiling builds stay the build under test: no GitHub check or download at launch.
val autoUpdateInRelease = !discoveryProfiling
if (releaseSigningValues.any { it != null } && !releaseSigningReady) {
    throw GradleException("Release signing requires all four ANITABI_* signing values")
}
val releaseStoreFile = releaseStorePath?.let(::file)?.canonicalFile
if (releaseStoreFile != null) {
    require(!releaseStoreFile.toPath().startsWith(rootProject.projectDir.canonicalFile.toPath())) {
        "The release keystore must be stored outside the project workspace"
    }
}

android {
    namespace = "cn.anitabi.navigator"
    compileSdk = 37

    defaultConfig {
        // Only the installed identity differs from the official app; the namespace stays the same so
        // that its changes keep merging.
        applicationId = "cn.anitabi.navigator.community"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "cn.anitabi.navigator.TestAnitabiRunner"
        buildConfigField("boolean", "DISCOVERY_PROFILING", discoveryProfiling.toString())
        buildConfigField("boolean", "DRAFT_RECOVERY_FIXTURE", "false")
        // The official app's measurement build is not carried over; the code that asks for it is.
        buildConfigField("boolean", "DISCOVERY_MEASUREMENT", "false")
        buildConfigField("boolean", "AUTO_UPDATE", autoUpdateInRelease.toString())
        buildConfigField("boolean", "AMAP_API_KEY_CONFIGURED", amapApiKey.isNotEmpty().toString())
        manifestPlaceholders["AMAP_API_KEY"] = amapApiKey
        manifestPlaceholders["DISCOVERY_PROFILING"] = discoveryProfiling.toString()
    }

    signingConfigs {
        if (releaseSigningReady) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            buildConfigField("boolean", "DRAFT_RECOVERY_FIXTURE", draftRecoveryFixture.toString())
            buildConfigField("boolean", "AUTO_UPDATE", autoUpdateInDebug.toString())
            manifestPlaceholders["DRAFT_RECOVERY_FIXTURE"] = draftRecoveryFixture.toString()
            manifestPlaceholders["DEBUG_APPLICATION_NAME"] = if (draftRecoveryFixture)
                "cn.anitabi.navigator.recovery.PlannerRecoveryApplication" else "cn.anitabi.navigator.AnitabiApplication"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    sourceSets.getByName("androidTest").assets.directories.add("$projectDir/schemas")
}

gradle.taskGraph.whenReady {
    val requestsReleaseArtifact = allTasks.any { task ->
        task.project == project && task.name in setOf("assembleRelease", "bundleRelease", "packageRelease")
    }
    if (requestsReleaseArtifact && !releaseSigningReady) {
        throw GradleException(
            "Release signing is not configured. Keep the keystore outside the workspace and set ANITABI_* values.",
        )
    }
    if (requestsReleaseArtifact && draftRecoveryFixture) {
        throw GradleException("The draft recovery fixture is restricted to dedicated Debug test artifacts")
    }
    if (
        requestsReleaseArtifact &&
        !rootProject.file("app/src/main/assets/approved_regions/territory_regions_v1.json").isFile
    ) {
        throw GradleException("Release builds require the approved territory region asset and review evidence.")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")

    implementation(composeBom)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.navigation:navigation-compose:2.10.1")
    implementation("androidx.compose.material3.adaptive:adaptive:1.3.0")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    implementation("io.coil-kt.coil3:coil-compose:3.5.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.5.0")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    // The plain android-sdk artifact renders with Vulkan only and crashes on devices without it.
    implementation("org.maplibre.gl:android-sdk-opengl:13.0.2")
    implementation("com.google.android.gms:play-services-location:21.4.0")
    implementation("com.amap.api:location:11.3.101")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

    ksp("androidx.room:room-compiler:2.8.4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.4.0")
    testImplementation("com.squareup.okhttp3:okhttp-tls:5.4.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("com.squareup.okhttp3:okhttp-tls:5.4.0")
    androidTestImplementation("androidx.room:room-testing:2.8.4")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}

room {
    schemaDirectory("$projectDir/schemas")
}
