# Terra Battle Local — pseudo Terra Battle 100 % hors-ligne (Android)

Jeu Android inspiré de Terra Battle : grille 6×8, un perso = une tuile, glisse un perso
pour tracer un chemin (cases vides traversables, ennemis bloquants), compétence si
chemin 4+, pincer sur côtés opposés (x1.5). 8 héros avec portrait + histoire, boutique de
recrutement avec les pièces des missions (pas de gacha), équipe de 5 max choisie au
lancement, sauvegarde 100 % locale. Mise à jour OTA in-app via `update.json`.

## Téléchargement (APK)
- Dernier APK : https://raw.githubusercontent.com/aetherAutomatix/terra-back/main/app-debug.apk
- Manifeste OTA : https://raw.githubusercontent.com/aetherAutomatix/terra-back/main/update.json

## Build
Ouvrir ce dossier dans Android Studio (JDK 17+, SDK 34) → Run, ou `gradle :app:assembleDebug`.
Le moteur (`core/`) est testé sur JVM pur : `CoreTestMainKt` (voir README du dossier).

## Signature OTA (obligatoire pour les mises à jour in-app)
L'APK doit toujours être signé avec la **même clé**, sinon Android refuse l'installation
(« package en conflit »). La CI signe avec une clé stable fournie via 4 secrets du dépôt
(Settings → Secrets and variables → Actions) :

- `ANDROID_OTA_KEYSTORE` : keystore PKCS#12 encodé en base64
- `ANDROID_KEYSTORE_PASSWORD` : mot de passe du keystore
- `ANDROID_KEY_ALIAS` : alias de la clé
- `ANDROID_KEY_PASSWORD` : mot de passe de la clé

Générer le keystore une fois pour toutes :
```bash
openssl req -x509 -newkey rsa:2048 -keyout ota-key.pem -out ota-cert.pem -days 10950 -nodes -subj "/CN=Terra Battle Local OTA"
openssl pkcs12 -export -in ota-cert.pem -inkey ota-key.pem -out ota-keystore.p12 -name ota -passout pass:CHANGE_ME
base64 -w0 ota-keystore.p12        # -> valeur du secret ANDROID_OTA_KEYSTORE
# ANDROID_KEYSTORE_PASSWORD=CHANGE_ME  ANDROID_KEY_ALIAS=ota  ANDROID_KEY_PASSWORD=CHANGE_ME
```

> Au premier déploiement de cette clé, il faut **désinstaller l'ancienne version**
> une fois (l'ancienne était signée avec une clé debug éphémère) : la sauvegarde locale
> sera perdue, puis les OTA fonctionneront normalement d'une version à l'autre.
