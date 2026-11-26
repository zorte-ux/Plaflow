android {
    signingConfigs {
        create("release") {
            storeFile = file("../garderobe.jks")
            storePassword = "TON_MOT_DE_PASSE"
            keyAlias = "garderobe"
            keyPassword = "TON_MOT_DE_PASSE"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("release") }
        getByName("release") { signingConfig = signingConfigs.getByName("release") }
    }
    defaultConfig {
        versionCode = 2        // +1 à CHAQUE nouvelle version
        versionName = "1.1"
    }
}
