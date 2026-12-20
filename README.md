![Abdos Costauds – Exercices fitness et musculation](banniere-1280x640.png)
# Abdos Costauds – Exercices fitness et musculation

Code source : https://github.com/gamespod235/abdos-costauds

Application Android d'entraînement au poids du corps, **sans publicité, sans compte et sans connexion Internet**.
Toutes les données restent sur le téléphone.

- Trois défis de 30 jours (Débutant, Intermédiaire, Avancé) : échauffement, circuit en 2 tours, retour au calme,
  rotation de 5 blocs (abdos hauts, abdos bas, obliques, cardio et jambes, haut du corps et gainage) et difficulté croissante.
- Programmes personnalisés : exercices, répétitions ou durées, séries, couleur, ajustement automatique selon les résultats.
- Programme quotidien « Correction de posture ».
- Séance guidée : compte à rebours, repos, consignes accessibles à tout moment (la séance se met en pause).
- Rapport : compteurs du mois, diagramme en bâtons (semaine, mois, année), calendrier, flamme (jours consécutifs),
  suivi du poids avec graphique et IMC.
- Rappel d'entraînement (jours et heure au choix), mode sombre.
- Export, import et effacement des données depuis les Réglages.

## Compiler

Prérequis : Android Studio (ou un JDK 17+ et le SDK Android 36).

1. Crée un fichier `local.properties` à la racine (il n'est pas versionné) :
   ```properties
   sdk.dir=C\:/chemin/vers/Android/Sdk
   # Facultatif : fichier qui décrit ta clé de signature (voir plus bas)
   signing.properties=C\:/chemin/vers/signature.properties
   ```
2. Compile :
   ```
   gradlew testReleaseUnitTest assembleRelease
   ```
   L'APK est dans `app/build/outputs/apk/release/`. Pour le Play Store, `gradlew bundleRelease` produit un `.aab`
   dans `app/build/outputs/bundle/release/`.

### Signature
La clé de signature **ne fait pas partie du dépôt**. `signing.properties` contient :
```properties
storeFile=C:/chemin/vers/cle.jks
storePassword=...
keyAlias=...
keyPassword=...
```
Sans ce fichier, l'APK de release est produit **non signé** (il ne s'installe pas tel quel).
Une version signée avec une autre clé que celle des versions officielles ne pourra pas s'installer par-dessus.

## Structure

```
app/src/main/
  assets/exercises.json        catalogue : noms, consignes, MET, sources et crédits de chaque exercice
  assets/exercises/            visuels des exercices (WebP)
  java/com/local/abs30/
    data/                      base Room, programmes, séances, calories, statistiques, sauvegarde, rappel
    ui/screens/                écrans Jetpack Compose
    ReminderReceiver.kt        notification de rappel
app/src/test/                  tests unitaires (séances, dates, calories, sauvegarde, programmes)
app/schemas/                   schéma de la base Room, pour les migrations
publication/                   textes et images pour publier l'application
```

## Licences

Même modèle de licences que le projet [wger](https://github.com/wger-project/wger), dont viennent une partie des exercices :

| Élément | Licence |
|---|---|
| Code source de l'application | [AGPL-3.0-or-later](LICENSE) |
| Exercices issus de wger.de (consignes traduites et adaptées, images redimensionnées) | Licence de chaque entrée, CC-BY-SA 3.0 ou 4.0 – détail dans [NOTICE.md](NOTICE.md) |
| Dessins originaux des exercices et consignes écrites pour l'application | [CC-BY-SA 4.0](LICENSES/CC-BY-SA-4.0.txt) |
| Documentation | [CC-BY-SA 4.0](LICENSES/CC-BY-SA-4.0.txt) |
| Logo, visuels de la correction de posture et de la roue abdominale | Tous droits réservés, non couverts par les licences ci-dessus |
| Bibliothèques Android Jetpack | [Apache 2.0](LICENSES/Apache-2.0.txt) |

Si tu distribues une version modifiée de l'application, l'AGPL t'oblige à en publier le code source.

## Confidentialité et sécurité
- [Politique de confidentialité](PRIVACY.md) : aucune donnée collectée ni envoyée.
- [Signaler une faille](SECURITY.md).
- [Journal des versions](CHANGELOG.md).
