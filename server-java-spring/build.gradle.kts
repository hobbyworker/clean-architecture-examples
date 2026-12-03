plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    // JdbcClient and transactions only: the store opens SQLite itself, without Spring Boot's DataSource setup.
    implementation("org.springframework:spring-jdbc")
    implementation("org.xerial:sqlite-jdbc")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("com.tngtech.archunit:archunit-junit5:1.5.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// sqlite-jdbc loads its native library; Java 24 and later warn about that unless it is allowed.
val nativeAccess = "--enable-native-access=ALL-UNNAMED"

tasks.bootJar {
    archiveFileName = "todo-server.jar"
    manifest { attributes("Enable-Native-Access" to "ALL-UNNAMED") }
}

tasks.bootRun {
    jvmArgs(nativeAccess)
}

// `test` runs the JUnit tests; `layers` runs only the ArchUnit rules, which mise runs as a separate check.
tasks.test {
    useJUnitPlatform { excludeEngines("archunit") }
}

val layers = tasks.register<Test>("layers") {
    description = "Checks the dependency rule between the layers (ArchUnit)."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeEngines("archunit") }
}

tasks.check {
    dependsOn(layers)
}

tasks.withType<Test> {
    jvmArgs(nativeAccess)
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
