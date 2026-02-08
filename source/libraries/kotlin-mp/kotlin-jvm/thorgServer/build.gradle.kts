import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("buildlogic.kotlin-jvm")
    alias(libs.plugins.allOpen)
    alias(libs.plugins.ksp)
    alias(libs.plugins.micronautApplication)
    alias(libs.plugins.micronautAot)
    alias(libs.plugins.kotlinSerialization)
}

// Version managed in src/main/resources/version.txt - use version_bump.sh to update
version = file("src/main/resources/version.txt").readText().trim()
group = "thorgServer"

dependencies {
    // Core Micronaut annotation processor for Kotlin (required for KSP 2.x)
    ksp(libs.micronaut.inject.kotlin)
    ksp(libs.micronaut.http.validation)

    // Configure Micronaut Serialization (serde): Enables compile-time, reflection-free object mapping.
    // - The 'processor' (ksp) generates mapping code at build time based on @Serdeable annotations.
    // - The '-jackson' runtime library uses this generated code plus the Jackson library for low-level
    //   JSON parsing/generation, avoiding Jackson's slower runtime reflection for object binding.
    // Note: Versions managed by Micronaut Platform BOM (~2.15.x for Micronaut 4.9.1)
    ksp(libs.micronaut.serde.processor)
    implementation(libs.micronaut.serde.jackson)

    // KSP annotation processors for test source sets (required for Kotlin 2.x with Micronaut tests)
    kspTest(libs.micronaut.inject.kotlin)
    kspTest(libs.micronaut.http.validation)
    kspTest(libs.micronaut.serde.processor)

    /** https://mvnrepository.com/artifact/io.micronaut.kotlin/micronaut-kotlin-runtime */
    implementation(libs.micronaut.kotlin.runtime)

    // Reactor for SSE streaming (Flux/Sinks) - version managed by Micronaut Platform BOM
    implementation(libs.reactor.core)
    implementation(project(":asgardCore"))
    implementation(libs.asgard.build.config)
    implementation(libs.kotlin.reflect)
    // kotlin-stdlib-jdk8 is included automatically by Kotlin plugin
    implementation(libs.kotlin.coroutine.core)

    implementation(libs.jcommander)

    // https://mvnrepository.com/artifact/com.google.guava/guava
    implementation(libs.guava)

    implementation(libs.jackson.databind)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.jackson.datatype.jsr310)
    implementation(libs.jackson.dataformat.xml)

    implementation(libs.kotlinx.serialization.json)

    /** https://mvnrepository.com/artifact/io.micronaut/micronaut-http-client */
    compileOnly(libs.micronaut.http.client)
    runtimeOnly(libs.logback.classic)
    runtimeOnly(libs.jackson.module.kotlin)
    // Version managed by Micronaut Platform BOM
    runtimeOnly("org.yaml:snakeyaml")
    /** https://mvnrepository.com/artifact/io.micronaut/micronaut-http-client */
    testImplementation(libs.micronaut.http.client)
    testImplementation(project(":asgardTestTools"))
    testImplementation(project(":thorgCoreTestTools"))

    testImplementation(libs.mockk)

    // Kotest is used in main source code (e.g., ThorgServerMain.kt uses runBlocking)
    implementation(libs.kotest.framework.engine)
    implementation(libs.kotest.assertions.core)
    implementation(libs.kotest.runner.junit5)

    implementation(project(":thorgCore"))
    implementation(project(":thorgCoreShared"))
    implementation(project(":asgardGit"))
    implementation(libs.kotlinx.datetime)

    implementation(project(":kotlin-jvm:asgardCoreJVM"))
}


application {
   // There was an issue using default thorg server main class, so while this is set here
   // to appease the build As ':thorgServer:optimizedJitJarAll' needs this main class to be set,
   // we will also specify this value when we startup the server from Typescript/JavaScript code.
   mainClass.set("com.thorg.server.ThorgServerMain")
}

java {
    sourceCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
}

// Ensure KSP-generated source files are included in source sets (required for KSP 2.x)
kotlin.sourceSets.named("main") {
    kotlin.srcDir("build/generated/ksp/main/kotlin")
}

kotlin.sourceSets.named("test") {
    kotlin.srcDir("build/generated/ksp/test/kotlin")
}

// Include KSP-generated classes in the main runtime classpath (required for KSP 2.x with Micronaut)
tasks.named<JavaExec>("run") {
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/classes"))
}

tasks.withType<Test>().configureEach {
    // Add KSP-generated test classes to the classpath (required for KSP 2.x)
    classpath += files(layout.buildDirectory.dir("generated/ksp/test/classes"))
    // Add KSP-generated test resources to the classpath (required for KSP 2.x)
    classpath += files(layout.buildDirectory.dir("generated/ksp/test/resources"))
    // Add KSP-generated main classes to the classpath (required for KSP 2.x with Micronaut HTTP clients)
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/classes"))
    // Add KSP-generated main resources to the classpath (required for KSP 2.x - contains bean introspections)
    classpath += files(layout.buildDirectory.dir("generated/ksp/main/resources"))
    // Ensure main resources are available (contains Micronaut bean definitions)
    classpath += files(layout.buildDirectory.dir("resources/main"))
}

// Include KSP-generated classes and resources in all JAR tasks (required for KSP 2.x)
tasks.withType<Jar>().configureEach {
    from(files(layout.buildDirectory.dir("generated/ksp/main/classes")))
    from(files(layout.buildDirectory.dir("generated/ksp/main/resources")))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    // Preserve Multi-Release JAR attribute required by Lucene 9.12.3+
    // Lucene uses version-specific implementations in META-INF/versions/{19,20,21}/
    // Without this attribute, Java 9+ (including 17, 21, etc.) cannot properly handle multi-release JARs
    // and will fail with: LinkageError: MemorySegmentIndexInputProvider is missing in Lucene JAR file
    manifest {
        attributes("Multi-Release" to "true")
    }
}


graalvmNative.toolchainDetection.set(false)
micronaut {
    runtime("netty")
    testRuntime("junit5")
    processing {
        incremental(true)
        annotations("com.thorg.server.*", "com.thorg.serverClient.*", "com.thorg.serverInterface.data.*")
    }
    // Override Micronaut Framework version to 4.9.3 for KSP 2 support
    // Gradle Plugin remains at 4.5.5 (from libs.versions.toml)
    version.set("4.9.3")
    aot {
        // Please review carefully the optimizations enabled below
        // Check https://micronaut-projects.github.io/micronaut-aot/latest/guide/ for more details

        // enabling optimizeServiceLoading does not appear to improve server load time
        // [optimization-benchmarks](thorg://notes/nqjlsykiu40ht92cc22nizh)
        optimizeServiceLoading.set(false)
        convertYamlToJava.set(false)
        // precomputeOperations disabled to prevent [too-many-env-variables](thorg://notes/1ezz4w4hc8iwe849d2daty1)
        precomputeOperations.set(false)
        cacheEnvironment.set(true)
        optimizeClassLoading.set(true)
        deduceEnvironment.set(true)
        optimizeNetty.set(true)
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jvm.get()))
    }
}

// Kotlin compiler configuration for thorgServer
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        // Opt-in to experimental kotlin.time API used by MainStartTimeMark
        freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        // Required for Micronaut Serde to preserve parameter names at runtime
        // Without this, deserialization of JSON to Kotlin data classes fails
        javaParameters.set(true)
    }
}