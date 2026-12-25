# Terra Battle Local — pseudo Terra Battle 100 % hors-ligne (Android)

Jeu Android inspiré de Terra Battle : grille 6×8, un perso = une tuile, glisse un perso
pour tracer un chemin (cases vides traversables, ennemis bloquants), compétence si
chemin 4+, pincer sur côtés opposés (x1.5). 8 héros avec portrait + histoire, boutique de
recrutement avec les pièces des missions (pas de gacha), équipe de 5 max choisie au
lancement, sauvegarde 100 % locale. Mise à jour OTA in-app via `update.json`.

## Téléchargement (APK)
- Dernier APK : https://raw.githubusercontent.com/aetherAutomatix/terra-back/main/terra-debug.apk
- Manifeste OTA : https://raw.githubusercontent.com/aetherAutomatix/terra-back/main/update.json

## Build
Ouvrir ce dossier dans Android Studio (JDK 17+, SDK 34) → Run, ou `gradle :app:assembleDebug`.
Le moteur (`core/`) est testé sur JVM pur : `CoreTestMainKt` (voir README du dossier).
