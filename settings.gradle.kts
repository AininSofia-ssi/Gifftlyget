pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Add this for ZEGOCLOUD
        maven { url = uri("https://storage.zego.im/maven")}
        maven { url = uri("https://www.jitpack.io") } // <- Add this line.
        mavenCentral()
    }
}

rootProject.name = "Gifftlyget"
include(":app")
 