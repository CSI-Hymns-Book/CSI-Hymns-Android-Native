import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

val properties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    properties.load(localPropertiesFile.inputStream())
}

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

android {
    namespace = "com.reyzie.hymns"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.reyzie.hymns"
        minSdk = 26
        targetSdk = 36
        versionCode = 39
        versionName = "6.1.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        buildConfigField("String", "SUPABASE_URL", "\"${properties.getProperty("SUPABASE_URL", "")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${properties.getProperty("SUPABASE_ANON_KEY", "")}\"")
        buildConfigField("String", "POSTHOG_API_KEY", "\"${properties.getProperty("POSTHOG_API_KEY", "")}\"")
        buildConfigField("String", "POSTHOG_HOST", "\"${properties.getProperty("POSTHOG_HOST", "https://us.i.posthog.com")}\"")
        
        buildConfigField("String", "JIRA_URL", "\"${properties.getProperty("JIRA_URL", "")}\"")
        buildConfigField("String", "JIRA_EMAIL", "\"${properties.getProperty("JIRA_EMAIL", "")}\"")
        buildConfigField("String", "JIRA_API_TOKEN", "\"${properties.getProperty("JIRA_API_TOKEN", "")}\"")
        buildConfigField("String", "JIRA_PROJECT_KEY", "\"${properties.getProperty("JIRA_PROJECT_KEY", "")}\"")
        
        buildConfigField("String", "ADYEN_CLIENT_KEY", "\"${properties.getProperty("ADYEN_CLIENT_KEY", "test_CLIENTKEY_EXAMPLE")}\"")
        buildConfigField("String", "ADYEN_ENVIRONMENT", "\"${properties.getProperty("ADYEN_ENVIRONMENT", "TEST")}\"")
    }

    signingConfigs {
        create("release") {
            val storePath = keystoreProperties.getProperty("storeFile")
            if (!storePath.isNullOrBlank()) {
                // Resolve from the project root: CI writes a relative storeFile next to keystore.properties.
                val f = rootProject.file(storePath)
                if (f.exists()) {
                    storeFile = f
                    storePassword = keystoreProperties.getProperty("storePassword")
                    keyAlias = keystoreProperties.getProperty("keyAlias")
                    keyPassword = keystoreProperties.getProperty("keyPassword")
                }
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
        }
        release {
            isDebuggable = false
            val storePath = keystoreProperties.getProperty("storeFile")
            val hasValidKeystore = !storePath.isNullOrBlank() && rootProject.file(storePath).exists()
            if (hasValidKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    packaging {
        jniLibs {
            // AGP 8.5.1+ zip-aligns uncompressed native libs for 16 KB page-size devices.
            useLegacyPackaging = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    // Pin above BOM — 1.4.x hides expressive APIs; 1.5.0-alpha exposes ButtonGroup, FloatingToolbar, etc.
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.navigation)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.squareup.okhttp3)
    implementation(libs.google.gson)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.compose.auth)
    implementation(libs.supabase.compose.auth.ui)
    implementation(libs.supabase.storage)
    implementation(libs.play.services.cast.framework)
    implementation(libs.play.app.update)
    implementation(libs.play.app.update.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.analytics)
    implementation(libs.adyen.dropin)
    implementation(libs.androidx.browser)
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.0")
    implementation("androidx.mediarouter:mediarouter:1.8.1")
    // Not ktor-client-android: its engine closes a cancelled response on the cancelling thread, which crashes.
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("com.posthog:posthog-android:3.53.2")
    implementation(libs.coil.compose)
    implementation(libs.zxing.core) // draws the carol share QR codes
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    // Material 3 expressive components (FloatingToolbar, ButtonGroup, ToggleButton) still
    // require opt-in on 1.5.0-alpha; the BOM pins stable 1.4.x which hides these APIs.
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
        )
    }
}

// A release without the Supabase settings crashes at launch ("Supabase not initialized"), because
// they come from the git-ignored local.properties. Fail the build instead of shipping that.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        val missing = listOf("SUPABASE_URL", "SUPABASE_ANON_KEY")
            .filter { properties.getProperty(it).isNullOrBlank() }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Release build is missing ${missing.joinToString()} in local.properties. " +
                    "On Jenkins, add the csi-hymns-android-local-properties secret file credential."
            )
        }
    }
}

// CI: expose versionName / versionCode without grepping build files.
val ciVersionName = android.defaultConfig.versionName.orEmpty()
val ciVersionCode = android.defaultConfig.versionCode ?: 0
tasks.register("printCiVersion") {
    group = "ci"
    description = "Print VERSION_NAME and VERSION_CODE for Jenkins / CI scripts"
    doLast {
        println("VERSION_NAME=$ciVersionName")
        println("VERSION_CODE=$ciVersionCode")
    }
}