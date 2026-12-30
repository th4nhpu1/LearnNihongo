plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

// The lesson compiler on the PC: ./gradlew :core:lesson --args="check lessons/bai-02.txt"
tasks.register<JavaExec>("lesson") {
    group = "content"
    description = "Checks or bundles a lesson file, or prints the prompt for writing one."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("app.learnnihongo.core.lessonpack.CliKt")
    jvmArgs("-Dfile.encoding=UTF-8")
    maxHeapSize = "256m"
}

tasks.test {
    // The real content lives in the app module; rerun the tests when it changes.
    inputs.files(fileTree("../app/src/main/assets/content")).withPropertyName("content")
    inputs.files(fileTree("../app/src/main/assets/kanjidata")).withPropertyName("kanjidata")
    inputs.files(fileTree("../../lessons")).withPropertyName("lessons")
    inputs.files(fileTree("../app/src/main/assets/exams")).withPropertyName("exams")
    testLogging { showStandardStreams = true; events("skipped", "failed") }
}
