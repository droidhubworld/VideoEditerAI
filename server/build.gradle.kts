plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.ktor)
}

group = "com.jugnuclip.app"
version = "1.0.0"
application {
    mainClass = "com.jugnuclip.app.ApplicationKt"
}

// Sound effects root ke `assets/` me hain: yahi folder Android app bhi leta hai
sourceSets.main { resources.srcDir(rootProject.file("assets")) }

dependencies {
    api(project(":core"))
    implementation(libs.logback)
    implementation(libs.ktor.serverCore)
    implementation(libs.ktor.serverNetty)
    implementation(libs.ktor.serverSse)
    implementation(libs.ktor.serverCors)
    implementation(libs.ktor.serverPartialContent)
    implementation(libs.ktor.serializationJson)
    testImplementation(libs.ktor.serverTestHost)
    testImplementation(libs.kotlin.testJunit)
}

// DMG banate waqt VIDEOMAKER_CLOUD_URL env se cloud ka pata ऐप ke andar band ho jata hai (user ko bharna nahi padta).
val generateCloudUrl = tasks.register("generateCloudUrl") {
    val cloudUrlDir = layout.buildDirectory.dir("generated/cloudurl")
    // Pehle asli env variable VIDEOMAKER_CLOUD_URL; na ho to server/.env.<mode> (mode = VIDEOMAKER_ENV, default local)
    val mode = providers.environmentVariable("VIDEOMAKER_ENV").orElse("local").map { it.trim().lowercase() }
    val fromFile = providers.fileContents(layout.projectDirectory.file(mode.map { ".env.$it" })).asText.orElse("").map { txt ->
        txt.lineSequence().map { it.trim().removePrefix("export ").trim() }.firstOrNull { it.startsWith("VIDEOMAKER_CLOUD_URL=") }
            ?.substringAfter("=")?.substringBefore(" #")?.trim()?.trim('"', '\'').orEmpty()
    }
    val url = providers.environmentVariable("VIDEOMAKER_CLOUD_URL").orElse(fromFile)
    // DMG/installer banate waqt localhost ka pata kabhi nahi bandhna chahiye
    val packaging = gradle.startParameter.taskNames.any { it.substringAfterLast(':').startsWith("package", ignoreCase = true) }
    inputs.property("url", url)
    outputs.dir(cloudUrlDir)
    doLast {
        val u = url.get().trim().trimEnd('/')
        val local = Regex("https?://(localhost|127\\.0\\.0\\.1|\\[::1\\])(:\\d+)?").matches(u)
        if (u.isNotEmpty()) require(u.startsWith("https://") || local) { "VIDEOMAKER_CLOUD_URL https:// se shuru hona chahiye (sirf localhost par http chalta hai): $u" }
        if (packaging && (u.isEmpty() || local))
            throw GradleException("DMG/installer ke liye cloud ka asli https:// pata chahiye (abhi: '$u'). Chalao: VIDEOMAKER_ENV=production ./gradlew :app:desktopApp:packageDmg  (server/.env.production me pata bhar do)")
        cloudUrlDir.get().asFile.apply { mkdirs() }.resolve("cloud_url.txt").writeText(u)
    }
}
sourceSets.main { resources.srcDir(generateCloudUrl) }

tasks.test {
    environment.remove("VIDEOMAKER_CLOUD_URL") // tests me bandha pata ya env asar na kare
    // Tests aapke asli Tools/settings ko kabhi na chhuyein
    val home = layout.buildDirectory.dir("test-home").get().asFile
    environment("VIDEOMAKER_HOME", home.path)
    environment("VIDEOMAKER_TOOLS", File(home, "Tools").path)
    environment("VIDEOMAKER_ROOT", File(home, "Workspace").path)
    environment("VIDEOMAKER_SECRET_STORE", "file")
}
