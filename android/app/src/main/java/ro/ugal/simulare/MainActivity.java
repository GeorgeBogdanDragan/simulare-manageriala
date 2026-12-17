package ro.ugal.simulare;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/**
 * Simulare Managerială pe tabletă: aplicația profesorului într-un WebView pe tot ecranul.
 * Datele se sincronizează prin cloud cu laptopul (din pagină); versiunile noi vin din GitHub Releases.
 */
public class MainActivity extends Activity {
    private WebView web;
    private SharedPreferences prefs;

    /** Punte apelată din pagină (window.Android). */
    public class Bridge {
        @JavascriptInterface
        public void checkUpdates() { runOnUiThread(() -> { lastAppCheck = 0; checkForAppUpdate(true); }); }

        @JavascriptInterface
        public String appVersion() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public boolean copy(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null) return false;
            cm.setPrimaryClip(ClipData.newPlainText("Simulare Managerială", text));
            return true;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // ecranul nu se stinge în seminar
        prefs = getSharedPreferences("sm", MODE_PRIVATE);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(243, 245, 248));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);           // datele jocului pe tabletă
        s.setAllowFileAccess(true);
        s.setTextZoom(100);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith("http")) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); return true; }
                return false;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/www/index.html");
        checkForAppUpdate();
    }

    // ---------- actualizarea aplicației (APK nou din GitHub Releases) ----------
    private long lastAppCheck = 0;
    private boolean appDialogOpen = false;

    private long installedCode() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception e) { return Long.MAX_VALUE; }
    }

    private void checkForAppUpdate() { checkForAppUpdate(false); }

    private void checkForAppUpdate(boolean manual) {
        long now = System.currentTimeMillis();
        if ((!manual && now - lastAppCheck < 3 * 3600 * 1000L) || appDialogOpen) return;
        lastAppCheck = now;
        final String url = getString(R.string.app_update_url).trim();
        if (url.isEmpty()) return;
        new Thread(() -> {
            try {
                JSONObject v = new JSONObject(new String(get(url + "?t=" + now), StandardCharsets.UTF_8));
                long code = v.getLong("versionCode");
                if (code <= installedCode()) {
                    if (manual) runOnUiThread(() -> Toast.makeText(this, "Aveți ultima versiune a aplicației.", Toast.LENGTH_LONG).show());
                    return;
                }
                if (!manual && prefs.getLong("skipApp", 0) == code) return;
                String apk = v.getString("url");
                String name = v.optString("versionName", "");
                String notes = v.optString("notes", "");
                runOnUiThread(() -> askAppUpdate(code, name, notes, apk));
            } catch (Exception e) {
                if (manual) runOnUiThread(() -> Toast.makeText(this, "Nu am putut verifica: tableta nu e conectată la internet.", Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void askAppUpdate(long code, String name, String notes, String apk) {
        if (isFinishing()) return;
        appDialogOpen = true;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Versiune nouă: " + name)
                .setMessage((notes.isEmpty() ? "" : notes + "\n\n") + "Datele jocului rămân pe tabletă și în cloud.")
                .setPositiveButton("Instalează", (d, w) -> { appDialogOpen = false; downloadApk(apk); })
                .setNegativeButton("Mai târziu", (d, w) -> appDialogOpen = false)
                .setNeutralButton("Sari peste", (d, w) -> { appDialogOpen = false; prefs.edit().putLong("skipApp", code).apply(); })
                .setOnCancelListener(d -> appDialogOpen = false)
                .show();
    }

    private void downloadApk(String url) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, "Permiteți instalarea din această aplicație, apoi reveniți: actualizarea vă va fi propusă din nou.", Toast.LENGTH_LONG).show();
            lastAppCheck = 0;
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        Toast.makeText(this, "Se descarcă noua versiune…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                byte[] b = get(url);
                if (b.length < 100000) throw new java.io.IOException("descărcare incompletă");
                File f = ApkProvider.file(this);
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); }
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(Uri.parse("content://ro.ugal.simulare.apk/app.apk"), "application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                runOnUiThread(() -> startActivity(i));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Actualizarea nu s-a putut descărca: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    /** Descarcă un fișier; urmează și redirecționările (GitHub trimite fișierele de pe alt server). */
    private static byte[] get(String url) throws Exception {
        for (int hop = 0; hop < 5; hop++) {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(6000);
            c.setReadTimeout(60000);
            c.setUseCaches(false);
            int st = c.getResponseCode();
            String loc = c.getHeaderField("Location");
            if (st >= 300 && st < 400 && loc != null) { url = new URL(new URL(url), loc).toString(); c.disconnect(); continue; }
            if (st >= 400) { c.disconnect(); throw new java.io.IOException("HTTP " + st); }
            try (InputStream in = c.getInputStream()) { return readAll(in); } finally { c.disconnect(); }
        }
        throw new java.io.IOException("prea multe redirecționări");
    }

    private static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[65536];
        int n;
        while ((n = in.read(b)) > 0) out.write(b, 0, n);
        return out.toByteArray();
    }

    /** Înapoi: închide fereastra cu codurile QR sau revine la Panou; din Panou iese. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.smBack ? String(smBack()) : 'false'", r -> {
            if (r == null || !r.contains("true")) moveTaskToBack(true);
        });
    }

    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); if (prefs != null) checkForAppUpdate(); }
}
