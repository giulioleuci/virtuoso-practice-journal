plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

/** Commit count (monotonic): Android refuses to install a build with a lower number over a newer one. */
val commits = providers.exec { commandLine("git", "rev-list", "--count", "HEAD") }.standardOutput.asText.map { it.trim() }

android {
    namespace = "com.virtuoso.practicejournal"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        // The React Native app's id, database files and signing key: this build updates it in place, data included.
        applicationId = "com.virtuoso.practicejournal.rn"
        minSdk = 26
        targetSdk = 36
        versionCode = (providers.environmentVariable("BUILD_NUMBER").orNull ?: commits.get()).toInt()
        versionName = providers.gradleProperty("versionName").get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        // The machine's debug key, as every release so far: Android refuses an update signed with another one.
        getByName("debug") { storeFile = file(System.getProperty("user.home") + "/.android/debug.keystore") }
    }
    buildTypes {
        // Beside the installed app, never over it: device tests uninstall what they tested, and its data with it.
        debug { applicationIdSuffix = ".debug" }
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
    sourceSets { getByName("androidTest") { resources.directories += "src/test/resources" } }
    lint {
        warningsAsErrors = true
        // The icon is the one of the web app, untouched; parameters are ordered by how often they are given; 36 is the newest version the tests can run.
        disable += listOf("IconLauncherShape", "MonochromeLauncherIcon", "ObsoleteSdkInt", "ModifierParameter", "OldTargetApi")
    }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.maxHeapSize = "1536m" } } }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.navigation3.ui)
    implementation(libs.splashscreen)
    implementation(libs.sqlite.bundled)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.sqlite.bundled.jvm)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.junit)
}
