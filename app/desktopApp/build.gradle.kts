import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":server")) // desktop app apna server khud chalata hai

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.jugnuclip.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "JugnuClip"
            packageVersion = "1.0.0"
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
