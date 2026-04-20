import com.github.jengelman.gradle.plugins.shadow.ShadowPlugin
import net.kyori.indra.IndraPlugin
import net.kyori.indra.IndraPublishingPlugin
import org.jetbrains.dokka.gradle.DokkaTask
import java.net.URL

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.0.0"
    id("net.kyori.indra") version "3.1.3"
    id("net.kyori.indra.publishing") version "3.1.3"
    id("net.kyori.indra.license-header") version "3.1.3"
    id("com.github.johnrengelman.shadow") version "8.1.1"
    id("xyz.jpenilla.run-paper") version "2.3.0"
    id("com.github.ben-manes.versions") version "0.51.0"
    id("org.jetbrains.dokka") version "1.9.20"
}

group = "me.glaremasters"
version = "3.5.7.1"

base {
    archivesBaseName = "Guilds"
}

apply {
    plugin<ShadowPlugin>()
    plugin<IndraPlugin>()
    plugin<IndraPublishingPlugin>()
}

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") {
        content {
            includeGroup("org.bukkit")
            includeGroup("org.spigotmc")
        }
    }
    maven("https://oss.sonatype.org/content/groups/public/")
    maven("https://repo.aikar.co/content/groups/aikar/") {
        content { includeGroup("co.aikar") }
    }
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")

    maven("https://repo.codemc.org/repository/maven-public/") {
        content { includeGroup("org.codemc.worldguardwrapper") }
    }
    maven("https://repo.glaremasters.me/repository/public/") {
        metadataSources {
            mavenPom()
            artifact()
        }
    }
}

dependencies {
    implementation("co.aikar:acf-paper:0.5.1-SNAPSHOT")
    implementation("org.bstats:bstats-bukkit:3.0.2")
    implementation("co.aikar:taskchain-bukkit:3.7.2")
    implementation("org.codemc.worldguardwrapper:worldguardwrapper:1.1.9-SNAPSHOT")
    implementation("ch.jalu:configme:1.3.0")
    implementation("com.dumptruckman.minecraft:JsonConfiguration:1.1")
    implementation("com.github.cryptomorin:XSeries:11.2.0")
    implementation("net.kyori:adventure-platform-bukkit:4.3.3")
    implementation("dev.triumphteam:triumph-gui:3.1.10")
    implementation("com.zaxxer:HikariCP:4.0.3")
    implementation("org.jdbi:jdbi3-core:3.52.1")
    implementation("org.jdbi:jdbi3-sqlobject:3.52.1")
    implementation("org.mariadb.jdbc:mariadb-java-client:2.7.2")

    compileOnly("org.spigotmc:spigot-api:1.21-R0.1-SNAPSHOT")
    compileOnly("net.milkbowl:vault:1.7")
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.mojang:authlib:1.5.21")

    implementation("org.jetbrains.kotlin:kotlin-stdlib")
}

tasks.withType<DokkaTask>().configureEach {
    dokkaSourceSets {
        named("main") {
            moduleName.set("Guilds")

            includes.from(project.files(), "Module.md")

            sourceLink {
                localDirectory.set(projectDir.resolve("src"))
                remoteUrl.set(URL("https://github.com/guilds-plugin/Guilds/tree/master/src"))
                remoteLineSuffix.set("#L")
            }
        }
    }
}

tasks {
    build {
        dependsOn(named("shadowJar"))
    }

    indra {
        mitLicense()

        javaVersions {
            target(21)
        }

        github("guilds-plugin", "guilds") {
            publishing(true)
        }

        publishAllTo("guilds", "https://repo.glaremasters.me/repository/guilds/")
    }

    compileKotlin {
        kotlinOptions.javaParameters = true
        kotlinOptions.jvmTarget = "21"
    }

    compileJava {
        options.compilerArgs = listOf("-parameters")
    }

    runServer {
        minecraftVersion("1.21")
    }

    license {
        header.set(resources.text.fromFile(rootProject.file("LICENSE")))
        exclude("me/glaremasters/guilds/scanner/ZISScanner.java")
        exclude("me/glaremasters/guilds/updater/UpdateChecker.java")
        exclude("me/glaremasters/guilds/utils/PremiumFun.java")
        exclude("io/github/slimjar/app/builder/ApplicationBuilder.java")
        exclude("io/github/slimjar/resolver/data/Repository.java")
        exclude("io/github/slimjar/resolver/mirrors/SimpleMirrorSelector.java")
    }

    processResources {
        expand("version" to rootProject.version)
    }
}
