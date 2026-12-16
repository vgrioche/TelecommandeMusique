package fr.proip.montremusique;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.huawei.wearengine.HiWear;
import com.huawei.wearengine.auth.AuthCallback;
import com.huawei.wearengine.auth.Permission;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Écran de réglage, utile une seule fois. */
public final class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout page;
    private TextView etat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int marge = Math.round(20 * getResources().getDisplayMetrics().density);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(marge, marge, marge, marge);

        etat = texte("");
        bouton("1. Autoriser l'accès aux notifications",
                () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        bouton("2. Autoriser dans Huawei Santé", this::autoriserHuawei);
        bouton("3. Reconnecter la montre", ServiceMontre::reconnecter);

        String empreinte = empreinte();
        texte("Empreinte SHA-256 de cette application, à reporter dans la montre :\n" + empreinte);
        bouton("Copier l'empreinte", () -> {
            getSystemService(ClipboardManager.class)
                    .setPrimaryClip(ClipData.newPlainText("Empreinte", empreinte));
            message("Empreinte copiée");
        });

        ScrollView defilement = new ScrollView(this);
        defilement.addView(page);
        setContentView(defilement);
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualiser();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    private void actualiser() {
        boolean acces = getSystemService(NotificationManager.class)
                .isNotificationListenerAccessGranted(new ComponentName(this, ServiceMontre.class));
        etat.setText("Accès aux notifications : " + (acces ? "accordé" : "à accorder")
                + "\nMontre : " + ServiceMontre.statut);
        handler.postDelayed(this::actualiser, 1000);
    }

    private void autoriserHuawei() {
        HiWear.getAuthClient(this).requestPermission(new AuthCallback() {
            @Override
            public void onOk(Permission[] permissions) {
                runOnUiThread(() -> {
                    message("Autorisation accordée");
                    ServiceMontre.reconnecter();
                });
            }

            @Override
            public void onCancel() {
                runOnUiThread(() -> message("Autorisation refusée"));
            }
        }, Permission.DEVICE_MANAGER)
                .addOnFailureListener(e -> message("Huawei Santé : " + e.getMessage()));
    }

    private String empreinte() {
        try {
            Signature[] signatures = getPackageManager()
                    .getPackageInfo(getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo.getApkContentsSigners();
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray());
            StringBuilder hexa = new StringBuilder();
            for (byte b : hash) {
                hexa.append(String.format("%02X", b));
            }
            return hexa.toString();
        } catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private TextView texte(String contenu) {
        TextView vue = new TextView(this);
        vue.setText(contenu);
        vue.setTextSize(16);
        vue.setPadding(0, 16, 0, 16);
        page.addView(vue);
        return vue;
    }

    private void bouton(String titre, Runnable action) {
        Button vue = new Button(this);
        vue.setText(titre);
        vue.setAllCaps(false);
        vue.setOnClickListener(v -> action.run());
        page.addView(vue);
    }

    private void message(String contenu) {
        Toast.makeText(this, contenu, Toast.LENGTH_LONG).show();
    }
}
