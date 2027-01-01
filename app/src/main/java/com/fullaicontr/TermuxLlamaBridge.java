package com.fullaicontr;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * Starts/stops llama.cpp in Termux from the FullAiContr UI.
 *
 * The model process runs in Termux's app sandbox (not inside FullAiContr's sandbox);
 * this is intentional because Android apps cannot execute arbitrary downloaded binaries
 * from shared storage. Termux must have allow-external-apps=true enabled.
 */
public final class TermuxLlamaBridge {
    private static final String TERMUX_PACKAGE = "com.termux";
    private static final String RUN_COMMAND_ACTION = "com.termux.RUN_COMMAND";
    private static final String RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService";
    private static final String EXTRA_PATH = "com.termux.RUN_COMMAND_PATH";
    private static final String EXTRA_ARGS = "com.termux.RUN_COMMAND_ARGUMENTS";
    private static final String EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR";
    private static final String EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND";
    private static final String BASH = "/data/data/com.termux/files/usr/bin/bash";
    private static final String HOME = "/data/data/com.termux/files/home";

    private TermuxLlamaBridge() { }

    public static void start(Context context, String serverPath, String modelPath,
                              int port, int contextTokens) {
        validate(serverPath, modelPath, port, contextTokens);
        String pidName = ".fullaicontr_llama_" + port + ".pid";
        String logName = ".fullaicontr_llama_" + port + ".log";
        String script =
                "set -eu\n"
                + "SERVER=" + quote(serverPath) + "\n"
                + "MODEL=" + quote(modelPath) + "\n"
                + "PIDFILE=\"$HOME/" + pidName + "\"\n"
                + "LOGFILE=\"$HOME/" + logName + "\"\n"
                + "[ -x \"$SERVER\" ] || { echo \"llama-server nicht ausführbar: $SERVER\"; exit 21; }\n"
                + "[ -r \"$MODEL\" ] || { echo \"GGUF nicht lesbar: $MODEL (Termux: termux-setup-storage ausführen)\"; exit 22; }\n"
                + "if [ -f \"$PIDFILE\" ] && kill -0 \"$(cat \"$PIDFILE\")\" 2>/dev/null; then echo \"llama-server läuft bereits (PID $(cat \"$PIDFILE\"))\"; exit 0; fi\n"
                + "nohup \"$SERVER\" -m \"$MODEL\" --host 127.0.0.1 --port " + port
                + " -c " + contextTokens + " --alias " + quote(aliasFromPath(modelPath))
                + " > \"$LOGFILE\" 2>&1 < /dev/null &\n"
                + "echo $! > \"$PIDFILE\"\n"
                + "echo \"llama-server gestartet; Log: $LOGFILE\"\n";
        send(context, script, "FullAiContr: llama.cpp starten");
    }

    /** Builds llama-server inside Termux if it is not already available. */
    public static void installRuntime(Context context) {
        String build = "set -eu\n"
                + "pkg update -y\n"
                + "pkg install -y git cmake ninja clang pkg-config libandroid-spawn\n"
                + "SRC=\"$HOME/llama.cpp\"\n"
                + "if [ -d \"$SRC\" ] && [ ! -f \"$SRC/CMakeLists.txt\" ]; then echo \"$SRC existiert bereits und ist kein llama.cpp-Quellordner; bitte Pfad prüfen\"; exit 23; fi\n"
                + "if [ ! -d \"$SRC\" ]; then git clone --depth 1 https://github.com/ggml-org/llama.cpp \"$SRC\"; fi\n"
                + "cmake -S \"$SRC\" -B \"$SRC/build-fullaicontr\" -G Ninja -DCMAKE_BUILD_TYPE=Release -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF -DLLAMA_OPENSSL=OFF -DLLAMA_BUILD_COMMON=ON -DLLAMA_BUILD_TOOLS=ON -DLLAMA_BUILD_EXAMPLES=ON -DLLAMA_BUILD_SERVER=ON -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_APP=OFF -DLLAMA_BUILD_UI=OFF -DLLAMA_USE_PREBUILT_UI=OFF\n"
                + "cmake --build \"$SRC/build-fullaicontr\" --target llama-server -j 2\n"
                + "echo BUILD_OK\n";
        String script = "nohup " + quote(BASH) + " -lc " + quote(build)
                + " > \"$HOME/.fullaicontr_llama_build.log\" 2>&1 < /dev/null &\n"
                + "echo $! > \"$HOME/.fullaicontr_llama_build.pid\"\n"
                + "echo \"llama.cpp-Build gestartet; Log: ~/.fullaicontr_llama_build.log\"\n";
        send(context, script, "FullAiContr: llama.cpp Runtime bauen");
    }

