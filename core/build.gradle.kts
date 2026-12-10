import net.labymod.labygradle.common.extension.LabyModAnnotationProcessorExtension.ReferenceType

dependencies {
    labyProcessor()
    api(project(":api"))
}

labyModAnnotationProcessor {
    referenceType = ReferenceType.DEFAULT
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

// Der LabyMod-Launcher zeigt das Addon-Icon aus dem Feld "icon" in addon.json. LabyGradle hat dafür
// keine Einstellung, daher wird es nach dem Annotation-Processor ergänzt (wie bei OPSUCHT Chat).
tasks.named<JavaCompile>("compileJava") {
    doLast {
        val addonJson = destinationDirectory.get().file("addon.json").asFile
        if (addonJson.exists()) {
            val text = addonJson.readText().trimEnd()
            if (!text.contains("\"icon\"") && text.endsWith("}")) {
                addonJson.writeText(
                    text.dropLast(1) + ",\"icon\":\"assets/kistenlagermod/textures/icon.png\"}"
                )
            }
        }
    }
}
