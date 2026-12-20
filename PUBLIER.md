# Publier Abdos Costauds

## 1. Avant chaque version
1. Augmente `versionCode` (+1) et `versionName` dans `app/build.gradle.kts`.
2. Ajoute la version dans `CHANGELOG.md`.
3. Compile et teste :
   ```
   gradlew testReleaseUnitTest assembleRelease bundleRelease
   ```
4. Installe l'APK sur un téléphone et fais une séance complète.

La clé de signature reste dans `Documents\Abdos Costauds - signature`, **jamais dans le dépôt**.
Garde-en une copie hors de l'ordinateur : sans elle, plus aucune mise à jour ne s'installera par-dessus.

## 2. Code source sur GitHub
Dépôt : https://github.com/gamespod235/abdos-costauds (adresse déjà indiquée dans l'app, page Crédits et licences, comme le demande l'AGPL).

1. Crée sur GitHub le dépôt public `abdos-costauds` du compte `gamespod235`,
   sans README, ni licence, ni .gitignore : ils sont déjà là.
2. Le dépôt local est prêt (branche `main`, distant `origin` configuré). Dans ce dossier :
   ```
   git push -u origin main
   ```
3. Vérifie sur GitHub qu'aucun fichier `.jks`, `signature.properties` ou `local.properties` n'apparaît.
4. Active *Settings › Code security › Private vulnerability reporting* (utilisé par `SECURITY.md`).

## 3. Publier l'APK (GitHub Releases)
1. *Releases › Draft a new release*, tag `v3.4.1`.
2. Joins l'APK et l'AAB de `publication/release/`, nommé par exemple `abdos-costauds-3.4.1.apk`.
3. Colle dans la description le texte de `publication/notes-de-version.txt` et l'empreinte SHA-256
   de `publication/SHA256SUMS.txt`, pour que chacun puisse vérifier le fichier.

## 4. Google Play (facultatif)
- Le Play Store demande un fichier **.aab** (`app/build/outputs/bundle/release/app-release.aab`), pas un APK.
- Active « Signature des applications par Google Play » : ta clé actuelle sert alors de **clé d'importation**.
- Éléments à fournir :
  - l'icône `publication/icone-512.png` et la bannière `publication/banniere-1024x500.png` ;
  - les textes de `publication/fiche-play-store.md` ;
  - les réponses de `publication/formulaires-play-console.md` ;
  - l'URL publique de `PRIVACY.md` ;
  - **au moins 2 captures d'écran du téléphone** (à faire toi-même : Entraînement, séance, Rapport…).
- Un compte développeur Google Play est payant (frais d'inscription unique) et un compte personnel récent
  doit d'abord faire un test fermé avec des testeurs avant la production.

## 5. F-Droid (facultatif)
L'application n'utilise que des bibliothèques libres et aucun service Google : elle peut être proposée à F-Droid,
qui recompile lui-même le code depuis GitHub.
