plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mochi.glass"
    compileSdk = 37

    defaultConfig {
        // RuntimeShader (AGSL) needs API 33. Same minimum as the InstaGlass reference.
        minSdk = 33
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Only dependency of the engine: JUnit for the JVM unit tests. No runtime dependencies.
    testImplementation("junit:junit:4.13.2")
}
