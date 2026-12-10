pluginManagement {
    repositories {
        google()
        maven {
            url = uri("https://repo.maven.apache.org/maven2")
        }
        maven {
            url = uri("http://repo1.maven.org/maven2")
            isAllowInsecureProtocol = true
        }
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

rootProject.name = "Gclean"
include(":app")
