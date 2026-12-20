# Sécurité

## Signaler une faille
Si tu trouves une faille de sécurité, merci de **ne pas** la publier dans un ticket public.
Utilise « Report a vulnerability » dans l'onglet *Security* du dépôt GitHub (signalement privé).

## Mesures en place
- Aucune permission Internet : aucune donnée ne peut sortir de l'application.
- Données exclues de la sauvegarde cloud et de la sauvegarde par câble (adb).
- Fichiers de sauvegarde importés limités à 20 Mo et vérifiés valeur par valeur avant tout changement.
- Composants internes non exportés ; notifications avec des intents explicites et immuables.
- APK de release minifié, non débogable, signé avec une clé conservée hors du dépôt.
