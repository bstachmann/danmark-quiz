import com.github.gradle.node.npm.task.NpmTask

plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    id("com.github.node-gradle.node") version "7.1.0"
    application
}

group = "dk.quiz"
version = "0.1.0"

repositories {
    mavenCentral()
}

val ktorVersion = "3.6.2"
val logbackVersion = "1.6.8"
val serializationVersion = "1.13.0"
val commonmarkVersion = "0.33.0"

dependencies {
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-sse-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktorVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:$serializationVersion")
    implementation("org.commonmark:commonmark:$commonmarkVersion")
    implementation("ch.qos.logback:logback-classic:$logbackVersion")

    testImplementation("io.ktor:ktor-server-test-host-jvm:$ktorVersion")
    testImplementation("io.ktor:ktor-client-content-negotiation-jvm:$ktorVersion")
    testImplementation(kotlin("test-junit5"))
}

sourceSets {
    main {
        resources {
            // Allow placing question images directly next to Question.kt in each question package
            srcDir("src/main/kotlin")
            exclude("**/*.kt")
        }
    }
}

tasks.processResources {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

application {
    mainClass.set("dk.quiz.ApplicationKt")
}

kotlin {
    jvmToolchain(25)
}

tasks.test {
    useJUnitPlatform()
}

val staticSiteProjectDir = layout.projectDirectory.dir("static-site")
val staticSiteContentDir = layout.buildDirectory.dir("generated/static-site-content")
val staticSiteOutputDir = layout.buildDirectory.dir("static-site")

node {
    version.set("22.14.0")
    download.set(true)
    workDir.set(layout.buildDirectory.dir("nodejs"))
    npmWorkDir.set(layout.buildDirectory.dir("npm"))
    nodeProjectDir.set(staticSiteProjectDir.asFile)
}

val compileStaticSiteTypeScript = tasks.register<NpmTask>("compileStaticSiteTypeScript") {
    group = "build"
    description = "Compiles the single-user quiz TypeScript logic into JavaScript."
    dependsOn(tasks.npmInstall)
    args.set(listOf("run", "build"))
    inputs.files(
        staticSiteProjectDir.file("package.json"),
        staticSiteProjectDir.file("tsconfig.json"),
    )
    inputs.dir(staticSiteProjectDir.dir("src"))
    outputs.dir(staticSiteProjectDir.dir("dist"))
}

val testStaticSiteTypeScript = tasks.register<NpmTask>("testStaticSiteTypeScript") {
    group = "verification"
    description = "Runs unit tests for the TypeScript single-user quiz engine."
    dependsOn(tasks.npmInstall)
    args.set(listOf("test"))
    inputs.files(
        staticSiteProjectDir.file("package.json"),
        staticSiteProjectDir.file("tsconfig.test.json"),
    )
    inputs.dir(staticSiteProjectDir.dir("src"))
    inputs.dir(staticSiteProjectDir.dir("test"))
}

val generateStaticSiteContent = tasks.register<JavaExec>("generateStaticSiteContent") {
    group = "build"
    description = "Generates static question metadata JSON, images, styles, and attribution page."
    dependsOn(tasks.named("classes"))
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("dk.quiz.staticgen.StaticSiteGeneratorKt")
    args("--output", staticSiteContentDir.get().asFile.absolutePath)
    inputs.dir("src/main/kotlin/dk/quiz/questions")
    inputs.file("src/main/resources/static/shared/styles.css")
    outputs.dir(staticSiteContentDir)
}

val generateStaticSite = tasks.register<Sync>("generateStaticSite") {
    group = "build"
    description = "Produces the complete static GitHub Pages quiz site in build/static-site."
    dependsOn(generateStaticSiteContent, compileStaticSiteTypeScript)
    into(staticSiteOutputDir)
    from(generateStaticSiteContent)
    from(staticSiteProjectDir.dir("public"))
    from(compileStaticSiteTypeScript) {
        into("assets/js")
    }
}

tasks.named("check") {
    dependsOn(testStaticSiteTypeScript)
}
