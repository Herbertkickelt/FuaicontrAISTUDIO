package com.fullaicontr;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.method.ScrollingMovementMethod;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.fullaicontr.tools.RunTools;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Live streaming shell execution with process cancellation, stdout/stderr streaming, and command history (g11). */
public class TerminalActivity extends AppCompatActivity {
    private Prefs prefs;
    private Workspace workspace;
    private TextView output;
    private EditText command;
    private ScrollView scroll;
    private final StringBuilder buffer = new StringBuilder();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Process activeProcess;
    private final List<String> history = new ArrayList<>();
    private int historyIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        workspace = Workspace.forContext(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        Toolbar toolbar = new Toolbar(this);
        toolbar.setTitle("Streaming Terminal & Shell");
        toolbar.setNavigationIcon(android.R.drawable.ic_media_previous);
        toolbar.setNavigationOnClickListener(v -> finish());
        AccessibilityHelper.configureInteractive(toolbar, "Terminal Symbolleiste", true);
        root.addView(toolbar);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        Button clearBtn = new Button(this);
        clearBtn.setText("Leeren");
        clearBtn.setOnClickListener(v -> {
            buffer.setLength(0);
            output.setText("");
        });
        AccessibilityHelper.configureInteractive(clearBtn, "Terminal-Ausgabe leeren", false);
        controls.addView(clearBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button stopBtn = new Button(this);
        stopBtn.setText("Stop (SIGINT)");
        stopBtn.setOnClickListener(v -> stopActiveProcess());
        AccessibilityHelper.configureInteractive(stopBtn, "Laufenden Befehl abbrechen", false);
        controls.addView(stopBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button copyBtn = new Button(this);
        copyBtn.setText("Kopieren");
        copyBtn.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Terminal-Log", buffer.toString()));
                Toast.makeText(this, "Terminal-Log kopiert", Toast.LENGTH_SHORT).show();
            }
        });
        AccessibilityHelper.configureInteractive(copyBtn, "Terminal-Log in Zwischenablage kopieren", false);
        controls.addView(copyBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(controls);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        output = new TextView(this);
        output.setTextSize(13);
        output.setPadding(16, 16, 16, 16);
        output.setTypeface(android.graphics.Typeface.MONOSPACE);
        output.setMovementMethod(new ScrollingMovementMethod());
        scroll.addView(output);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        command = new EditText(this);
        command.setSingleLine(true);
        command.setHint("Befehl eingeben (z. B. ./gradlew testDebugUnitTest)");
        AccessibilityHelper.configureInteractive(command, "Shell-Befehl Eingabefeld", false);
        inputRow.addView(command, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button runBtn = new Button(this);
        runBtn.setText("Ausführen");
        AccessibilityHelper.configureInteractive(runBtn, "Shell-Befehl ausführen", false);
        runBtn.setOnClickListener(v -> execute());
        inputRow.addView(runBtn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(inputRow);

        setContentView(root);
        appendLine("Workspace: " + workspace.getRoot().getAbsolutePath());
        appendLine("Bereit für interaktive Befehle.\n");
    }

    private void appendLine(String line) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            buffer.append(line).append('\n');
            if (buffer.length() > 200_000) {
                buffer.delete(0, buffer.length() - 150_000);
            }
            output.setText(buffer.toString());
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void execute() {
        String cmd = command.getText().toString().trim();
        if (cmd.isEmpty()) return;
        if (running.get()) {
            Toast.makeText(this, "Es läuft bereits ein Befehl. Bitte stoppen oder warten.", Toast.LENGTH_SHORT).show();
            return;
        }
        command.setText("");
        history.add(cmd);
        historyIndex = history.size();

        File dir = workspace.getRoot();
        String activeProj = workspace.getActiveProject();
        if (activeProj != null && !activeProj.isEmpty()) {
            File projDir = new File(workspace.getRoot(), activeProj);
            if (projDir.isDirectory()) dir = projDir;
        }
        final File workDir = dir;

        appendLine("$ " + cmd + " (in " + workDir.getName() + ")");
        running.set(true);

        executor.execute(() -> {
            try {
                List<String> fullCmd = new ArrayList<>();
                fullCmd.add("/bin/sh");
                fullCmd.add("-c");
                fullCmd.add(cmd);

                ProcessBuilder pb = new ProcessBuilder(fullCmd);
                pb.directory(workDir);
                pb.redirectErrorStream(true);
                MapEnv(pb);

                Process p = pb.start();
                activeProcess = p;

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        appendLine(line);
                    }
                }

                int exitCode = p.waitFor();
                appendLine("\n[Prozess beendet mit Exit-Code " + exitCode + "]");
            } catch (Exception e) {
                appendLine("\n[Ausführungsfehler: " + e.getMessage() + "]");
            } finally {
                activeProcess = null;
                running.set(false);
            }
        });
    }

    private void stopActiveProcess() {
        Process p = activeProcess;
        if (p != null) {
            try {
                p.destroy();
                appendLine("\n[Prozess abgebrochen]");
            } catch (Exception ignored) { }
        } else {
            Toast.InputStreamToastIfNoProcess = null;
            Toast.makeText(this, "Kein aktiver Prozess", Toast.LENGTH_SHORT).show();
        }
    }

    private static void MapEnv(ProcessBuilder pb) {
        try {
            java.util.Map<String, String> env = pb.environment();
            String path = env.get("PATH");
            if (path == null) path = "";
            env.put("PATH", path + ":/usr/local/bin:/usr/bin:/bin");
        } catch (Exception ignored) { }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopActiveProcess();
        try { executor.shutdownNow(); } catch (Exception ignored) { }
    }
}
