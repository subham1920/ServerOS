plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

group = "net.serveros"
version = "0.1.0-SNAPSHOT"
description = "ServerOS - Modern, Modular Minecraft Server Administration & QoL Platform"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "jitpack"
        url = uri("https://jitpack.io")
    }
}

dependencies {
    // Paper 26.2 API (Pinned Stable Build)
    compileOnly("io.papermc.paper:paper-api:26.2.build.112-stable")

    // LuckPerms API 5.5
    compileOnly("net.luckperms:api:5.5")

    // Vault API 1.7 (exclude legacy transitive Bukkit dependency)
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") {
        exclude(group = "org.bukkit", module = "bukkit")
    }

    // bStats Metrics (Shaded and relocated)
    implementation("org.bstats:bstats-bukkit:3.2.1")

    // Testing Suite
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.27.3")
    testImplementation("org.mockito:mockito-core:5.15.2")
    testImplementation("org.mockito:mockito-junit-jupiter:5.15.2")
    testImplementation("io.papermc.paper:paper-api:26.2.build.112-stable")
    testImplementation("net.luckperms:api:5.5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing"))
    }

    test {
        useJUnitPlatform()
        systemProperty("net.bytebuddy.experimental", "true")
        jvmArgs("-XX:+EnableDynamicAgentLoading")
        testLogging {
            events("passed", "skipped", "failed")
        }
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveBaseName.set("ServerOS")
        archiveClassifier.set("")
        relocate("org.bstats", "net.serveros.libs.bstats")
    }

    build {
        dependsOn(shadowJar)
    }

    processResources {
        val props = mapOf(
            "version" to project.version.toString(),
            "description" to project.description.toString(),
            "apiVersion" to "26.2"
        )
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
