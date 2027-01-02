# Hugging Face GGUF Model Center

## Implementierter Umfang

Der Screen `HuggingFaceModelCenterActivity` ist über **Provider & API-Keys → Hugging Face: GGUF-Modelle suchen & herunterladen** erreichbar.

- Repository-Suche über die öffentliche Hugging Face Hub API (`/api/models`) mit `filter=gguf`, Sortierung nach Downloads und maximal 30 Treffern.
- Auswahl eines Repositorys lädt dessen `main`-Dateibaum (`/api/models/{repo}/tree/main?recursive=true&expand=true`).
- Es werden Dateien mit der Endung `.gguf` angezeigt; Dateigrößen stammen aus dem Hub-Dateibaum.
- Nach Bestätigung wird die ausgewählte Datei über den Hugging-Face-Resolve-Endpunkt geladen und Android `DownloadManager` übernimmt den Transfer.
- Zielordner: `Download/FuaicontrModels/` im öffentlichen Android-Download-Verzeichnis.
- Download-Benachrichtigung und Status-/Fortschrittsanzeige innerhalb des Screens.

## Bedienung

1. In FullAiContr **Provider & API-Keys** öffnen.
2. **Hugging Face: GGUF-Modelle suchen & herunterladen** antippen.
3. Suchbegriff eingeben, z. B. `Qwen GGUF`.
4. Ein Repository auswählen und eine konkrete `.gguf`-Datei antippen.
5. Größe und Ziel kontrollieren und den Download bestätigen.
6. Nach erfolgreichem Download den bestehenden Dialog **GGUF-Modell starten (llama.cpp / Termux)** verwenden und den Pfad `/storage/emulated/0/Download/FuaicontrModels/<datei>.gguf` eintragen.

## Grenzen / Sicherheit

- Öffentliche Repositories werden ohne Token durchsucht. Private/gated Repositories und Downloads, die eine Anmeldung oder Zustimmung erfordern, werden in dieser Version nicht unterstützt.
- Die Suche liefert Repository-Metadaten und Dateien, aber keine verlässliche automatische RAM-/Kompatibilitätsbewertung. Vor dem Download Modellkarte, Lizenz, Quantisierung und Dateigröße prüfen.
- Der Download-Manager verwaltet den Transfer; die App speichert keine HF-Zugangsdaten.
- Der Code lädt keine Modellgewichte automatisch nach dem Repository-Klick. Der Nutzer wählt eine einzelne GGUF-Datei explizit aus.
- Nach dem Download muss Termux Zugriff auf den Android-Download-Ordner haben (`termux-setup-storage`).
- Die Hub-API kann Rate-Limits, HTTP-Fehler oder Änderungen an der Antwortstruktur liefern. Diese werden im Screen als Fehler angezeigt.
- Download-Resume wird dem Android DownloadManager überlassen; das Verhalten hängt von Server/Netzwerk ab.

## Technische Komponenten

- `HuggingFaceModelCenterActivity.java`: Suche, Repository-Dateiliste, Datei-Auswahl, DownloadManager.
- `ProviderKeysActivity.java`: Einstiegsschaltfläche.
- `AndroidManifest.xml`: nicht exportierte Activity.

## Noch nicht implementiert

- HF-Token für private/gated Repositories.
- Erweiterte Filter für Quantisierung, Parametergröße, Kontextfenster, Lizenz und Hardware-RAM.
- Automatische Modellvalidierung / `llama-server`-Smoke-Test nach Download.
- Automatisches Starten und Auswählen des gerade heruntergeladenen Modells.
