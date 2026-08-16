pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "background-audit-testapp"

// Local integration (edit source, rebuild instantly, no publish step) — uncomment this
// and the matching dependencySubstitution is picked up automatically by the coordinate
// declared in app/build.gradle.kts. Switch app/build.gradle.kts's dependency line to
// match when toggling between these two.
// includeBuild("../background-audit") {
//     dependencySubstitution {
//         substitute(module("io.github.crazyvibes:background-audit")).using(project(":background-audit"))
//     }
// }

include(":app")
