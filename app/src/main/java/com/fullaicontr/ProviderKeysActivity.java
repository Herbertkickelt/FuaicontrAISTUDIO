package com.fullaicontr;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * API-Keys eintragen (Nutzeranforderung): EIN extra Screen, der ALLE Provider zeigt —
 * pro Provider NUR ein Key-Feld (Auto-Save, keine URLs/Modelle/sonstiges einzutragen).
 * Speicherung: EncryptedSharedPreferences + Auto-Sync zur Sicherungsdatei.
 */
public class ProviderKeysActivity extends AppCompatActivity {

    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        if (prefs.getDarkMode()) AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        else AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        CrashLog.install(this);
        setContentView(R.layout.activity_provider_keys);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        LinearLayout rows = findViewById(R.id.keyRows);
        java.util.List<String> providers = ApiClient.getAllProviderNames(prefs);
        java.util.Collections.sort(providers, String.CASE_INSENSITIVE_ORDER);

        rows.addView(note("API-Key eintragen — wird automatisch gespeichert. Reihenfolge beim Agent: getestete Gratis-Anbieter zuerst (unger filterbar in den Einstellungen)."));

        Button localDiscovery = new Button(this);
        localDiscovery.setText("🖥 Lokale Modelle erkennen (Ollama / LM Studio / llama.cpp)");
        localDiscovery.setContentDescription("Lokale Ollama-, LM-Studio- und llama.cpp-Modelle erkennen");
        localDiscovery.setOnClickListener(v -> discoverLocalModels());
        rows.addView(localDiscovery);

        Button hfModelCenter = new Button(this);
        hfModelCenter.setText("🔎 Hugging Face: GGUF-Modelle suchen & herunterladen");
        hfModelCenter.setContentDescription("Hugging Face GGUF-Modelle suchen und herunterladen");
        hfModelCenter.setOnClickListener(v -> startActivity(
                new android.content.Intent(this, HuggingFaceModelCenterActivity.class)));
        rows.addView(hfModelCenter);

        Button startLocalModel = new Button(this);
        startLocalModel.setText("▶ GGUF-Modell starten (llama.cpp / Termux)");
        startLocalModel.setContentDescription("Lokales GGUF-Modell auf diesem Gerät starten");
        startLocalModel.setOnClickListener(v -> showLlamaStartDialog());
        rows.addView(startLocalModel);

