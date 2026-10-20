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
        mavenCentral()
    }
}

rootProject.name = "GanpanChange"

// Light hexagonal architecture (docs/IMPLEMENTATION_DESIGN.md §1.1):
//   :domain — pure Kotlin: models, rules, ports, application services
//   :app    — Android: adapters, UI, dependency wiring (AppContainer)
include(":domain")
include(":app")
