plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.elfred.bacasable"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.elfred.bacasable"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-phase0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Signing config release : keystore décodé à partir du secret BASE64 en CI.
    // Si les secrets sont absents (dev local), aucune config release n'est créée
    // (release reste unsigned, debug garde la clé de debug par défaut).
    if (providers.environmentVariable("SIGNING_KEYSTORE_PASSWORD").isPresent &&
        providers.environmentVariable("SIGNING_KEYSTORE_BASE64").isPresent) {
        signingConfigs {
            create("release") {
                val keystoreFile = java.io.File.createTempFile("bacasable-keystore", ".jks").apply {
                    writeBytes(
                        providers.environmentVariable("SIGNING_KEYSTORE_BASE64").get()
                            .toByteArray()
                    )
                }
                storeFile(keystoreFile)
                storePassword(providers.environmentVariable("SIGNING_KEYSTORE_PASSWORD").get())
                keyAlias(providers.environmentVariable("SIGNING_KEY_ALIAS").get())
                keyPassword(providers.environmentVariable("SIGNING_KEY_PASSWORD").get())
            }
        }
    }

    buildTypes {
        // En CI (secrets présents) : le debug et le release sont signés avec la
        // même clé release, afin que les mises à jour in-app s'installent.
        debug {
            if (providers.environmentVariable("SIGNING_KEYSTORE_PASSWORD").isPresent) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (providers.environmentVariable("SIGNING_KEYSTORE_PASSWORD").isPresent) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    debugImplementation(libs.androidx.ui.tooling)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    implementation(libs.kotlinx.coroutines.android)

    implementation(project(":core-profile"))
    implementation(project(":core-analysis"))
    implementation(project(":core-network"))
    implementation(project(":core-data"))

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
