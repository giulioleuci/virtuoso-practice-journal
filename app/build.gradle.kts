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
        applicationId = "io.virtuoso"
        minSdk = 26
        targetSdk = 36
        versionCode = (providers.environmentVariable("BUILD_NUMBER").orNull ?: commits.get()).toInt()
        versionName = providers.gradleProperty("versionName").get()
        // -PStore, for builds a store hands out: it updates them, so the app does not offer GitHub's APK.
        buildConfigField("boolean", "STORE", "${providers.gradleProperty("Store").isPresent}")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        // The author's key, outside the repository: without it a release build fails, it is never signed with another.
        create("release") {
            storeFile = file(System.getProperty("user.home") + "/.chiavi/virtuoso.jks")
            storePassword = providers.gradleProperty("virtuosoKeyPassword").orNull
            keyAlias = "virtuoso"
            keyPassword = storePassword
        }
    }
    buildTypes {
        // Beside the installed app, never over it: device tests uninstall what they tested, and its data with it.
        debug { applicationIdSuffix = ".debug" }
        release {
            signingConfig = signingConfigs.getByName("release")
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
        // Parameters are ordered by how often they are given; 36 is the newest version the tests can run.
        disable += listOf("ObsoleteSdkInt", "ModifierParameter", "OldTargetApi")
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
