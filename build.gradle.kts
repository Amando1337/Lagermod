import net.labymod.labygradle.common.internal.labymod.addon.model.AddonPermission

plugins {
    id("net.labymod.labygradle")
    id("net.labymod.labygradle.addon")
}

val versions = providers.gradleProperty("net.labymod.minecraft-versions").get().split(";")

group = "de.amando"
version = providers.environmentVariable("VERSION").getOrElse("2.16.0-beta.1")

labyMod {
    defaultPackageName = "de.amando.lagermod"

    minecraft {
        registerVersion(versions.toTypedArray()) {
            runs {
                getByName("client") {
                    // devLogin = true
                }
            }
        }
    }

    addonInfo {
        namespace = "kistenlagermod"
        displayName = "LagerMod"
        author = "Amando"
        description = "Lagerverwaltung für OPSUCHT: Kisten eintragen, Items finden, Bestand im Blick / Storage manager for OPSUCHT"
        minecraftVersion = "1.21.11<26.4"
        version = rootProject.version.toString()
        // Dateien: lager.json, Backups, Schematics. Internet: nur version.json lesen (Update-Hinweis)
        permission(AddonPermission.FILE_SYSTEM, AddonPermission.EXTERNAL_SERVERS_GET)
    }
}

subprojects {
    plugins.apply("net.labymod.labygradle")
    plugins.apply("net.labymod.labygradle.addon")

    group = rootProject.group
    version = rootProject.version

    extensions.findByType(JavaPluginExtension::class.java)?.apply {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

// Die Release-JAR wird aus der kleinen Versions-JAR (lagermod-<version>.jar, 1 KB) gebaut.
// Danach wird diese gelöscht, damit sich in build/libs nicht bei jeder Version eine ansammelt.
// Die fertige Datei heißt einfach lagermod.jar (statt lagermod-release.jar).
val versionJar = layout.buildDirectory.file("libs/${project.name}-${project.version}.jar")
val releaseJar = layout.buildDirectory.file("libs/${project.name}-release.jar")
val finalJar = layout.buildDirectory.file("libs/${project.name}.jar")
tasks.matching { it.name == "createReleaseJar" }.configureEach {
    doLast {
        versionJar.get().asFile.delete()
        val release = releaseJar.get().asFile
        if (release.exists()) {
            val target = finalJar.get().asFile
            target.delete()
            release.renameTo(target)
        }
    }
}
