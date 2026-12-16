import app from '@system.app';
import liaison from '../../common/liaison.js';

var RAPPEL = 15000;        // la montre signale sa presence au telephone
var ATTENTE = 4000;        // sans reponse, on l'affiche
var SILENCE_VOLUME = 1500; // pendant qu'on tourne, on ignore le volume renvoye

var volumeMax = 0;
var volume = 0;
var derniereRotation = 0;
var minuterie = null;
var attente = null;

function maintenant() {
    return new Date().getTime();
}

export default {
    data: {
        titre: 'Connexion...',
        artiste: '',
        lecture: false,
        pret: false,
        crans: ['0'],
        choix: 0,
        pourcent: 0
    },
    onInit() {
        volumeMax = 0;
        volume = 0;
        derniereRotation = 0;
    },
    onShow() {
        var page = this;
        if (!liaison.ouvrir(function (etat) { page.afficher(etat); })) {
            this.titre = 'Liaison absente';
            return;
        }
        this.prendreMolette(true);
        this.demander();
        minuterie = setInterval(function () { page.demander(); }, RAPPEL);
    },
    onHide() {
        this.arreter();
    },
    onDestroy() {
        this.arreter();
    },
    arreter() {
        if (minuterie) {
            clearInterval(minuterie);
            minuterie = null;
        }
        if (attente) {
            clearTimeout(attente);
            attente = null;
        }
        this.prendreMolette(false);
        liaison.fermer();
    },
    demander() {
        var page = this;
        liaison.commande('etat');
        if (!attente) {
            attente = setTimeout(function () {
                attente = null;
                page.titre = 'Sans réponse';
                page.artiste = 'du téléphone';
            }, ATTENTE);
        }
    },
    prendreMolette(actif) {
        if (!this.pret) {
            return;
        }
        var molette = this.$refs.molette;
        if (molette && molette.rotation) {
            molette.rotation({ focus: actif });
        }
    },
    afficher(etat) {
        var page = this;
        if (attente) {
            clearTimeout(attente);
            attente = null;
        }
        this.titre = etat.t || 'Aucune lecture';
        this.artiste = etat.a || '';
        this.lecture = etat.p === 1;
        if (!etat.m) {
            return;
        }
        if (etat.m !== volumeMax) {
            // Un cran de molette = un niveau reel du telephone
            volumeMax = etat.m;
            volume = etat.v;
            var liste = [];
            for (var i = 0; i <= volumeMax; i++) {
                liste.push('' + i);
            }
            this.pret = false;
            this.crans = liste;
            this.choix = volume;
            this.pourcent = Math.round(volume * 100 / volumeMax);
            this.pret = true;
            setTimeout(function () { page.prendreMolette(true); }, 100);
        } else if (etat.v !== volume && maintenant() - derniereRotation > SILENCE_VOLUME) {
            volume = etat.v;
            this.choix = volume;
            this.pourcent = Math.round(volume * 100 / volumeMax);
        }
    },
    tourner(e) {
        var valeur = Number(e.newSelected);
        if (valeur === volume) {
            return;
        }
        volume = valeur;
        derniereRotation = maintenant();
        this.pourcent = Math.round(volume * 100 / volumeMax);
        liaison.volume(volume);
    },
    basculer() {
        // L'icone change tout de suite, puis le telephone confirme
        this.lecture = !this.lecture;
        liaison.commande(this.lecture ? 'lecture' : 'pause');
    },
    precedent() {
        liaison.commande('precedent');
    },
    suivant() {
        liaison.commande('suivant');
    },
    balayer(e) {
        if (e.direction === 'right') {
            app.terminate();
        }
    }
};
