plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing comes only from the environment (tools/release.sh sources
// ~/Vaults/android/cyberssh-release.env); the key never enters the repo.
val releaseStoreFile = System.getenv("CYBERSSH_RELEASE_STORE_FILE")
val releaseStorePassword = System.getenv("CYBERSSH_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("CYBERSSH_RELEASE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("CYBERSSH_RELEASE_KEY_PASSWORD")
val releaseSigningValues = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
val releaseSigningConfigured = releaseSigningValues.all { !it.isNullOrBlank() }
val cybersshVersionCode = providers.gradleProperty("cybersshVersionCode").orNull?.toIntOrNull() ?: 2
val cybersshVersionName = providers.gradleProperty("cybersshVersionName").orNull ?: "0.2.0"
if (releaseSigningValues.any { !it.isNullOrBlank() } && !releaseSigningConfigured) {
    throw GradleException("Release signing requires all CYBERSSH_RELEASE_* environment variables.")
}

android {
    namespace = "dev.cybercore.cyberssh"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "dev.cybercore.cyberssh"
        minSdk = 26
        targetSdk = 36
        versionCode = cybersshVersionCode
        versionName = cybersshVersionName
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeType = "PKCS12"
            }
        }
    }
    buildTypes {
        release {
            if (releaseSigningConfigured) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    buildFeatures { compose = true }
    lint {
        warningsAsErrors = true
        // "A newer version exists" notices: updates are separate changes.
        informational += setOf("OldTargetApi", "AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
    packaging {
        resources.excludes += "META-INF/DEPENDENCIES"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("org.apache.sshd:sshd-core:2.20.0")
    implementation("org.apache.sshd:sshd-sftp:2.20.0")
    implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("androidx.concurrent:concurrent-futures:1.1.0")

    testImplementation("junit:junit:4.13.2")
}
