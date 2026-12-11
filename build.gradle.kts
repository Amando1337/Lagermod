plugins {
    id("net.labymod.labygradle")
    id("net.labymod.labygradle.addon")
}

val versions = providers.gradleProperty("net.labymod.minecraft-versions").get().split(";")

group = "de.amando"
version = providers.environmentVariable("VERSION").getOrElse("2.3.0-beta.2")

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
        minecraftVersion = "1.21.11<26.3"
        version = rootProject.version.toString()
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
