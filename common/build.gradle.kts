plugins {
    id("net.fabricmc.fabric-loom")
    java
}

repositories {
    mavenCentral()
}

dependencies {
    add("minecraft", "com.mojang:minecraft:${rootProject.ext["minecraft_version"]}")

    // For @Environment annotations
    compileOnly("xland.mcmodbridge:fabric-distmarker:0.1.0")

    api("xland.mcmod:enchlevel-langpatch:3.9.1")
    api("net.fabricmc:sponge-mixin:${rootProject.ext["mixin_version"]}")
    api("io.github.llamalad7:mixinextras-common:${rootProject.ext["mixin_extras_version"]}")

    compileOnly("org.jetbrains:annotations:26.1.0")
}

sourceSets {
    main {
        resources.srcDir("src/generated/resources")
        java.srcDir("src/generated/java")
    }
}