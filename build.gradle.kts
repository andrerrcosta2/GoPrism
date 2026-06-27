plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.2.0"
    id("org.jetbrains.intellij.platform") version "2.10.2"
}

group = "lab.synktactics.extensions"
version = "0.1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    val useLocal = providers.gradleProperty("USE_LOCAL_IDE").orNull == "true"
    val golandPath = System.getenv("GOLAND_PATH")
    // --- IntelliJ / GoLand ---
    intellijPlatform {
        if (useLocal && golandPath != null) {
            local(golandPath)
        } else {
            // has a few bugs on using javax.swing i don't know what is
            goland("2025.2.2")
        }
        compatiblePlugin("org.jetbrains.plugins.go")
        bundledPlugin("org.jetbrains.plugins.go")
        testBundledPlugin("org.jetbrains.plugins.go")
        testBundledPlugin("com.intellij.modules.json")
        // Ensure Go plugin module dependencies are present in test runtime
        testBundledModules(
            "intellij.json.backend",
            "intellij.spellchecker",
            "intellij.platform.vcs.impl",
        )
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Plugin.Go)
    }

    // --- Kotlin stdlib (explicit, safer with version alignment) ---
    implementation(kotlin("stdlib"))

    // --- JUnit 4 (required for BasePlatformTestCase) ---
    testImplementation("junit:junit:4.13.2")

    // --- Mockito ---
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.2.1")
    testImplementation(kotlin("test"))
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "252.25557"
        }
        productDescriptor {
            code = "GO"
        }
        changeNotes = """
            <ul>
                <li>Initial public release.</li>
                <li>Added Go struct size, alignment, offset, and padding insights.</li>
                <li>Added layout views for offsets, memory ranges, heatmap, and raw structs.</li>
                <li>Added one-click struct field reordering to reduce padding.</li>
            </ul>
        """.trimIndent()
    }
}

tasks {
    withType<JavaCompile> {
        sourceCompatibility = "17"
        targetCompatibility = "17"
    }

    withType<org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask> {
        // Enable flow logging only for the dev sandbox IDE launched by Gradle.
        systemProperty("goprism.flowlog", "true")
    }

    test {
        // Force the IDE to enable these specific plugins
        systemProperty("idea.required.plugins.id", "org.jetbrains.plugins.go,lab.synktactics.extensions.goprism")

        // Optional: Increase logging to see WHY they were disabled
        systemProperty("idea.log.debug.categories", "#com.intellij.ide.plugins.PluginManager")
        testLogging {
            events("passed", "skipped", "failed")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)

        // Optional but recommended for modern Kotlin/IntelliJ APIs
        freeCompilerArgs.addAll(
            "-Xjvm-default=all"
        )
    }
}
