pluginManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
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

rootProject.name = "VHANZ-Unparalleled"
include(":app")
include(":mojoengine")

include(":mojoexec:jni_bindings")
include(":glfw:jni_bindings")
include(":sdl:jni_bindings")
project(":mojoexec:jni_bindings").projectDir = file("../MojoLauncher-upstream/mojoexec/jni_bindings")
project(":glfw:jni_bindings").projectDir = file("../MojoLauncher-upstream/glfw/jni_bindings")
project(":sdl:jni_bindings").projectDir = file("../MojoLauncher-upstream/sdl/jni_bindings")