        Button installLocalRuntime = new Button(this);
        installLocalRuntime.setText("⚙ llama.cpp Runtime in Termux einrichten");
        installLocalRuntime.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("llama.cpp Runtime bauen")
                    .setMessage("Termux installiert bei Bedarf Git, CMake, Ninja und Clang und baut llama-server. "
                            + "Das kann je nach Gerät und Speicherplatz länger dauern. "
                            + "Build-Log: ~/.fullaicontr_llama_build.log.")
                    .setNegativeButton("Abbrechen", null)
                    .setPositiveButton("Build starten", (d, w) -> {
                        try {
                            TermuxLlamaBridge.installRuntime(this);
                            Toast.makeText(this, "Build-Auftrag an Termux gesendet", Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            new AlertDialog.Builder(this).setTitle("Termux nicht erreichbar")
                                    .setMessage(e.getMessage() == null ? e.toString() : e.getMessage())
                                    .setPositiveButton("OK", null).show();
                        }
                    }).show();
        });
        rows.addView(installLocalRuntime);

        Button stopLocalModel = new Button(this);
        stopLocalModel.setText("⏹ Lokales llama.cpp-Modell stoppen");
        stopLocalModel.setOnClickListener(v -> showLlamaStopDialog());
        rows.addView(stopLocalModel);

        rows.addView(note("Lokaler Start benötigt Termux + llama.cpp/llama-server. Die App steuert den Prozess über Termux RUN_COMMAND; das Modell bleibt lokal auf dem Gerät."));

        Button computerDiscovery = new Button(this);
        computerDiscovery.setText("🔒 PC-/LAN-Modellserver verbinden (HTTPS)");
        computerDiscovery.setContentDescription("HTTPS-Modellserver auf einem anderen Gerät verbinden");
        computerDiscovery.setOnClickListener(v -> connectComputerModelServer());
        rows.addView(computerDiscovery);

        for (String prov : providers) {
            ProviderInfo info = ApiClient.getProviderInfo(prov, prefs);
            boolean needs = ApiClient.needsKey(prov, prefs);
            String key = ApiClient.keyFor(prov, prefs);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (8 * getResources().getDisplayMetrics().density);
            row.setPadding(0, pad, 0, pad);

            TextView name = new TextView(this);
            String status = !needs ? "🟢 ohne Key nutzbar" : (!key.isEmpty() ? "🟡 Key vorhanden" : "⚪ Key fehlt");
            name.setText(prov + "  ·  " + status);
            name.setTextSize(14);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(name);
            ProviderQuotaCatalog.Policy quota = ProviderQuotaCatalog.get(prov);
            String quotaText = quota != null ? quota.summary
                    : (info == null ? "" : info.freeInfo);
            if (quotaText != null && !quotaText.isEmpty()) {
                TextView fi = new TextView(this);
                fi.setText("  ↳ " + quotaText
                        + (quota != null ? "\\nStand: " + ProviderQuotaCatalog.VERIFIED_AT
                        + "\\nQuelle: " + quota.sourceUrl : ""));
                fi.setTextSize(11);
                if (quota != null) {
                    fi.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);
                    fi.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
                }
                row.addView(fi);
            }

            EditText keyInput = new EditText(this);
            keyInput.setHint(needs ? "API-Key hier eintragen" : "(optional — normalerweise leer lassen)");
            keyInput.setText(key);
            keyInput.setTextSize(13);
            keyInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            row.addView(keyInput);

            // 💾 Auto-Save: 500 ms nach dem Tippen wird der Key automatisch gespeichert
            final String[] lastSaved = {key};
            keyInput.addTextChangedListener(new TextWatcher() {
                private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
                private Runnable pending;
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) {
                    if (pending != null) h.removeCallbacks(pending);
                    pending = () -> {
                        String v = keyInput.getText().toString().trim();
                        if (v.equals(lastSaved[0])) return;   // nur bei echter Änderung
                        prefs.setApiKey(prov, v);
                        lastSaved[0] = v;
                        name.setText(prov + "  ·  " + (!needs ? "🟢 ohne Key nutzbar" : (v.isEmpty() ? "⚪ Key fehlt" : "🟡 Key vorhanden")));
                        // Sofort-Sync zur Sicherungsdatei (falls eingerichtet)
                        autoSync();
                    };
                    h.postDelayed(pending, 500);
                }
                private ProviderKeysActivity this2() { return ProviderKeysActivity.this; }
            });

            row.setBackgroundResource(R.drawable.chip_bg);
            rows.addView(row);
        }

        if (providers.isEmpty()) rows.addView(note("Keine Provider gefunden."));
    }

    private void discoverLocalModels() {
        Toast.makeText(this, "Lokale Laufzeiten werden geprüft …", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            java.util.List<LocalModelDiscovery.Result> runtimes =
                    new java.util.ArrayList<>(LocalModelDiscovery.discoverLocal());
            String configuredLlama = prefs.getProviderUrl("llama.cpp");
            if (configuredLlama != null && !configuredLlama.trim().isEmpty()) {
                try {
                    String customBase = configuredLlama.trim().replaceFirst("/v1/?$", "");
                    if (!customBase.equals(LocalModelDiscovery.LLAMA_CPP_URL)) {
                        runtimes.add(LocalModelDiscovery.discoverEndpoint("llama.cpp",
                                LocalModelDiscovery.validateBaseUrl(customBase)));
                    }
                } catch (Exception ignored) { }
            }
            java.util.List<String> choices = new java.util.ArrayList<>();
            java.util.List<LocalModelDiscovery.Result> choiceRuntime =
                    new java.util.ArrayList<>();
            java.util.List<String> choiceModels = new java.util.ArrayList<>();
            for (LocalModelDiscovery.Result runtime : runtimes) {
                if (!runtime.reachable) continue;
                if (runtime.models.isEmpty()) {
                    choices.add(runtime.runtime + " · erreichbar, keine Modelle erkannt");
                    choiceRuntime.add(runtime);
                    choiceModels.add("");
                } else {
                    for (String model : runtime.models) {
                        choices.add(runtime.runtime + " · " + model);
                        choiceRuntime.add(runtime);
                        choiceModels.add(model);
                    }
                }
            }
            runOnUiThread(() -> {
                if (choices.isEmpty()) {
                    new AlertDialog.Builder(this)
                            .setTitle("Keine lokalen Laufzeiten gefunden")
                            .setMessage("Ollama (11434), LM Studio (1234) oder llama.cpp (8080) "
                                    + "müssen auf dem Gerät oder in einem erlaubten HTTP-/HTTPS-Zugriff erreichbar sein.")
                            .setPositiveButton("OK", null).show();
                    return;
                }
                new AlertDialog.Builder(this)
                        .setTitle("Lokales Modell auswählen")
                        .setItems(choices.toArray(new String[0]), (dialog, which) -> {
                            LocalModelDiscovery.Result runtime = choiceRuntime.get(which);
                            String model = choiceModels.get(which);
                            if (runtime.runtime.equals("Ollama")) {
                                prefs.setProviderUrl("Ollama",
                                        LocalModelDiscovery.openAiBase("Ollama", runtime.baseUrl));
                                if (!model.isEmpty()) prefs.setProviderModel("Ollama", model);
                            } else if (runtime.runtime.equals("LM Studio")) {
                                prefs.setProviderUrl("LM Studio",
                                        LocalModelDiscovery.openAiBase("LM Studio", runtime.baseUrl));
                                if (!model.isEmpty()) prefs.setProviderModel("LM Studio", model);
                            } else if (runtime.runtime.equals("llama.cpp")) {
                                prefs.setProviderUrl("llama.cpp",
                                        LocalModelDiscovery.openAiBase("llama.cpp", runtime.baseUrl));
                                if (!model.isEmpty()) prefs.setProviderModel("llama.cpp", model);
                            } else {
                                prefs.setProviderUrl("LocalLLM", runtime.baseUrl);
                            }
                            Toast.makeText(this, "Lokales Modell gewählt: "
                                    + (model.isEmpty() ? runtime.runtime : model),
                                    Toast.LENGTH_LONG).show();
                        }).setNegativeButton("Abbrechen", null).show();
            });
        }, "local-model-discovery").start();
    }

    private void showLlamaStartDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, 0, pad, 0);

        android.app.ActivityManager.MemoryInfo memory = new android.app.ActivityManager.MemoryInfo();
        ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(memory);
        String ramHint = String.format(java.util.Locale.GERMAN, "%.1f GB RAM aktuell verfügbar. ",
                memory.availMem / (1024.0 * 1024.0 * 1024.0));
        TextView hint = note(ramHint + "Pfad zur GGUF-Datei und zur ausführbaren llama-server-Datei in Termux. "
                + "Standard: llama.cpp aus dem Quellcode in ~/llama.cpp/build-fullaicontr/bin gebaut. "
                + "Für Dateien im Download-Ordner vorher in Termux termux-setup-storage ausführen. "
                + "Mit kleinem Kontext (2048) starten; Modellgröße muss in den freien RAM passen.");
        form.addView(hint);

        EditText serverPath = new EditText(this);
        serverPath.setSingleLine(true);
        serverPath.setText("/data/data/com.termux/files/home/llama.cpp/build-fullaicontr/bin/llama-server");
        serverPath.setHint("Absoluter Pfad zu llama-server");
        form.addView(serverPath);

        EditText modelPath = new EditText(this);
        modelPath.setSingleLine(true);
        modelPath.setText("/storage/emulated/0/Download/model.gguf");
        modelPath.setHint("/storage/emulated/0/Download/model.gguf");
        form.addView(modelPath);

        EditText portInput = new EditText(this);
        portInput.setSingleLine(true);
        portInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        portInput.setText("8080");
        portInput.setHint("Port");
        form.addView(portInput);

        EditText contextInput = new EditText(this);
        contextInput.setSingleLine(true);
        contextInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        contextInput.setText("2048");
        contextInput.setHint("Kontextgröße (Tokens)");
        form.addView(contextInput);

        new AlertDialog.Builder(this)
                .setTitle("Lokales GGUF-Modell starten")
                .setMessage("Termux muss installiert sein. Zusätzlich: Android-Einstellungen → Apps → FullAiContr "
                        + "→ Berechtigungen → Zusätzliche Berechtigungen → „Run commands in Termux environment“ erlauben. "
                        + "In Termux ~/.termux/termux.properties muss allow-external-apps=true gesetzt und Termux neu gestartet werden. "
                        + "Der Server bindet ausschließlich an 127.0.0.1.")
                .setView(form)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Modell starten", (dialog, which) -> {
                    final int port, contextTokens;
                    try {
                        port = Integer.parseInt(portInput.getText().toString().trim());
                        contextTokens = Integer.parseInt(contextInput.getText().toString().trim());
                        TermuxLlamaBridge.start(this, serverPath.getText().toString().trim(),
                                modelPath.getText().toString().trim(), port, contextTokens);
                    } catch (Exception e) {
                        new AlertDialog.Builder(this).setTitle("Start nicht möglich")
                                .setMessage(e.getMessage() == null ? e.toString() : e.getMessage())
                                .setPositiveButton("OK", null).show();
                        return;
                    }
                    Toast.makeText(this, "Startauftrag an Termux gesendet. Modell wird geladen …",
                            Toast.LENGTH_LONG).show();
                    waitForLlamaServer(port, modelPath.getText().toString().trim());
                }).show();
    }

    private void showLlamaStopDialog() {
        EditText portInput = new EditText(this);
        portInput.setSingleLine(true);
        portInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        portInput.setText("8080");
        new AlertDialog.Builder(this).setTitle("llama.cpp stoppen")
                .setMessage("Port des von FullAiContr gestarteten Servers")
                .setView(portInput)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Stoppen", (d, w) -> {
                    try {
                        int port = Integer.parseInt(portInput.getText().toString().trim());
                        TermuxLlamaBridge.stop(this, port);
                        Toast.makeText(this, "Stop-Signal an Termux gesendet", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    private void waitForLlamaServer(int port, String modelPath) {
        new Thread(() -> {
            String base = "http://127.0.0.1:" + port;
            LocalModelDiscovery.Result found = null;
            for (int attempt = 0; attempt < 180; attempt++) {
                found = LocalModelDiscovery.discoverEndpoint("llama.cpp", base);
                if (found.reachable && !found.models.isEmpty()) break;
                try { Thread.sleep(1000); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            final LocalModelDiscovery.Result result = found;
            runOnUiThread(() -> {
                if (result != null && result.reachable && !result.models.isEmpty()) {
                    String providerBase = LocalModelDiscovery.openAiBase("llama.cpp", base);
                    String model = result.models.get(0);
                    prefs.setProviderUrl("llama.cpp", providerBase);
                    prefs.setProviderModel("llama.cpp", model);
                    Toast.makeText(this, "Lokales Modell bereit: " + model
                            + " · jetzt im Modellmenü „GGUF lokal“ auswählen",
                            Toast.LENGTH_LONG).show();
                } else {
                    new AlertDialog.Builder(this).setTitle("Modell lädt noch oder Start fehlgeschlagen")
                            .setMessage("Der Server antwortet noch nicht. Prüfe in Termux das Log: "
                                    + "~/.fullaicontr_llama_" + port + ".log"
                                    + "\\nPrüfe auch llama-server-Pfad, GGUF-Pfad und freien RAM.")
                            .setPositiveButton("OK", null).show();
                }
            });
        }, "llama-server-ready-check").start();
    }

    private void connectComputerModelServer() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, 0, pad, 0);

        Spinner runtimeInput = new Spinner(this);
        String[] runtimes = {"Ollama", "LM Studio / OpenAI-kompatibel"};
        runtimeInput.setAdapter(new android.widget.ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, runtimes));
        form.addView(runtimeInput);

        EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setHint("https://pc.example.com:11434");
        form.addView(urlInput);

        new AlertDialog.Builder(this)
                .setTitle("PC-Modellserver")
                .setMessage("HTTPS ist für andere Geräte erforderlich, damit Prompts und Modellanfragen nicht unverschlüsselt durchs LAN gehen. Basis-URL ohne API-Pfad eingeben.")
                .setView(form)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Server prüfen", (dialog, which) -> {
                    final String baseUrl;
                    try {
                        baseUrl = LocalModelDiscovery.validateBaseUrl(
                                urlInput.getText().toString());
                    } catch (IllegalArgumentException e) {
                        new AlertDialog.Builder(this).setTitle("Ungültige Serveradresse")
                                .setMessage(e.getMessage()).setPositiveButton("OK", null).show();
                        return;
                    }
                    boolean ollama = runtimeInput.getSelectedItemPosition() == 0;
                    String runtime = ollama ? "Ollama" : "LM Studio";
                    Toast.makeText(this, "Modellserver wird geprüft …", Toast.LENGTH_SHORT).show();
                    new Thread(() -> {
                        LocalModelDiscovery.Result result =
                                LocalModelDiscovery.discoverEndpoint(runtime, baseUrl);
                        runOnUiThread(() -> showDiscoveredEndpoint(result, ollama));
                    }, "remote-model-discovery").start();
                }).show();
    }

    private void showDiscoveredEndpoint(LocalModelDiscovery.Result result, boolean ollama) {
        if (!result.reachable) {
            new AlertDialog.Builder(this).setTitle("Modellserver nicht erreichbar")
                    .setMessage("Keine gültige Modellliste erhalten. Prüfe URL, HTTPS-Zertifikat und ob die API des Modellservers erreichbar ist.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        java.util.List<String> choices = new java.util.ArrayList<>();
        if (result.models.isEmpty()) {
            choices.add(result.runtime + " · erreichbar, keine Modelle erkannt");
        } else {
            for (String model : result.models) choices.add(result.runtime + " · " + model);
        }
        new AlertDialog.Builder(this).setTitle("PC-Modell auswählen")
                .setItems(choices.toArray(new String[0]), (dialog, which) -> {
                    String model = result.models.isEmpty() ? "" : result.models.get(which);
                    String provider = ollama ? "Ollama" : "LM Studio";
                    prefs.setProviderUrl(provider,
                            LocalModelDiscovery.openAiBase(provider, result.baseUrl));
                    if (!model.isEmpty()) prefs.setProviderModel(provider, model);
                    Toast.makeText(this, "Modellserver verbunden: "
                            + (model.isEmpty() ? provider : model), Toast.LENGTH_LONG).show();
                }).setNegativeButton("Abbrechen", null).show();
    }

    private TextView note(String text) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(12);
        t.setPadding(0, (int) (8 * getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    /** Sicherungsdatei sofort aktualisieren (falls eingerichtet). */
    private void autoSync() {
        String bUri = prefs.getBackupUri();
        if (bUri == null || bUri.isEmpty()) return;
        try (java.io.OutputStream os = getContentResolver().openOutputStream(android.net.Uri.parse(bUri))) {
            if (os == null) return;
            os.write(KeyBackup.buildJson(prefs.dumpProviderPrefs(), prefs.getRawPref("custom_providers"),
                    prefs.getRawPref("custom_personalities")).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            os.flush();
        } catch (Exception ignored) { }
    }

    @Override
    protected void onPause() {
        super.onPause();
        String bUri = prefs.getBackupUri();
        if (bUri != null && !bUri.isEmpty()) {
            try (java.io.OutputStream os = getContentResolver().openOutputStream(android.net.Uri.parse(bUri))) {
                if (os != null) {
                    os.write(KeyBackup.buildJson(prefs.dumpProviderPrefs(), prefs.getRawPref("custom_providers"),
                            prefs.getRawPref("custom_personalities")).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    os.flush();
                }
            } catch (Exception ignored) { }
        }
    }
}
