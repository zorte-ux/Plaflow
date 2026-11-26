# Garde-robe — guide pas à pas (Windows)

Appli Android perso (Kotlin + Jetpack Compose) : tu enregistres tes vêtements, elle te propose une tenue selon la météo du moment. Compilation en ligne de commande, édition avec Notepad++.

## 1. Contenu du projet

```
Garderobe/
├─ settings.gradle.kts, build.gradle.kts, gradle.properties
├─ local.properties.example      (à copier en local.properties)
└─ app/
   ├─ build.gradle.kts
   └─ src/main/
      ├─ AndroidManifest.xml     (permissions Internet + localisation)
      ├─ res/                    (nom de l'appli, thème, icône)
      └─ java/com/perso/garderobe/
         ├─ Models.kt            vêtements, météo, lecture/écriture JSON
         ├─ Storage.kt           sauvegarde locale + export/import
         ├─ WeatherApi.kt        météo Open-Meteo + position GPS
         ├─ OutfitEngine.kt      ★ TOUTES les règles de tenue (objet "Rules")
         ├─ MainActivity.kt      activité, thème clair/sombre, état de l'appli
         └─ Screens.kt           écrans : Tenue, Garde-robe, Réglages
```

Versions (compatibles entre elles) : Gradle 8.9 · Android Gradle Plugin 8.7.3 · Kotlin 2.0.21 · Compose BOM 2024.10.01 · JDK 17 · compileSdk/targetSdk 35 · minSdk 26.

## 2. Installer les outils (une seule fois)

### a) JDK 17
1. Va sur https://adoptium.net, télécharge **Temurin 17 (LTS)** pour Windows (.msi).
2. À l'installation, active **« Set JAVA_HOME variable »** et **« Add to PATH »**.
3. Ouvre un nouveau terminal (`cmd`) et tape `java -version` → doit afficher 17.

