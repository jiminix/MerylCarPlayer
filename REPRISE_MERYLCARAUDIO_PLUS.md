# Meryl Car Audio + — V1.40.2

Branche dédiée : `feature/caraudio-v140-recent-albums`. Base fonctionnelle : dernière V1.40 parallèle, commit 626d95d79c79a70ef87549d740098908726b1c9d, plus le marquage des derniers albums.

- Nom Android : Meryl Car Audio +
- Application ID définitif : `com.nik.roadplayer.audio.v140` (distinct de l'ancienne V1.40 `com.nik.roadplayer.parallel`, de la V1.39 `com.nik.roadplayer.test` et du Studioplayer V1.41–1.44 `com.nik.roadplayer.v141`).
- Version actuelle : 1.40.2, versionCode 142. Augmenter versionCode à chaque mise à jour ; ne jamais changer l'application ID.
- Signature : clé permanente déjà configurée via le secret GitHub `MERYL_141_KEYSTORE_BASE64`, empreinte publique SHA-256 `09709D467E5357C558839227131A2475628233D510F47118B5A687F2DFCD437F`. Ne jamais régénérer de clé ou dépendre d'un cache. Le workflow vérifie le certificat et l'APK produit avant publication.
- Contours rouges : les 20 derniers albums visibles selon DATE_ADDED (date d'indexation MediaStore), y compris ceux déjà copiés. Date de modification en dernier recours, ID du morceau pour départager. Migration du cache sans relire les tags ou les fichiers audio. Les nouveaux albums font sortir les plus anciens du top 20 ; l'ordre habituel de la bibliothèque reste inchangé.
- Installation indépendante : ne désinstaller aucune ancienne application. Les MP3/FLAC de Music sur la microSD restent à leur place.
- Migration : dans l'ancienne V1.40, bouton « Sauv. / Import » > « Exporter tout (ZIP) ». Enregistrer le ZIP dans Téléchargements. Dans Audio +, bouton « Sauv. / Import » > « Restaurer la sauvegarde V1.40 », choisir le ZIP. Forcer l'arrêt d'Audio + dans les paramètres Android, puis la rouvrir. La restauration remplace les dossiers privés de la nouvelle application par le contenu du ZIP et conserve l'état précédent dans son dossier privé noBackup. Vérifier playlists, pochettes, métadonnées et projets Studio avant toute décision concernant l'ancienne installation. Les ZIP de projets seuls passent par l'option d'import Studio.
- Compilation : Actions, workflow Build Meryl Car Audio Plus APK. Artifact MerylCarAudio-Plus-1.40.2. Ne pas annoncer d'APK disponible tant que le workflow n'a pas réussi.

La restauration sur téléphone et l'équivalence des données doivent être validées sur l'appareil.
