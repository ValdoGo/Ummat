import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.zip.ZipFile

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.islamichub.ummah"
    minSdk = 24
    targetSdk = 36
    // Cresce a cada compilação no GitHub, para o Android aceitar a atualização.
    val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
    versionCode = 1 + build
    versionName = "1.0.$build"

    // A chave da API pode vir do segredo UMMAH_API_KEY.
    val apiKey = System.getenv("UMMAH_API_KEY")?.takeIf { it.isNotBlank() }
      ?: "umh_c45f3e3c845a39040471ae03b59bc684c74c3f73"
    buildConfigField("String", "UMMAH_API_KEY", "\"$apiKey\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // A chave de assinatura nunca fica no repositório: vem dos segredos do GitHub.
  val keystorePath = System.getenv("KEYSTORE_PATH")
  signingConfigs {
    if (keystorePath != null) {
      create("release") {
        storeFile = file(keystorePath)
        storeType = "pkcs12"
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = "upload"
        keyPassword = System.getenv("KEYSTORE_PASSWORD")
        enableV1Signing = true
        enableV2Signing = true
        enableV3Signing = true
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.findByName("release")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/mushaf-assets").get().asFile)
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Páginas do Mushaf (aba Qur'an > PDF): estão no release "mushaf" do GitHub e são
// descarregadas uma vez durante a compilação, para irem dentro do APK.
val fetchMushaf = tasks.register("fetchMushaf") {
  val zip = layout.buildDirectory.file("mushaf/pages.zip").get().asFile
  val out = layout.buildDirectory.dir("generated/mushaf-assets").get().asFile
  outputs.dir(out)
  doLast {
    val url = "https://github.com/ValdoGo/Ummat/releases/download/mushaf/drawable_webp_only.zip"
    val expected = "ee75bbf1a44aa1bc8872ae6103fdd3dbea9ee2c83725c8aecb21896d4c831354"
    fun sha256() = MessageDigest.getInstance("SHA-256")
      .digest(zip.readBytes()).joinToString("") { "%02x".format(it) }
    if (!zip.exists() || sha256() != expected) {
      zip.parentFile.mkdirs()
      URI(url).toURL().openStream().use { input -> zip.outputStream().use { input.copyTo(it) } }
      check(sha256() == expected) { "O ficheiro das páginas do Mushaf não corresponde ao esperado" }
    }
    val pages = out.resolve("mushaf")
    pages.deleteRecursively()
    pages.mkdirs()
    ZipFile(zip).use { archive ->
      archive.entries().asSequence()
        .filter { Regex("drawable/page\\d+\\.webp").matches(it.name) }
        .forEach { entry ->
          archive.getInputStream(entry).use { input ->
            pages.resolve(entry.name.substringAfterLast('/')).outputStream().use { input.copyTo(it) }
          }
        }
    }
    check(pages.list()?.size == 548) { "Faltam páginas do Mushaf" }

    // Al-Fatiha do 1.º reciter, para a aba MP3 tocar sem internet logo na primeira vez
    val fatiha = out.resolve("mp3/r1_s1.mp3")
    fatiha.parentFile.mkdirs()
    URI("https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/001.mp3").toURL()
      .openStream().use { input -> fatiha.outputStream().use { input.copyTo(it) } }
    check(fatiha.length() > 50_000) { "O áudio da Al-Fatiha não foi descarregado" }

    // Adhan de Makkah e de Madinah dentro do APK, para tocarem sem internet desde a instalação
    val adhan = out.resolve("adhan")
    adhan.mkdirs()
    listOf(
      Triple("adhan1", "Adhan-Makkah", "92dc60b51d048a568f643910ad5ea81c8ed6f8af836b691c92bcbf7f5db9d2c3"),
      Triple("adhan_madinah", "Adhan-Madinah", "839038913cf6d3056f2344f329c1046d87bdabb592434f5cde5db0d5dd889452")
    ).forEach { (id, remote, expectedHash) ->
      val target = adhan.resolve("$id.mp3")
      URI("https://praytimes.org/audio/sunni/$remote.mp3").toURL()
        .openStream().use { input -> target.outputStream().use { input.copyTo(it) } }
      val hash = MessageDigest.getInstance("SHA-256").digest(target.readBytes()).joinToString("") { "%02x".format(it) }
      check(hash == expectedHash) { "O áudio $remote não corresponde ao esperado" }
    }

    // Fotos do slide da home (Wikimedia Commons; os créditos aparecem em HomeScreen.kt)
    val slides = out.resolve("slides")
    slides.mkdirs()
    listOf(
      "Jerusalem-2013-Temple Mount-Al-Aqsa Mosque 01.jpg",
      "Jerusalem-2013-Temple Mount-Dome of the Rock & Chain 02.jpg",
      "The Green Dome, Masjid Nabawi, Madina.jpg",
      "Masjid Nabawi The Prophet's Mosque, Madina.jpg",
      "The Kaaba during Hajj.jpg",
      "Al-Haram mosque - Flickr - Al Jazeera English.jpg",
      "Mosquée Masjid el Haram à la Mecque.jpg"
    ).forEachIndexed { index, name ->
      val target = slides.resolve("${index + 1}.jpg")
      val encoded = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
      val address = "https://commons.wikimedia.org/wiki/Special:FilePath/$encoded?width=960"
      var attempt = 0
      while (true) {
        try {
          val connection = URI(address).toURL().openConnection()
          // O Wikimedia recusa pedidos sem identificação
          connection.setRequestProperty("User-Agent", "UmmatApp/1.0 (https://github.com/ValdoGo/Ummat)")
          connection.getInputStream().use { input -> target.outputStream().use { input.copyTo(it) } }
          break
        } catch (e: Exception) {
          if (++attempt == 4) throw e
          Thread.sleep(5_000L * attempt)
        }
      }
      check(target.length() > 20_000) { "A foto $name não foi descarregada" }
    }
  }
}
tasks.named("preBuild") { dependsOn(fetchMushaf) }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
