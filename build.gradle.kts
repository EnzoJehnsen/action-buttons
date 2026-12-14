import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.gradle.jvm.tasks.Jar

plugins {
    // This version must match the one in settings.gradle.kts
    id("org.jetbrains.kotlin.jvm") version "2.3.0"
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog") version "2.5.0"
}

group = "action-buttons-main"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}


dependencies {
    // Compile against the local JARs. They are embedded manually below,
    // so they must not be added to the runtime classpath as dependencies.
    testImplementation("junit:junit:4.13.2")

    intellijPlatform {
        // Target IntelliJ 2026.1
        intellijIdea("2026.1")

        // Stable Terminal API
        bundledPlugin("org.jetbrains.plugins.terminal")

        testFramework(TestFrameworkType.Platform)
    }
}


intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            // Matches the 2026.1 platform.
            sinceBuild = "261"
        }
    }
}

changelog {
    version.set("${project.version}")
    path.set("${project.projectDir}/CHANGELOG.md")
}