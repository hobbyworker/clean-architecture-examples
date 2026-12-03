plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

android {
    namespace = "com.example.todo.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

sqldelight {
    // Generates TodoDatabase and its typed queries from the SQL in src/main/sqldelight.
    databases {
        create("TodoDatabase") {
            packageName.set("com.example.todo.data.local")
        }
    }
}

dependencies {
    // The only layer this one may use. It does not know the presentation layer or the app.
    implementation(project(":domain"))

    implementation(libs.sqldelight.android.driver)
    implementation(libs.sqldelight.coroutines)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(testFixtures(project(":domain")))
    // The same SQL on this computer's SQLite through JDBC, so the tests need no Android device.
    testImplementation(libs.sqldelight.sqlite.driver)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}

tasks.withType<Test>().configureEach {
    // LiveServerTest runs only when TODO_SERVER_URL points at a server. The address is an input of the tests, and
    // with a server set they always run again: Gradle cannot tell that the server changed since the last run.
    val serverUrl = providers.environmentVariable("TODO_SERVER_URL").orElse("")
    inputs.property("todoServerUrl", serverUrl)
    environment("TODO_SERVER_URL", serverUrl.get())
    val againstServer = serverUrl.get().isNotEmpty()
    outputs.upToDateWhen { !againstServer }
}
