import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(libs.compose.foundation)   // Finder se file daalna
    implementation(project(":app:shared"))
    implementation(project(":server")) // desktop app apna server khud chalata hai

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    testImplementation(libs.kotlin.testJunit)
}

// `run` ke liye Tools ka rasta `local.properties` (git me nahi) ki `videomaker.tools` se; terminal ka VIDEOMAKER_TOOLS ho to wahi.
// Sirf development ke liye: DMG me ye kahin nahi jata.
val devTools: String? = providers.environmentVariable("VIDEOMAKER_TOOLS").orNull
    ?: providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull
        ?.let { text -> Properties().apply { load(text.reader()) }.getProperty("videomaker.tools") }
tasks.withType<JavaExec>().configureEach { devTools?.trim()?.takeIf { it.isNotEmpty() }?.let { environment("VIDEOMAKER_TOOLS", it) } }

compose.desktop {
    application {
        mainClass = "com.jugnuclip.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "JugnuClip"
            packageVersion = "1.0.0"
            // Installer me sirf chuni hui Java modules jati hain: ye na hon to bani hui app me login, cloud aur log bhejna
            // `NoClassDefFoundError: java/net/http/HttpClient` se tootte hain (gradle `run` me nahi dikhta). Soochi: `suggestRuntimeModules`.
            modules("java.instrument", "java.management", "java.naming", "java.net.http", "jdk.jfr", "jdk.unsupported")
            macOS {
                iconFile.set(project.file("icons/JugnuClip.icns"))
                bundleID = "com.jugnuclip.app"
                infoPlist { extraKeysRawXml = "<key>NSMicrophoneUsageDescription</key><string>Voiceover record karne ke liye mic chahiye.</string>" }
                // Hastakshar aur notarization tabhi jab Apple Developer khata ho aur ye env set hon (docs/RUN.md me tareeqa).
                // Env na ho to normal (bina hastakshar ka) DMG banta hai.
                System.getenv("APPLE_SIGN_IDENTITY")?.takeIf { it.isNotBlank() }?.let { id ->
                    signing { sign.set(true); identity.set(id) }
                    val apple = System.getenv("APPLE_ID"); val pass = System.getenv("APPLE_APP_PASSWORD"); val team = System.getenv("APPLE_TEAM_ID")
                    if (!apple.isNullOrBlank() && !pass.isNullOrBlank() && !team.isNullOrBlank())
                        notarization { appleID.set(apple); password.set(pass); teamID.set(team) }
                }
            }
        }
    }
}
