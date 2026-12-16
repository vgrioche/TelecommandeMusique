package fr.proip.montremusique;

import android.content.ComponentName;
import android.content.Context;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.view.KeyEvent;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.List;

/** Pilote le lecteur actif du téléphone, Deezer en priorité. */
final class Lecteur {

    private static final String DEEZER = "deezer.android.app";
    private static final int LONGUEUR_MAX = 60;

    private final AudioManager audio;
    private final MediaSessionManager sessions;
    private final ComponentName service;
    private final Handler handler;
    private final Runnable changement;
    private MediaController actif;

    private final MediaController.Callback suivi = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            changement.run();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            changement.run();
        }

        @Override
        public void onAudioInfoChanged(MediaController.PlaybackInfo info) {
            changement.run();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener surSessions = this::choisir;

    Lecteur(Context context, ComponentName service, Handler handler, Runnable changement) {
        this.audio = context.getSystemService(AudioManager.class);
        this.sessions = context.getSystemService(MediaSessionManager.class);
        this.service = service;
        this.handler = handler;
        this.changement = changement;
    }

    void demarrer() {
        sessions.addOnActiveSessionsChangedListener(surSessions, service, handler);
        choisir(sessions.getActiveSessions(service));
    }

    void arreter() {
        sessions.removeOnActiveSessionsChangedListener(surSessions);
        choisir(Collections.emptyList());
    }

    private void choisir(List<MediaController> liste) {
        MediaController choix = null;
        if (liste != null) {
            for (MediaController c : liste) {
                if (DEEZER.equals(c.getPackageName())) {
                    choix = c;
                    break;
                }
                if (choix == null || (!enLecture(choix) && enLecture(c))) {
                    choix = c;
                }
            }
        }
        if (actif != null) {
            actif.unregisterCallback(suivi);
        }
        actif = choix;
        if (actif != null) {
            actif.registerCallback(suivi, handler);
        }
        changement.run();
    }

    private static boolean enLecture(MediaController c) {
        PlaybackState etat = c.getPlaybackState();
        return etat != null && (etat.getState() == PlaybackState.STATE_PLAYING
                || etat.getState() == PlaybackState.STATE_BUFFERING);
    }

    void lecture() {
        if (actif != null) {
            actif.getTransportControls().play();
        } else {
            // Aucun lecteur ouvert : Android relance le dernier utilisé, s'il l'accepte
            touche(KeyEvent.KEYCODE_MEDIA_PLAY);
        }
    }

    void pause() {
        if (actif != null) {
            actif.getTransportControls().pause();
        }
    }

    void suivant() {
        if (actif != null) {
            actif.getTransportControls().skipToNext();
        }
    }

    void precedent() {
        if (actif != null) {
            actif.getTransportControls().skipToPrevious();
        }
    }

    private void touche(int code) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    /** Vrai quand la lecture est diffusée ailleurs (Chromecast...). */
    private boolean distant() {
        return actif != null && actif.getPlaybackInfo() != null
                && actif.getPlaybackInfo().getPlaybackType()
                == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE;
    }

    private int volumeMax() {
        return distant() ? actif.getPlaybackInfo().getMaxVolume()
                : audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    }

    void volume(int niveau) {
        int valeur = Math.max(0, Math.min(niveau, volumeMax()));
        if (distant()) {
            actif.setVolumeTo(valeur, 0);
            return;
        }
        try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, valeur, 0);
        } catch (SecurityException e) {
            // Refusé par Android en mode Ne pas déranger
        }
    }

    String etat() {
        JSONObject json = new JSONObject();
        try {
            MediaMetadata infos = actif == null ? null : actif.getMetadata();
            if (infos != null) {
                json.put("t", court(infos.getString(MediaMetadata.METADATA_KEY_TITLE)));
                json.put("a", court(infos.getString(MediaMetadata.METADATA_KEY_ARTIST)));
            }
            json.put("p", actif != null && enLecture(actif) ? 1 : 0);
            json.put("v", distant() ? actif.getPlaybackInfo().getCurrentVolume()
                    : audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            json.put("m", volumeMax());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json.toString();
    }

    private static String court(String texte) {
        if (texte == null) {
            return "";
        }
        return texte.length() <= LONGUEUR_MAX ? texte : texte.substring(0, LONGUEUR_MAX);
    }
}
