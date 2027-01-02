# FullAiContr – technischer Status (02.01.2027)

## App und Repository

- Android applicationId: `com.fullaicontr`.
- Manifest/Gradle: compileSdk 34, minSdk 26, targetSdk 34.
- Git remote `origin`: `https://github.com/Herbertkickelt/FuaicontrAISTUDIO.git`.
- Arbeitsbranch: `main`.
- Vor diesem Patch dokumentierter Quellstand: Commit `142cdc0dca335b388205ff7ff249c874bed16d80` (siehe Export-Metadaten; der lokal vorhandene Commit ist maßgeblich).
- Der lokale Modellsuche-Patch ergänzt ein Textfeld und filtert den vorhandenen Katalog. Er ist keine Hugging-Face-Online-Suche.

## Lokale llama.cpp-Integration

- Termux Runtime-Binary: `~/llama.cpp/build-fullaicontr/bin/llama-server`.
- Build-Info aus der Termux-Diagnose: `1.3.0-dev (build 1, commit 1642219)`, Android aarch64.
- App-Bridge: `TermuxLlamaBridge`, startet und stoppt `llama-server` über Termux `RUN_COMMAND`.
- Standard-Endpunkt: `http://127.0.0.1:8080/v1`.
- Termux-Konfiguration erfordert `allow-external-apps=true` und die Android-Berechtigung zum Ausführen von Termux-Kommandos.

## Diagnose vom 02.01.2027

- `com.fullaicontr` war installiert; Paketmanager lieferte `package:/data/app/.../base.apk`.
- Shizuku-Installation war erfolgreich, nachdem die APK von `/sdcard/Download` nach `/data/local/tmp` kopiert wurde. Ursache der vorherigen Ablehnung war SELinux-Zugriff des Package Managers auf den FUSE-Download-Pfad.
- Der llama.cpp-Prozess startete nicht dauerhaft, da versehentlich eine `ggml-vocab-qwen35.gguf`-Vokabular-Datei als Modell gewählt wurde. Log: `tensor 'token_embd.weight' not found`. Die anderen `ggml-vocab-*.gguf`-Dateien sind ebenfalls keine vollständigen Chat-Modellgewichte.
- Zu diesem Diagnosezeitpunkt antwortete kein Dienst auf localhost Ports 11434, 1234 oder 8080.
- Es ist eine vollständige GGUF-Modellgewichtsdatei erforderlich, bevor ein lokaler Inferenzserver erfolgreich starten kann.

## Hugging Face GGUF Model Center – dieser Patch

- Neue Activity `HuggingFaceModelCenterActivity`.
- Einstieg über `ProviderKeysActivity`.
- Öffentliche Hub-Suche nach GGUF-Repositories, Anzeige von Repository-ID, Downloads und Likes.
- Anzeige der `.gguf`-Dateien des `main`-Branches mit Dateigröße.
- Nutzer wählt eine einzelne Datei; Android DownloadManager lädt sie nach `Download/FuaicontrModels/`.
- Kein HF-Token wird gespeichert oder angefordert. Private/gated Repositories sind nicht abgedeckt.
- Nach dem Download muss Termux-Speicherzugriff eingerichtet sein. Der Nutzer trägt den konkreten Dateipfad im vorhandenen Dialog „GGUF-Modell starten“ ein.

## Verifikation und bekannte Grenzen

- Der Patch führt `testDebugUnitTest` und `assembleDebug` aus, bevor ein Commit/Push versucht wird.
- Der Build und Push sind erst als erfolgreich anzusehen, wenn das Termux-Skript die entsprechenden erfolgreichen Ausgaben meldet.
- Die HF-Suche/Dateiliste setzt Internetzugriff voraus und ist abhängig von der öffentlichen Hugging-Face-API.
- DownloadManager übernimmt Transfer und Systembenachrichtigung; App-intern wird der Downloadstatus abgefragt.
- Noch keine automatische Modellarchitektur-Erkennung, RAM-Eignungsprüfung oder automatische Serverstart-Integration nach Download.
- Vor einem großen Download sind Lizenz, Modellkarte, Quantisierung, Dateigröße und Gerätespeicher zu prüfen.
