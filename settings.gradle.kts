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
        // FreeReflection (dependensi engine BlackBox) diterbitkan lewat JitPack.
        maven { url = uri("https://www.jitpack.io") }
    }
}
rootProject.name = "freespace"
include(":app")
include(":support32")
include(":core-engine")
// Engine virtualisasi BlackBox (vendored dari ALEX5402/NewBlackbox).
include(":Bcore")
include(":black-reflection")
include(":compiler")
