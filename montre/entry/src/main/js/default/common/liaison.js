// Echange de messages JSON avec le telephone (Huawei Wear Engine).
// Le module est charge a l'execution : absent (apercu DevEco), l'ecran s'affiche quand meme.
import config from './config.js';

var moteur = null;
var api = null;
var ecouteur = null;
var envoiEnCours = false;
var file = [];
var volumeEnAttente = -1;

function rien() {}

function recevoir(donnees) {
    if (!donnees || donnees.isRegister || donnees.isFileType || !ecouteur) {
        return;
    }
    var message = null;
    try {
        message = JSON.parse(donnees.message);
    } catch (e) {
        return;
    }
    if (message) {
        ecouteur(message);
    }
}

function lireVersion() {
    var version = 0;
    try {
        moteur.getWearEngineVersion({
            sdkVersion: '3',
            complete: function (texte) {
                var morceaux = texte ? texte.split('.') : [];
                version = morceaux.length ? Number(morceaux[morceaux.length - 1]) : 0;
            }
        });
    } catch (e) {
        version = 0;
    }
    return version;
}

function suivant() {
    if (!api || envoiEnCours) {
        return;
    }
    var message = null;
    if (file.length > 0) {
        message = file.shift();
    } else if (volumeEnAttente >= 0) {
        // Seule la derniere position de la molette est envoyee
        message = { c: 'volume', v: volumeEnAttente };
        volumeEnAttente = -1;
    }
    if (!message) {
        return;
    }
    var termine = false;
    var fin = function () {
        if (termine) {
            return;
        }
        termine = true;
        envoiEnCours = false;
        suivant();
    };
    envoiEnCours = true;
    // Le Bluetooth peut ne jamais repondre : on ne reste pas bloque
    setTimeout(fin, 2000);
    try {
        api.sendMsg({
            deviceId: 'remote',
            bundleName: config.paquetTelephone,
            abilityName: '',
            message: JSON.stringify(message),
            success: fin,
            fail: fin
        });
    } catch (e) {
        fin();
    }
}

export default {
    // Renvoie false si la montre ne fournit pas Wear Engine
    ouvrir: function (fonction) {
        ecouteur = fonction;
        if (api) {
            return true;
        }
        try {
            moteur = requireModule('@system.wearengine');
            var version = lireVersion();
            moteur.setPackageName({ appName: config.paquetTelephone, complete: rien, fail: rien });
            moteur.setFingerprint({
                appName: config.paquetTelephone,
                appCert: config.empreinteTelephone,
                complete: rien,
                fail: rien
            });
            var canal = version >= 401 ? moteur : FeatureAbility;
            canal.subscribeMsg({ success: recevoir, fail: rien });
            api = canal;
        } catch (e) {
            api = null;
            return false;
        }
        return true;
    },
    fermer: function () {
        ecouteur = null;
        file = [];
        volumeEnAttente = -1;
        if (api) {
            try {
                api.unsubscribeMsg();
            } catch (e) {
                // rien a faire
            }
        }
        api = null;
    },
    commande: function (nom) {
        if (file.length < 5) {
            file.push({ c: nom });
        }
        suivant();
    },
    volume: function (valeur) {
        volumeEnAttente = valeur;
        suivant();
    }
};