    public static void stop(Context context, int port) {
        if (port < 1024 || port > 65535) throw new IllegalArgumentException("Ungültiger Port");
        String pidName = ".fullaicontr_llama_" + port + ".pid";
        String script =
                "PIDFILE=\"$HOME/" + pidName + "\"\n"
                + "if [ -f \"$PIDFILE\" ]; then\n"
                + "  PID=\"$(cat \"$PIDFILE\")\"\n"
                + "  kill \"$PID\" 2>/dev/null || true\n"
                + "  rm -f \"$PIDFILE\"\n"
                + "  echo \"Stop-Signal an llama-server (PID $PID) gesendet\"\n"
                + "else echo \"Keine gespeicherte llama-server-PID für Port " + port + "\"; fi\n";
        send(context, script, "FullAiContr: llama.cpp stoppen");
    }

    private static void send(Context context, String script, String label) {
        Intent intent = new Intent(RUN_COMMAND_ACTION);
        intent.setComponent(new ComponentName(TERMUX_PACKAGE, RUN_COMMAND_SERVICE));
        intent.putExtra(EXTRA_PATH, BASH);
        intent.putExtra(EXTRA_ARGS, new String[]{"-lc", script});
        intent.putExtra(EXTRA_WORKDIR, HOME);
        intent.putExtra(EXTRA_BACKGROUND, true);
        intent.putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL", label);
        try {
            context.startService(intent);
        } catch (SecurityException e) {
            throw new IllegalStateException("Termux-Berechtigung fehlt: Android-App-Info → FullAiContr → "
                    + "Berechtigungen → Zusätzliche Berechtigungen → Run commands in Termux environment erlauben.", e);
        } catch (android.content.ActivityNotFoundException e) {
            throw new IllegalStateException("Termux ist nicht installiert oder RUN_COMMAND wird nicht unterstützt.", e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Termux RUN_COMMAND konnte nicht gestartet werden. "
                    + "Termux-Version, allow-external-apps=true und App-Berechtigung prüfen.", e);
        }
    }

    private static void validate(String serverPath, String modelPath, int port, int contextTokens) {
        if (serverPath == null || !serverPath.startsWith("/") || !serverPath.endsWith("/llama-server"))
            throw new IllegalArgumentException("llama-server-Pfad muss absolut sein und auf /llama-server enden.");
        if (modelPath == null || !modelPath.startsWith("/") || !modelPath.toLowerCase(java.util.Locale.ROOT).endsWith(".gguf"))
            throw new IllegalArgumentException("Bitte einen absoluten Pfad zu einer .gguf-Datei angeben.");
        if (port < 1024 || port > 65535) throw new IllegalArgumentException("Port muss zwischen 1024 und 65535 liegen.");
        if (contextTokens < 512 || contextTokens > 16384)
            throw new IllegalArgumentException("Kontextgröße muss zwischen 512 und 16384 liegen.");
    }

    private static String aliasFromPath(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".gguf"))
            name = name.substring(0, name.length() - 5);
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return name.isEmpty() ? "local-model" : name;
    }

    static String quote(String value) {
        if (value == null) value = "";
        return "'" + value.replace("'", "'\\''") + "'";
    }
}
