plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.mochi.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.mochi.app"
        minSdk = 33
        targetSdk = 36
        versionCode = 3
        versionName = "0.3.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
dependencies {
    implementation(project(":instagram-adapter"))
    implementation(project(":engine"))

    // Official AndroidX libraries: Compose UI + Material 3 and persistent Preferences DataStore.
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui:1.13.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.13.0")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    debugImplementation("androidx.compose.ui:ui-tooling:1.13.0")
    testImplementation("junit:junit:4.13.2")
}
