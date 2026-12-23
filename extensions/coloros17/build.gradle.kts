// ColorOS 17 UI runtime, vendored from https://github.com/lunar-os/coloros17-gboard-patches
// (commit 890bc40, GPLv3) with a Samsung One UI blur backend added. See FORK.md.
extension {
    name = "extensions/gboard-coloros17.rve"
}

android {
    namespace = "dev.coloros17.gboard.extension"

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        checkOnly += "NewApi"
    }
}

dependencies {
    compileOnly("androidx.annotation:annotation:1.9.1")
    // Provided at runtime by the shared gboard-patches extension, which is always merged too.
    compileOnly(libs.hidden.api.bypass)
}
