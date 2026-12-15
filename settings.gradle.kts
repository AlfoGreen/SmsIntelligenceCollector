pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SmsIntelligenceCollector"

include(":app")
include(":core")
include(":feature-dashboard")
include(":feature-messages")
include(":feature-senders")
include(":feature-classification")
include(":feature-export")
include(":feature-settings")
include(":feature-sync")