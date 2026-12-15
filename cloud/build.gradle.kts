plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.ktor)
}

group = "org.droidhubworld.videomaker"
version = "1.0.0"
application {
    mainClass = "org.droidhubworld.videomaker.cloud.CloudAppKt"
}

// `./gradlew :cloud:run` ka working folder project ka root ho, taaki `CLOUD_DATA=./cloud-data` wahi folder dikhe jahan data hai
// (warna Gradle `cloud/` me chalata hai aur khali cloud-data dekhta hai).
tasks.named<JavaExec>("run") { workingDir = rootProject.projectDir }

dependencies {
    implementation(libs.logback)
    implementation(libs.postgresql)
    implementation(libs.hikari)
    implementation(libs.ktor.serverCore)
    implementation(libs.ktor.serverNetty)
    implementation(libs.ktor.serverPartialContent)
    implementation(libs.ktor.serverAutoHead)
    implementation(libs.ktor.serverWebsockets)
    implementation(libs.ktor.serializationJson)
    testImplementation(libs.ktor.serverTestHost)
    testImplementation(libs.ktor.clientWebsockets)
    testImplementation(libs.kotlin.testJunit)
}
