import com.android.build.api.variant.FilterConfiguration
import com.android.build.api.variant.impl.VariantOutputImpl
import java.util.Properties

plugins {
    alias(libs.plugins.bika.android.application)
    alias(libs.plugins.bika.android.application.compose)
    alias(libs.plugins.bika.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.shizq.bika"

    defaultConfig {
        // Unified build: separate applicationId so it can be installed next to
        // the user's existing official/compat BIKA without signature conflict.
        applicationId = "com.shizq.bika.unified"
        versionCode = 91
        versionName = "1.11.28"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) load(f.inputStream())
        }
        fun setting(name: String): String? = localProps.getProperty(name) ?: System.getenv(name)
        val storePath = setting("STORE_FILE")
        val storePasswordValue = setting("STORE_PASSWORD")
        val keyAliasValue = setting("KEY_ALIAS")
        val keyPasswordValue = setting("KEY_PASSWORD")
        // Signing is opt-in for source checkouts. Never commit a keystore.
        // Put absolute paths (or a root-relative path) in local.properties or
        // export STORE_FILE / STORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD.
        // Without them, debug uses Android's default debug keystore and release
        // is left unsigned (use your own secrets in CI for a release build).
        val signingReady = storePath != null &&
            storePasswordValue != null &&
            keyAliasValue != null &&
            keyPasswordValue != null &&
            rootProject.file(storePath).exists()
        if (signingReady) {
            create("keyStore") {
                storeFile = rootProject.file(storePath!!)
                storePassword = storePasswordValue
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("keyStore")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            signingConfig = signingConfigs.findByName("keyStore")
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = false
        }
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/license.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"
            excludes += "/META-INF/notice.txt"
            excludes += "/META-INF/ASL2.0"
        }
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters.find { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
            val suffix = when (abi) {
                "arm64-v8a" -> "_arm64-v8a"
                "armeabi-v7a" -> "_armeabi-v7a"
                else -> if (!abi.isNullOrEmpty()) "_$abi" else ""
            }
            (output as? VariantOutputImpl)?.outputFileName = "BIKA_v${output.versionName.get()}$suffix.apk"
        }
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.download)
    implementation(projects.core.domain)
    implementation(projects.core.logging)
    implementation(projects.core.ui)
    implementation(projects.sync.work)

    implementation(projects.feature.comicdetail)
    implementation(projects.feature.reader)
    implementation(projects.feature.settings)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material.iconsExtended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3.adaptive.navigation)
    implementation(libs.androidx.compose.material3.windowSizeClass)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    implementation(libs.androidx.lifecycle.viewModel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.savedstate.compose)
    implementation(libs.androidx.tracing.ktx)
    implementation(libs.androidx.window.core)
    implementation(libs.coil.kt)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.appcompat)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)

    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    implementation(libs.coil.compose)

    implementation(libs.reorderable)

    implementation(libs.flowredux)

    // 测试框架依赖：仅测试作用域，避免打进 release APK
    testImplementation(kotlin("test"))
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.androidx.compose.ui.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)

    // Compose UI 交互测试（instrumented）
    androidTestImplementation(libs.androidx.compose.ui.test)
    debugImplementation(libs.androidx.compose.ui.testManifest)
}

baselineProfile {
    // Don't build on every iteration of a full assemble.
    // Instead enable generation directly for the release build variant.
    automaticGenerationDuringBuild = false

    // Make use of Dex Layout Optimizations via Startup Profiles
    dexLayoutOptimization = true
}
