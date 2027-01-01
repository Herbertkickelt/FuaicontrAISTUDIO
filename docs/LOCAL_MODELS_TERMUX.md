# Lokale GGUF-Modelle mit FullAiContr (Termux)

## Voraussetzungen

- Termux installiert (Paketname `com.termux`, RUN_COMMAND-Unterstützung ab Termux 0.95).
- In Android-App-Info von FullAiContr die zusätzliche Berechtigung **Run commands in Termux environment** erteilen.
- In Termux `~/.termux/termux.properties` den Eintrag `allow-external-apps=true` setzen und Termux vollständig neu starten.
- Für Modelle im Android-Downloadordner in Termux einmal `termux-setup-storage` ausführen.

Diese Freigabe ist eine Sicherheitsentscheidung: Sie erlaubt FullAiContr, ausdrücklich angeforderte Befehle im Termux-Kontext auszuführen. FullAiContr setzt die Einstellung nicht selbst.

## Runtime bauen

In FullAiContr **Provider / API-Keys** öffnen und **llama.cpp Runtime in Termux einrichten** drücken. Termux installiert die Build-Werkzeuge, klont `ggml-org/llama.cpp` nach `~/llama.cpp` (nur wenn der Ordner noch nicht existiert) und baut `llama-server`.

- Binärdatei: `~/llama.cpp/build-fullaicontr/bin/llama-server`
- Build-Log: `~/.fullaicontr_llama_build.log`
- Build läuft im Hintergrund; je nach Gerät kann er einige Minuten dauern.
- Ein vorhandener Ordner `~/llama.cpp`, der kein llama.cpp-Checkout ist, wird nicht überschrieben.

## Modell starten

1. Eine GGUF-Datei auf das Gerät kopieren, z. B. nach `/storage/emulated/0/Download/`.
2. In FullAiContr **GGUF-Modell starten** öffnen.
3. Pfad zu `llama-server` und zur `.gguf`-Datei prüfen.
4. Mit Port `8080` und Kontext `2048` beginnen. Höhere Kontexte benötigen deutlich mehr RAM.
5. FullAiContr startet den Server über Termux und wartet bis zu drei Minuten auf `/v1/models`.
6. Im Modellmenü **GGUF lokal (llama.cpp via Termux)** auswählen.

Der Server bindet nur an `127.0.0.1`; Prompts und Modellinferenz bleiben lokal. Das Modell wird nicht automatisch heruntergeladen. Die App zeigt den aktuell verfügbaren RAM an, kann aber die tatsächliche Speicheranforderung des GGUF-Modells nicht zuverlässig vorhersagen.

## Agent-Tools

Der neue Provider `llama.cpp` nutzt den OpenAI-kompatiblen Chat-Completions-Endpunkt von `llama-server`. Agent-Tool-Calling funktioniert nur, wenn das gewählte GGUF-Modell und sein Chat-Template Tool-Aufrufe unterstützen. Die alte `LocalLLM`-Route `/completion` bleibt als Legacy-Textmodus erhalten und bietet kein Agent-Tool-Calling.

## Stoppen und Fehlerdiagnose

- In FullAiContr **Lokales llama.cpp-Modell stoppen** wählen.
- Termux-Log: `~/.fullaicontr_llama_8080.log`
- Prüfen, ob `llama-server` ausführbar ist und die GGUF-Datei für Termux lesbar ist.
- Bei Speicherproblemen Kontext auf 1024 oder 2048 reduzieren oder ein kleineres/quantisiertes GGUF-Modell verwenden.

## Technische Grundlage

Die offizielle llama.cpp-Dokumentation beschreibt sowohl den Android-Build als auch den CLI-Build in Termux. FullAiContr steuert in dieser Ausbaustufe den Termux-Prozess aus der App; die Runtime ist noch nicht als native JNI-Bibliothek in die APK eingebettet.
