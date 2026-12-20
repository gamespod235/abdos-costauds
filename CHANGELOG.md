# Journal des versions

```text
Les numéros suivent les noms des fichiers APK livrés. Jusqu'à la v2.5.1,
Android affichait « 1.0 » dans les infos de l'app : le numéro interne n'avait
pas été mis à jour. C'est corrigé depuis la v3.0.


v3.4.1 - 21 décembre 2026
-------------------------
- Code source publié sous licence GNU AGPL 3.0 ou ultérieure, comme wger.
- Page Crédits et licences : licence du code, lien vers le code source,
  licence CC-BY-SA 4.0 des dessins et des consignes originales.


v3.4 - 20 décembre 2026
-----------------------
Droits d'auteur
- Toutes les images de free-exercise-db sont retirées (197 visuels) : leur
  dépôt précise qu'elles ne sont pas libres de droits. Leurs consignes sont
  aussi retirées ou réécrites.
- 47 exercices des programmes redessinés avec des pictogrammes originaux,
  dont le crunch latéral, le pont fessier et les pompes.
- 18 images wger retirées par prudence (logos de marques, filigranes, modèles
  de sites commerciaux, rendus 3D de banques d'images, appareils).
- Visuels gardés : images wger sous licence CC-BY-SA (dessins au trait,
  illustrations, séries de photos d'un même auteur), dessins originaux, et
  visuels fournis par l'éditeur (posture, roue abdominale).
- Exercices sans visuel aux droits vérifiés masqués de la bibliothèque (98
  restent visibles) ; ceux de tes programmes personnalisés restent utilisables.
- « Relevé de buste avec poussée du coude » et « Pompes hindoues » retirés
  des défis (images à risque) ; les jours non faits sont mis à jour.
- Chaque fiche d'exercice indique la source du texte et du visuel.
- Nouvelle page Réglages > À propos > Crédits et licences (auteurs wger,
  licence CC-BY-SA, modifications apportées).
- APK plus léger : 3,2 Mo au lieu de 6,9 Mo.
- S'installe par-dessus la v3.3 et la v3.3.1 (même signature).


v3.3.1 - 20 décembre 2026
-------------------------
- Correction de posture : les exercices 2, 3 et 4 (bras à 90°, élévation en Y,
  massage du petit pectoral) sont de nouveau animés, avec les 30 images des
  fichiers v2 (3 secondes en boucle). L'exercice 1 reste une image fixe : son
  fichier v2 est une photo (.jpeg), sans animation.
- Vitesse d'animation propre à chaque exercice, et mémoire des images limitée
  pour ne pas alourdir le téléphone.
- S'installe par-dessus la v3.3 (même signature).


v3.3 - 20 décembre 2026
-----------------------
Nouveautés
- Correction de posture : nouveaux visuels (v2) pour les 4 premiers exercices,
  anciens visuels supprimés. Ce sont des images fixes, sans animation.
- Pendant une séance, toucher l'image, le nom de l'exercice ou « Indications »
  ouvre les consignes. La séance est mise en pause, puis Retour ou « Reprendre »
  la relance exactement où elle en était. Fonctionne aussi pendant le compte à
  rebours et le repos (pour l'exercice suivant).
- Nouveau nom : « Abdos Costauds - Exercices fitness et musculation » dans
  Android et les notifications, « Abdos Costauds » sous l'icône et en titre.
- Premier lancement : l'app explique pourquoi elle demande les notifications,
  puis affiche la demande d'Android (une seule fois, Android 13 et plus).
- Numéro de version visible dans Réglages > À propos, et correct dans Android.

Sécurité
- APK signé avec une clé propre à l'app, au lieu de la clé de débogage
  d'Android Studio, dont le mot de passe est public.
  IMPORTANT : à installer une seule fois en passant par l'export de tes données
  (voir plus bas).
- Données de santé exclues de la sauvegarde cloud de Google et de la
  sauvegarde par câble (adb). Le transfert direct vers un nouveau téléphone
  reste possible, ainsi que l'export manuel.
- Chargement d'une sauvegarde : taille limitée à 20 Mo, et chaque valeur est
  vérifiée (dates, durées, poids, nombre de jours…). Un fichier abîmé ou
  piégé est refusé sans rien modifier, au lieu de bloquer l'app.
- Message rappelant que le fichier de sauvegarde contient ton poids et ton
  historique.

Passer de la v3.2 à la v3.3 (une seule fois, à cause de la nouvelle signature)
  1. Dans la v3.2 : Réglages > Mes données > Exporter mes données.
  2. Désinstaller l'app.
  3. Installer « Abdos Costauds v3.3.apk ».
  4. Réglages > Mes données > Charger une sauvegarde, puis choisir le fichier.
  Les versions suivantes s'installeront de nouveau par-dessus.


v3.2 - 6 décembre 2026
----------------------
- Rapport : diagramme en bâtons des séances, kcal ou minutes (toucher une des
  trois cases). Vue Semaine, Mois ou Année, flèches pour passer d'une période
  à l'autre, valeur affichée en touchant un bâton.
- Calendrier : jour en bleu dès qu'une séance est faite, quel que soit le
  programme ; point vert pour la correction de posture ; point gris pour un
  repos validé.
- Réglages > Rappel : notification activable, jours de la semaine et heure au
  choix. Pas de rappel si la séance du jour est déjà faite. Replanifié après
  un redémarrage ou un changement d'heure.
- Réglages > Mes données : exporter dans un fichier, charger une sauvegarde,
  effacer toutes les données (les réglages sont gardés).


v3.1.1 - 24 novembre 2026
-------------------------
- Logo des programmes ton sur ton (blanc à 18 %), comme les anciens blocs.


v3.1 - 24 novembre 2026
-----------------------
- « Battements de jambes » retiré (le visuel demandait un banc).
- Contrôle des visuels de tous les exercices des défis : ramenés de jambes
  assis et crunchs obliques retirés (banc) ; pont fessier, pompes serrées et
  twist russe avec un visuel sans matériel.
- Planches droites (sur avant-bras et bras tendus, dessin original) dans une
  séance sur deux environ.
- Logo de l'app sur les cartes et l'en-tête des programmes.
- Les jours non faits des défis en cours sont mis à jour, les répétitions déjà
  ajustées sont gardées.


v3.0 - 24 novembre 2026
-----------------------
- Nouveau logo et icônes (adaptative, ronde, toutes densités, démarrage).
- Défis refaits : échauffement (sauts en étoile) au début, cobra puis position
  de l'enfant à la fin, une seule fois ; durées complètes à chaque tour ;
  rotation de 5 blocs (abdos hauts, cardio et jambes, abdos bas, haut du
  corps et gainage, obliques) sans exercice commun entre deux séances ;
  difficulté croissante.
- 6 exercices ajoutés avec un dessin original : Crunch X-Man, Abdos et
  frappes, Torsion jambes pliées, Abdos assis cercles horaire et antihoraire,
  Étirement cobra.
- Calories : MET propre à chaque exercice (Compendium 2024) × poids × durée
  réelle ; même calcul à l'écran de fin et dans l'historique.
- Séances abrégées : un exercice passé ne compte plus comme réussi.
- Posture visible au calendrier, hors flamme et hors objectif de la semaine.
- Historiques du poids et des séances repliés à 3 lignes.
- Compteurs du rapport limités au mois en cours.
- Couleur au choix pour les programmes personnalisés.
- Page « Ma flamme » en touchant la flamme ; un repos prévu et validé garde
  la flamme.
- Réinitialiser ou supprimer un programme garde l'historique.
- Une cinquantaine d'exercices avec matériel masqués de la bibliothèque.
- Lisibilité des jours d'un programme en mode sombre.


v2.5.1 - 13 novembre 2026
-------------------------
- Ajout d'un poids : calendrier pour choisir la date directement.
- Mode sombre (Réglages > Apparence : Système, Clair ou Sombre).


v2.5 - 13 novembre 2026
-----------------------
- Coins arrondis sur l'image elle-même, partout.
- Visuels animés dans toutes les listes.
- Side crunch au format 4:3.
- « Correction de posture » déplacée dans Entraînement ; séries et durées
  modifiables, bouton « Revenir aux valeurs par défaut ».


v2.0 - 13 novembre 2026
-----------------------
- Séances en circuit de 2 tours, avec « Tour 1/2 » et « Tour 2/2 » à l'écran.
- Programme quotidien « Correction de posture » (5 exercices chronométrés).
- Nouveaux visuels : roue abdominale, side crunch.
- Graphique du poids : valeur et date au toucher.
- Calendrier : détail de la journée (séances, exercices, kcal, minutes).
- Logo retouché pour mieux faire ressortir les abdos.


v1.2 - 21 octobre 2026
----------------------
- Noms et consignes de tous les exercices en français.
- Exercices sur machine retirés (une partie seulement, complété en v3.0).


v1.1 - 21 octobre 2026
----------------------
- Un visuel pour chaque exercice (wger et free-exercise-db), animé sur 2
  images quand c'est possible.


v1.0 - 21 octobre 2026
----------------------
- Première version : 3 défis de 30 jours (Débutant, Intermédiaire, Avancé),
  séance guidée avec compte à rebours et repos, programmes personnalisés,
  ajustement automatique selon les résultats, bibliothèque d'exercices,
  suivi du poids, calendrier, sans publicité, sans compte, 100 % local.
```
