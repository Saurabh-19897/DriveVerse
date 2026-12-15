import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localConfiguration = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun localValue(name: String, fallback: String = ""): String {
    val buildOverride = providers.gradleProperty(name)
        .orNull
        ?.trim()
        ?.takeIf(String::isNotEmpty)
    if (buildOverride != null) return buildOverride

    val environmentName = name
        .replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
        .replace('.', '_')
        .uppercase()
    return sequenceOf(name, environmentName)
        .mapNotNull { localConfiguration.getProperty(it)?.trim()?.takeIf(String::isNotEmpty) }
        .firstOrNull()
        ?: fallback
}

fun quotedBuildConfig(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val googleServicesFile = file("google-services.json")
val googleServicesConfig = if (googleServicesFile.isFile) {
    runCatching { groovy.json.JsonSlurper().parse(googleServicesFile) as Map<*, *> }.getOrNull()
} else {
    null
}
val googleProjectInfo = googleServicesConfig?.get("project_info") as? Map<*, *>
val googleClientRegistrations = googleServicesConfig?.get("client") as? List<*>
val registeredPackageMatches = googleClientRegistrations.orEmpty().any { entry ->
    val client = entry as? Map<*, *>
    val clientInfo = client?.get("client_info") as? Map<*, *>
    val androidClientInfo = clientInfo?.get("android_client_info") as? Map<*, *>
    androidClientInfo?.get("package_name") == "com.driveverse.app"
}
val firebaseConfigProjectId = googleProjectInfo?.get("project_id") as? String ?: ""
val firebaseConfigProjectNumber = googleProjectInfo?.get("project_number")?.toString() ?: ""
val hasMatchingFirebaseClientConfig = googleServicesConfig != null && registeredPackageMatches && firebaseConfigProjectId.isNotBlank()
val useFirebaseEmulators = localValue(
    "firebase.useEmulators",
    if (hasMatchingFirebaseClientConfig) "true" else "false",
).equals("true", ignoreCase = true)
val useLiveFirebase = localValue("firebase.useLive", "false").equals("true", ignoreCase = true)
val supabaseUrl = localValue("supabase.url")
val supabaseProjectRef = localValue("supabase.projectRef")
val supabasePublishableKey = localValue("supabase.publishableKey")
val selectedFirebaseProjectId = if (useFirebaseEmulators) {
    localValue("firebase.emulatorProjectId", "demo-driveverse")
} else {
    localValue("firebase.projectId")
}
val firebaseProjectIdMatchesConfig = selectedFirebaseProjectId.isNotBlank() && selectedFirebaseProjectId == firebaseConfigProjectId
val firebaseProjectId = if (useFirebaseEmulators) selectedFirebaseProjectId else selectedFirebaseProjectId.takeIf { useLiveFirebase && firebaseProjectIdMatchesConfig }.orEmpty()
val firebaseProjectNumber = if (useFirebaseEmulators) {
    ""
} else {
    localValue("firebase.projectNumber", if (useLiveFirebase) firebaseConfigProjectNumber else "")
}
val firebaseDatabaseUrl = if (useFirebaseEmulators) {
    localValue("firebase.emulatorDatabaseUrl", "https://demo-driveverse-default-rtdb.firebaseio.com")
} else {
    localValue("firebase.databaseUrl")
}
val mapStyleUrl = localValue("map.styleUrl", "https://tiles.openfreemap.org/styles/liberty")
val crashlyticsEnabled = localValue("diagnostics.crashlyticsEnabled").equals("true", ignoreCase = true)
val firebaseRuntimeConfigured = hasMatchingFirebaseClientConfig &&
    (useFirebaseEmulators || (useLiveFirebase && firebaseProjectIdMatchesConfig))
val safeCrashlyticsEnabled = crashlyticsEnabled && firebaseRuntimeConfigured && !useFirebaseEmulators
val releaseFirebaseConfigured = hasMatchingFirebaseClientConfig && useLiveFirebase &&
    !useFirebaseEmulators && firebaseProjectIdMatchesConfig

if (hasMatchingFirebaseClientConfig) {
    pluginManager.apply("com.google.gms.google-services")
    pluginManager.apply("com.google.firebase.crashlytics")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.driveverse.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.driveverse.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "IS_PREVIEW_BUILD", "true")
            buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseRuntimeConfigured.toString())
            buildConfigField("boolean", "FIREBASE_USE_EMULATORS", (firebaseRuntimeConfigured && useFirebaseEmulators).toString())
            buildConfigField("boolean", "SUPABASE_CONFIGURED", (supabaseUrl.isNotBlank() && supabasePublishableKey.isNotBlank()).toString())
            buildConfigField("boolean", "CRASHLYTICS_ENABLED", safeCrashlyticsEnabled.toString())
            buildConfigField("String", "FIREBASE_PROJECT_ID", quotedBuildConfig(firebaseProjectId))
            buildConfigField("String", "FIREBASE_PROJECT_NUMBER", quotedBuildConfig(firebaseProjectNumber))
            buildConfigField("String", "FIREBASE_DATABASE_URL", quotedBuildConfig(firebaseDatabaseUrl))
            buildConfigField("String", "FIREBASE_AUTH_EMULATOR_HOST", quotedBuildConfig(localValue("firebase.authEmulatorHost", "10.0.2.2")))
            buildConfigField("String", "FIREBASE_DATABASE_EMULATOR_HOST", quotedBuildConfig(localValue("firebase.databaseEmulatorHost", "10.0.2.2")))
            buildConfigField("int", "FIREBASE_AUTH_EMULATOR_PORT", localValue("firebase.authEmulatorPort", "9099"))
            buildConfigField("int", "FIREBASE_DATABASE_EMULATOR_PORT", localValue("firebase.databaseEmulatorPort", "9000"))
            buildConfigField("String", "SUPABASE_URL", quotedBuildConfig(supabaseUrl))
            buildConfigField("String", "SUPABASE_PROJECT_REF", quotedBuildConfig(supabaseProjectRef))
            buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", quotedBuildConfig(supabasePublishableKey))
            buildConfigField("String", "MAP_STYLE_URL", quotedBuildConfig(mapStyleUrl))
        }
        release {
            isMinifyEnabled = false
            buildConfigField("boolean", "IS_PREVIEW_BUILD", "false")
            buildConfigField("boolean", "FIREBASE_CONFIGURED", releaseFirebaseConfigured.toString())
            buildConfigField("boolean", "FIREBASE_USE_EMULATORS", "false")
            buildConfigField("boolean", "SUPABASE_CONFIGURED", (supabaseUrl.isNotBlank() && supabasePublishableKey.isNotBlank()).toString())
            buildConfigField("boolean", "CRASHLYTICS_ENABLED", (crashlyticsEnabled && releaseFirebaseConfigured).toString())
            buildConfigField("String", "FIREBASE_PROJECT_ID", quotedBuildConfig(firebaseProjectId.takeIf { releaseFirebaseConfigured }.orEmpty()))
            buildConfigField("String", "FIREBASE_PROJECT_NUMBER", quotedBuildConfig(firebaseProjectNumber.takeIf { releaseFirebaseConfigured }.orEmpty()))
            buildConfigField("String", "FIREBASE_DATABASE_URL", quotedBuildConfig(firebaseDatabaseUrl))
            buildConfigField("String", "FIREBASE_AUTH_EMULATOR_HOST", quotedBuildConfig(""))
            buildConfigField("String", "FIREBASE_DATABASE_EMULATOR_HOST", quotedBuildConfig(""))
            buildConfigField("int", "FIREBASE_AUTH_EMULATOR_PORT", "0")
            buildConfigField("int", "FIREBASE_DATABASE_EMULATOR_PORT", "0")
            buildConfigField("String", "SUPABASE_URL", quotedBuildConfig(supabaseUrl))
            buildConfigField("String", "SUPABASE_PROJECT_REF", quotedBuildConfig(supabaseProjectRef))
            buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", quotedBuildConfig(supabasePublishableKey))
            buildConfigField("String", "MAP_STYLE_URL", quotedBuildConfig(mapStyleUrl))
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    sourceSets.getByName("androidTest").assets.directories.add("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.maplibre.android)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
