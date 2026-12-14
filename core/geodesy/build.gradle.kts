plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Czysty moduł Kotlin/JVM: rdzeń obliczeń geodezyjnych bez zależności od Androida.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