### b) SDK Android en ligne de commande (sans Android Studio)
1. Va sur https://developer.android.com/studio#command-line-tools-only et télécharge **Command line tools only** (Windows).
2. Crée le dossier `C:\Android\cmdline-tools\latest\` et mets-y **le contenu** du dossier `cmdline-tools` du zip, pour que ce fichier existe :
   `C:\Android\cmdline-tools\latest\bin\sdkmanager.bat`
3. Dans `cmd` :
```
cd C:\Android\cmdline-tools\latest\bin
sdkmanager.bat --sdk_root=C:\Android --licenses
sdkmanager.bat --sdk_root=C:\Android "platform-tools" "platforms;android-35" "build-tools;34.0.0"
```
(Réponds `y` à chaque licence.)

### c) Gradle 8.9
1. Télécharge **gradle-8.9-bin.zip** sur https://gradle.org/releases.
2. Dézippe dans `C:\Gradle` → tu dois avoir `C:\Gradle\gradle-8.9\bin\gradle.bat`.
3. Ajoute `C:\Gradle\gradle-8.9\bin` à la variable **Path** (Paramètres Windows → « Variables d'environnement »).
4. Nouveau terminal : `gradle -v` doit répondre.

## 3. Préparer le projet

1. Dézippe le projet, par exemple dans `C:\Garderobe`.
2. Dans ce dossier, copie `local.properties.example` en **`local.properties`** et vérifie qu'il contient :
```
sdk.dir=C:/Android
```
(avec des `/`, même sous Windows).
3. Une seule fois, crée le script `gradlew` :
```
cd C:\Garderobe
gradle wrapper --gradle-version 8.9
```

## 4. Compiler l'APK

```
cd C:\Garderobe
gradlew.bat assembleDebug
```
(Dans PowerShell : `.\gradlew.bat assembleDebug`.)

La première compilation télécharge beaucoup de choses : compte 10 à 20 minutes. Les suivantes durent ~1 minute.

L'APK se trouve ici :
```
C:\Garderobe\app\build\outputs\apk\debug\app-debug.apk
```
Il est signé automatiquement avec la clé de debug : rien à configurer.

## 5. Installer sur ton téléphone

**Méthode A (simple)** : copie `app-debug.apk` sur le téléphone (câble USB, Drive, mail…), ouvre-le depuis l'appli Fichiers, et autorise « Installer des applications inconnues » pour cette appli quand Android le demande.

**Méthode B (adb)** : active *Options pour les développeurs → Débogage USB* sur le téléphone, branche-le, puis :
```
C:\Android\platform-tools\adb install -r C:\Garderobe\app\build\outputs\apk\debug\app-debug.apk
```

Pour mettre à jour : recompile et réinstalle (même méthode). Tes vêtements sont conservés. Si Android refuse (« signature différente », par ex. compilé depuis un autre PC), désinstalle d'abord l'appli — pense à **exporter ta garde-robe** (Réglages) avant.

## 6. Utiliser l'appli

- **Tenue** : la météo se charge (autorise la localisation, ou choisis une ville dans Réglages). Choisis un style (ou « Tous »), appuie sur **Que mettre aujourd'hui ?**, puis **Autre proposition** pour varier.
- **Garde-robe** : bouton **Ajouter** (nom, catégorie, couleur, taille, chaleur 1-5, imperméable, style). Crayon = modifier, poubelle = supprimer. Au début, tu peux charger des vêtements d'exemple pour tester.
- **Réglages** : ville / GPS, export et import JSON de ta garde-robe.

Pour avoir une tenue complète il faut au minimum : 1 haut, 1 bas, 1 paire de chaussures. Pull/veste, manteau et accessoire sont optionnels (utilisés quand il fait frais).

## 7. Modifier les règles de tenue

Ouvre `app\src\main\java\com\perso\garderobe\OutfitEngine.kt` : tout est dans l'objet **`Rules`**, commenté ligne par ligne. Exemples :

- *Je veux des tenues plus chaudes* → dans `targetUpperWarmth`, augmente les valeurs (ex. `t >= 16 -> 4`).
- *Plus de variété* → augmente `RANDOMNESS` (ex. `15.0`). `0.0` = toujours la même tenue.
- *Les couleurs vives me gênent moins* → passe `MAX_VIVID_COLORS` à `3` ou réduis `PENALTY_CLASH`.
- *Qu'est-ce qui est « neutre » ?* → fonction `colorInfo` (noir, blanc, gris, beige, marron, marine, denim, kaki).
- *Accessoire chaud plus tôt* → `ACCESSORY_BELOW = 12.0`.

Après chaque modification : `gradlew.bat assembleDebug` puis réinstalle l'APK.

## 8. Notepad++ : à ne pas oublier

Menu **Encodage → Encoder en UTF-8** (pas « UTF-8-BOM », pas ANSI), sinon les accents (é, è, ç…) s'afficheront mal ou feront échouer la compilation.

## 9. Erreurs de compilation courantes

| Message | Cause / solution |
|---|---|
| `'gradle' n'est pas reconnu…` | Gradle pas dans le Path → refais l'étape 2c, rouvre un terminal. |
| `JAVA_HOME is not set` / `Unsupported class file major version` | JDK absent ou trop récent/ancien → installe **JDK 17**, vérifie `java -version`. |
| `SDK location not found` | `local.properties` manquant ou chemin faux → vérifie `sdk.dir=C:/Android`. |
| `Failed to install the following Android SDK packages … licenses` | Lance `sdkmanager.bat --sdk_root=C:\Android --licenses` et accepte tout. |
| `Failed to find Platform SDK with path: platforms;android-35` | `sdkmanager.bat --sdk_root=C:\Android "platforms;android-35"`. |
| `Failed to find Build Tools revision 34.0.0` | `sdkmanager.bat --sdk_root=C:\Android "build-tools;34.0.0"`. |
| `Could not resolve com.android.tools.build:gradle…` / `Could not GET …` | Pas d'Internet, proxy ou pare-feu → réessaie ; sur réseau d'entreprise, configure le proxy dans `%USERPROFILE%\.gradle\gradle.properties`. |
| `Minimum supported Gradle version is 8.9` | Tu utilises un autre Gradle → vérifie `gradle -v` ; refais `gradle wrapper --gradle-version 8.9`. |
| `OutOfMemoryError: Java heap space` | Dans `gradle.properties`, passe `-Xmx2048m` à `-Xmx4096m`. |
| `Unresolved reference: …` / `Illegal character` | Faute de frappe ou fichier enregistré en ANSI/BOM → vérifie l'encodage UTF-8 (étape 8). |
| `Duplicate class kotlin…` | Mélange de versions → ne change pas les versions isolément (voir tableau §1). |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Autre signature → désinstalle l'ancienne appli du téléphone. |
| « Appli non installée » sur le téléphone | Autorise l'installation depuis cette source, ou installe via `adb install -r`. |
| Météo : « Position introuvable » | Active la localisation du téléphone, ouvre une fois Google Maps, ou saisis une ville dans Réglages. |
| Météo : « Impossible de récupérer la météo » | Pas de connexion Internet. |

Si une autre erreur apparaît : copie les ~15 dernières lignes de la sortie (ou lance `gradlew.bat assembleDebug --stacktrace`) pour la diagnostiquer.
