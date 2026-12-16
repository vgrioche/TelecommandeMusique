package fr.proip.montremusique;

import android.content.ComponentName;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.util.Log;

import com.huawei.wearengine.HiWear;
import com.huawei.wearengine.device.Device;
import com.huawei.wearengine.p2p.Message;
import com.huawei.wearengine.p2p.P2pClient;
import com.huawei.wearengine.p2p.Receiver;
import com.huawei.wearengine.p2p.SendCallback;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reçoit les commandes de la montre. Android garde ce service actif tant que
 * l'accès aux notifications est accordé. Le contenu des notifications n'est jamais lu.
 */
public final class ServiceMontre extends NotificationListenerService {

    private static final String TAG = "MontreMusique";
    private static final long NOUVEL_ESSAI = 30_000;
    /** La montre se signale toutes les 15 s : au-delà, son application est fermée. */
    private static final long MONTRE_ACTIVE = 40_000;

    static volatile String statut = "Service arrêté";
    private static ServiceMontre instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable connexion = this::connecter;
    private final Runnable envoi = this::envoyerEtat;
    private final Receiver recepteur = this::recevoir;

    private Lecteur lecteur;
    private P2pClient client;
    private Device montre;
    private long dernierMessage;

    @Override
    public void onListenerConnected() {
        fermer();
        instance = this;
        lecteur = new Lecteur(this, new ComponentName(this, ServiceMontre.class), handler,
                this::programmerEnvoi);
        lecteur.demarrer();
        client = HiWear.getP2pClient(this);
        client.setPeerPkgName(getString(R.string.montre_paquet));
        client.setPeerFingerPrint(getString(R.string.montre_empreinte));
        connecter();
    }

    @Override
    public void onListenerDisconnected() {
        fermer();
    }

    @Override
    public void onDestroy() {
        fermer();
        super.onDestroy();
    }

    private void fermer() {
        handler.removeCallbacksAndMessages(null);
        if (lecteur != null) {
            lecteur.arreter();
            lecteur = null;
        }
        if (client != null) {
            client.unregisterReceiver(recepteur);
            client = null;
        }
        handler.removeCallbacksAndMessages(null);
        montre = null;
        dernierMessage = 0;
        if (instance == this) {
            instance = null;
            statut = "Service arrêté";
        }
    }

    /** Appelé par l'écran de réglage. */
    static void reconnecter() {
        if (instance != null) {
            instance.connecter();
        }
    }

    private void connecter() {
        handler.removeCallbacks(connexion);
        if (client == null) {
            return;
        }
        statut = "Recherche de la montre...";
        HiWear.getDeviceClient(this).getBondedDevices()
                .addOnSuccessListener(this::inscrire)
                .addOnFailureListener(e -> echec("Huawei Santé refuse l'accès", e));
    }

    private void inscrire(List<Device> appareils) {
        if (client == null) {
            return;
        }
        montre = null;
        for (Device appareil : appareils) {
            if (appareil.isConnected()) {
                montre = appareil;
                break;
            }
        }
        if (montre == null) {
            echec("Aucune montre connectée", null);
            return;
        }
        String nom = montre.getName();
        client.registerReceiver(montre, recepteur)
                .addOnSuccessListener(v -> statut = "Prêt : " + nom)
                .addOnFailureListener(e -> echec("Écoute de la montre impossible", e));
    }

    private void echec(String raison, Exception e) {
        statut = e == null ? raison : raison + " (" + e.getMessage() + ")";
        Log.w(TAG, raison, e);
        handler.removeCallbacks(connexion);
        if (client != null) {
            handler.postDelayed(connexion, NOUVEL_ESSAI);
        }
    }

    private void recevoir(Message message) {
        if (message == null || message.getType() != Message.MESSAGE_TYPE_DATA) {
            return;
        }
        String texte = new String(message.getData(), StandardCharsets.UTF_8);
        handler.post(() -> executer(texte));
    }

    private void executer(String texte) {
        if (lecteur == null) {
            return;
        }
        dernierMessage = SystemClock.elapsedRealtime();
        try {
            JSONObject json = new JSONObject(texte);
            switch (json.optString("c")) {
                case "lecture":
                    lecteur.lecture();
                    break;
                case "pause":
                    lecteur.pause();
                    break;
                case "suivant":
                    lecteur.suivant();
                    break;
                case "precedent":
                    lecteur.precedent();
                    break;
                case "volume":
                    lecteur.volume(json.getInt("v"));
                    break;
                case "etat":
                    break;
                default:
                    return;
            }
            programmerEnvoi();
        } catch (JSONException e) {
            Log.w(TAG, "Message illisible", e);
        }
    }

    /** Regroupe les changements rapprochés en un seul message. */
    private void programmerEnvoi() {
        handler.removeCallbacks(envoi);
        handler.postDelayed(envoi, 250);
    }

    private void envoyerEtat() {
        boolean active = dernierMessage != 0
                && SystemClock.elapsedRealtime() - dernierMessage < MONTRE_ACTIVE;
        if (!active || client == null || montre == null || lecteur == null) {
            return;
        }
        Message message = new Message.Builder()
                .setPayload(lecteur.etat().getBytes(StandardCharsets.UTF_8))
                .build();
        client.send(montre, message, new SendCallback() {
            @Override
            public void onSendResult(int code) {
                if (code != 207) {
                    Log.w(TAG, "Envoi à la montre refusé, code " + code);
                }
            }

            @Override
            public void onSendProgress(long progress) {
            }
        }).addOnFailureListener(e -> Log.w(TAG, "Envoi à la montre impossible", e));
    }
}
