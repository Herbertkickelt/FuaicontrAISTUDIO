package com.fullaicontr;

import android.app.DownloadManager;
import android.app.ProgressDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hugging Face Hub browser for GGUF repositories and direct file downloads. */
public class HuggingFaceModelCenterActivity extends AppCompatActivity {
    private LinearLayout results;
    private EditText searchInput;
    private TextView status;
    private volatile boolean searching;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Prefs prefs = new Prefs(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getDarkMode()
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(12);
        root.setPadding(pad, pad, pad, pad);
        Toolbar toolbar = new Toolbar(this);
        toolbar.setTitle("Hugging Face · GGUF Model Center");
        toolbar.setNavigationIcon(android.R.drawable.ic_media_previous);
        toolbar.setNavigationOnClickListener(v -> finish());
        root.addView(toolbar);

        TextView intro = new TextView(this);
        intro.setText("GGUF-Repositories auf Hugging Face suchen, eine konkrete .gguf-Datei auswählen und in Android/Download/FuaicontrModels speichern. Große Modelle benötigen entsprechend viel freien Speicher und RAM.");
        intro.setPadding(0, dp(8), 0, dp(8));
        root.addView(intro);
        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
        searchInput.setHint("z. B. Qwen GGUF, Llama 3.1, Gemma");
        root.addView(searchInput);
        Button search = new Button(this);
        search.setText("Hugging Face durchsuchen");
        search.setOnClickListener(v -> searchModels());
        root.addView(search);
        status = new TextView(this);
        status.setText("Suche nach GGUF-Repositories. Internetverbindung erforderlich.");
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);
        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        if (getSupportActionBar() == null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void searchModels() {
        final String query = searchInput.getText().toString().trim();
        if (query.isEmpty()) { searchInput.setError("Suchbegriff eingeben"); return; }
        if (searching) return;
        searching = true;
        status.setText("Hugging Face wird durchsucht …");
        results.removeAllViews();
        new Thread(() -> {
            try {
                String endpoint = "https://huggingface.co/api/models?search="
                        + enc(query) + "&filter=gguf&sort=downloads&direction=-1&limit=30";
                JSONArray models = new JSONArray(httpGet(endpoint));
                runOnUiThread(() -> {
                    searching = false;
                    status.setText(models.length() + " GGUF-Repositories gefunden. Repository antippen, um Dateien zu sehen.");
                    for (int i = 0; i < models.length(); i++) {
                        JSONObject item = models.optJSONObject(i);
                        if (item == null) continue;
                        String id = item.optString("id", item.optString("modelId", ""));
                        if (id.isEmpty()) continue;
                        long downloads = item.optLong("downloads", 0);
                        long likes = item.optLong("likes", 0);
                        String pipeline = item.optString("pipeline_tag", "Modell");
                        Button row = new Button(this);
                        row.setText(id + "\n" + pipeline + " · Downloads: " + downloads + " · Likes: " + likes);
                        row.setAllCaps(false);
                        row.setOnClickListener(v -> loadFiles(id));
                        results.addView(row);
                    }
                    if (models.length() == 0) addMessage("Keine passenden GGUF-Repositories gefunden. Anderen Suchbegriff versuchen.");
                });
            } catch (Exception e) {
                runOnUiThread(() -> { searching = false; status.setText("Suche fehlgeschlagen: " + message(e)); });
            }
        }, "hf-model-search").start();
    }

    private void loadFiles(String repo) {
        status.setText("Dateien werden geladen: " + repo);
        new Thread(() -> {
            try {
                String endpoint = "https://huggingface.co/api/models/" + encodePath(repo)
                        + "/tree/main?recursive=true&expand=true";
                JSONArray files = new JSONArray(httpGet(endpoint));
                List<FileItem> ggufs = new ArrayList<>();
                for (int i = 0; i < files.length(); i++) {
                    JSONObject f = files.optJSONObject(i);
                    if (f == null) continue;
                    String path = f.optString("path", "");
                    if (path.toLowerCase(Locale.ROOT).endsWith(".gguf")
                            && "file".equalsIgnoreCase(f.optString("type", "file"))) {
                        ggufs.add(new FileItem(path, f.optLong("size", -1)));
                    }
                }
                runOnUiThread(() -> {
                    status.setText(repo + " · " + ggufs.size() + " GGUF-Dateien");
                    results.removeAllViews();
                    if (ggufs.isEmpty()) { addMessage("Keine .gguf-Dateien im main-Branch gefunden."); return; }
                    for (FileItem file : ggufs) {
                        Button row = new Button(this);
                        row.setAllCaps(false);
                        row.setText(file.path + "\n" + sizeText(file.size) + " · herunterladen");
                        row.setOnClickListener(v -> confirmDownload(repo, file));
                        results.addView(row);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Dateiliste konnte nicht geladen werden: " + message(e)));
            }
        }, "hf-file-list").start();
    }

    private void confirmDownload(String repo, FileItem file) {
        String fileName = file.path.substring(file.path.lastIndexOf('/') + 1);
        new android.app.AlertDialog.Builder(this)
                .setTitle("GGUF herunterladen")
                .setMessage("Repository: " + repo + "\nDatei: " + file.path + "\nGröße: " + sizeText(file.size)
                        + "\n\nZiel: Download/FuaicontrModels/" + fileName
                        + "\n\nPrüfe vor dem Start deinen freien Speicherplatz.")
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Herunterladen", (d, w) -> enqueueDownload(repo, file))
                .show();
    }

    private void enqueueDownload(String repo, FileItem file) {
        try {
            String url = "https://huggingface.co/" + encodePath(repo) + "/resolve/main/"
                    + encodePath(file.path) + "?download=true";
            String name = file.path.substring(file.path.lastIndexOf('/') + 1)
                    .replaceAll("[^A-Za-z0-9._-]", "_");
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle("Fuaicontr · " + name);
            request.setDescription(repo + " · GGUF-Modell");
            request.setMimeType("application/octet-stream");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "FuaicontrModels/" + name);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            long id = manager.enqueue(request);
            status.setText("Download gestartet: " + name + " (Download-ID " + id + ")\nZiel: Download/FuaicontrModels/");
            Toast.makeText(this, "GGUF-Download gestartet", Toast.LENGTH_LONG).show();
            monitorDownload(manager, id, name);
        } catch (Exception e) {
            status.setText("Download konnte nicht gestartet werden: " + message(e));
        }
    }

    private void monitorDownload(DownloadManager manager, long id, String name) {
        new Thread(() -> {
            boolean done = false;
            while (!done && !isFinishing()) {
                DownloadManager.Query q = new DownloadManager.Query().setFilterById(id);
                android.database.Cursor c = null;
                try {
                    c = manager.query(q);
                    if (c != null && c.moveToFirst()) {
                        int state = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        long sofar = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        if (state == DownloadManager.STATUS_SUCCESSFUL) {
                            done = true;
                            runOnUiThread(() -> status.setText("Download abgeschlossen: " + name
                                    + "\nDatei: Download/FuaicontrModels/" + name
                                    + "\nDu kannst die GGUF-Datei jetzt über ‚GGUF-Modell starten‘ laden."));
                        } else if (state == DownloadManager.STATUS_FAILED) {
                            done = true;
                            int reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                            runOnUiThread(() -> status.setText("Download fehlgeschlagen (Android-Code " + reason + ")."));
                        } else if (state == DownloadManager.STATUS_RUNNING || state == DownloadManager.STATUS_PENDING) {
                            String progress = total > 0 ? String.format(Locale.GERMAN, "%.1f%%",
                                    (100.0 * sofar / total)) : sizeText(sofar);
                            runOnUiThread(() -> status.setText("Download läuft: " + name + " · " + progress));
                        }
                    } else done = true;
                } catch (Exception ignored) { done = true; }
                finally { if (c != null) c.close(); }
                if (!done) try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
            }
        }, "hf-download-monitor").start();
    }

    private void addMessage(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setPadding(dp(8), dp(12), dp(8), dp(12));
        results.addView(view);
    }

    private static String httpGet(String address) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "FuaicontrAIStudio/1.0 (Android; GGUF model browser)");
        c.setRequestProperty("Accept", "application/json");
        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder out = new StringBuilder();
        if (in != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) out.append(line);
            reader.close();
        }
        c.disconnect();
        if (code < 200 || code >= 300) throw new IllegalStateException("Hugging Face HTTP " + code + ": " + out);
        return out.toString();
    }

    private static String enc(String value) throws Exception { return URLEncoder.encode(value, "UTF-8"); }
    private static String encodePath(String path) throws Exception {
        String[] parts = path.split("/");
        StringBuilder b = new StringBuilder();
        for (String part : parts) { if (b.length() > 0) b.append('/'); b.append(enc(part).replace("+", "%20")); }
        return b.toString();
    }
    private static String sizeText(long bytes) {
        if (bytes < 0) return "Größe unbekannt";
        if (bytes < 1024) return bytes + " B";
        double n = bytes; String[] u = {"KB", "MB", "GB", "TB"}; int i = -1;
        do { n /= 1024.0; i++; } while (n >= 1024 && i < u.length - 1);
        return new DecimalFormat("0.##").format(n) + " " + u[i];
    }
    private static String message(Exception e) { return e.getMessage() == null ? e.toString() : e.getMessage(); }
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private static final class FileItem {
        final String path; final long size;
        FileItem(String path, long size) { this.path = path; this.size = size; }
    }
}
