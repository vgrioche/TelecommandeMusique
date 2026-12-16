# Télécommande musique pour HUAWEI WATCH GT 3 Pro

Un écran avec précédent, lecture/pause, suivant. La molette règle le volume du téléphone.
Deezer est prioritaire ; sinon, l'application pilote le lecteur en cours.

- `montre/` : application de la montre (DevEco Studio)
- `telephone/` : application Android qui reçoit les commandes (Android Studio)

Les deux sont nécessaires : la montre ne peut pas piloter Deezer directement.

## État des vérifications

- Android : code Java compilé contre Android 34, avec des signatures Wear Engine réduites. L'APK n'a pas été généré.
- Montre : logique testée avec une liaison simulée. **Non compilée** et jamais essayée sur une vraie montre.

## 0. Avant tout : tester le bouton bas (5 min)

1. Huawei Santé > ta montre > AppGallery : installe une application tierce gratuite.
2. Montre > Paramètres > Bouton Bas : regarde si elle est proposée.

Si elle n'y est pas, la télécommande ne pourra sans doute pas y être affectée non plus.

## 1. Compte développeur et Wear Engine

1. Crée un compte sur developer.huawei.com et fais vérifier ton identité.
2. Dans AppGallery Connect, crée un projet avec l'application Android `fr.proip.montremusique`
   et l'application montre `fr.proip.telecommande` (appareil : montre de sport / Lite Wearable).
3. Demande l'accès à **Wear Engine** pour l'application Android, permission d'accès aux appareils
   (DEVICE_MANAGER). Huawei doit l'accepter : sans cet accord, rien ne communique.

Guide : https://developer.huawei.com/consumer/en/doc/connectivity-Guides/applying-wearengine-0000001050777982

## 2. Application Android

1. Ouvre `telephone/` dans Android Studio.
2. Crée une clé de signature et garde-la : changer de clé change l'empreinte.
   L'empreinte déclarée chez Huawei doit être celle de cette clé.
3. Génère l'APK signé et installe-le. L'application affiche son empreinte SHA-256.

## 3. Application montre

1. Installe **DevEco Studio 3.1** avec le SDK Lite Wearable API 8, compatible API 6.
   La GT 3 refuse les versions supérieures à l'API 6 (erreur 40).
2. Ouvre `montre/` depuis un chemin sans espace.
   Si le projet est refusé : crée un projet vide Lite Wearable / JS, puis remplace son `entry/src/main`.
3. Relève l'UDID de la montre avec DevEco Assistant, sur le téléphone.
4. Dans AppGallery Connect : certificat de débogage, ajout de la montre par UDID, puis profil de débogage.
5. Renseigne-les dans Project Structure > Signing Configs.

## 4. Relier les deux

| Fichier | Valeur |
|---|---|
| `montre/entry/src/main/js/default/common/config.js` | `empreinteTelephone` : empreinte affichée par l'application Android |
| `telephone/app/src/main/res/values/strings.xml` | `huawei_app_id` : App ID obtenu à l'étape 1 |
| `telephone/app/src/main/res/values/strings.xml` | `montre_empreinte` : empreinte de signature de l'application montre |

Format de l'empreinte montre : https://developer.huawei.com/consumer/en/doc/connectivity-guides/signature-0000001053969657

Régénère ensuite les deux applications.

## 5. Installer et régler

1. Installe le `.hap` signé sur la montre avec DevEco Assistant.
2. Sur le téléphone, ouvre Montre Musique et appuie sur les boutons 1, 2 puis 3.
   Si Android grise l'accès aux notifications : Infos de l'application > menu > Autoriser les paramètres restreints.
3. Réglages Android > Batterie : « Sans restriction » pour Montre Musique et Huawei Santé.
4. Montre > Paramètres > Bouton Bas : choisis Télécommande, si elle est proposée.

## En cas de problème

- **« Sans réponse »** : vérifie le statut dans Montre Musique, puis les deux empreintes.
- **« Liaison absente »** : Wear Engine n'est pas disponible (normal dans l'aperçu DevEco).
- **Rien ne démarre quand Deezer est fermé** : ouvre Deezer une fois ; Android n'autorise pas toujours le réveil.
- **La molette ne répond pas** : fais glisser le chiffre du volume avec le doigt.
- **Montre reconnectée mais muette** : bouton 3, « Reconnecter la montre ».

Montre Musique demande l'accès aux notifications car Android l'impose pour piloter un autre lecteur.
Elle ne lit pas le contenu des notifications.
