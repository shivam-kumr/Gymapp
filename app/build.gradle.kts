import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}

android {
    namespace = "com.sculptflow.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sculptflow.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 17
        versionName = "1.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // The build for her phone: optimised like release (about 3 MB of code instead of 80 MB, so
        // it opens fast), but signed with the debug key the installed app already uses. Android only
        // updates an app in place, keeping its data, when the key is the same.
        create("phone") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// The domain module's models are immutable data classes, but they are compiled without the
// Compose compiler, so Compose treated every one as unstable and redrew whole lists (every
// exercise card when one set is ticked). This file tells it they are stable.
composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose-stability.conf"))
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.coil.compose)

    // Installs app/src/main/baseline-prof.txt on sideloaded builds, so dishé's own code starts
    // precompiled instead of interpreted (the first Train day switch was the slowest frame).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    // v0.9.0: home screen widget, Health Connect (read-only steps and sleep), progress photo camera.
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.health.connect.client)
    // Daily backup. Same version the widget library already brings in.
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.0")

    testImplementation(libs.junit4)
    testImplementation(libs.junit5.api)
    testRuntimeOnly(libs.junit5.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.robolectric)
    testImplementation("androidx.compose.ui:ui-test-junit4:1.7.0")
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

configurations.matching { !it.name.contains("release", ignoreCase = true) }.configureEach {
    resolutionStrategy {
        force(
            "androidx.compose.ui:ui-test:1.7.0",
            "androidx.compose.ui:ui-test-android:1.7.0",
            "androidx.compose.ui:ui-test-junit4:1.7.0",
            "androidx.compose.ui:ui-test-junit4-android:1.7.0",
            "androidx.compose.ui:ui-test-manifest:1.7.0",
            "androidx.test:annotation:1.0.1",
            "androidx.test:core:1.7.0",
            "androidx.test:monitor:1.8.0",
            "androidx.test:runner:1.5.2",
            "androidx.test.espresso:espresso-core:3.5.1",
            "androidx.test.espresso:espresso-idling-resource:3.5.1",
            "androidx.test.ext:junit:1.3.0",
            "androidx.test.ext:junit-ktx:1.2.1",
            "androidx.test.services:storage:1.6.0"
        )
    }
}

// Prevent parallel KSP tasks from racing on the shared Room schema export file
tasks.matching { it.name == "kspReleaseKotlin" }.configureEach {
    mustRunAfter("kspDebugKotlin")
}
