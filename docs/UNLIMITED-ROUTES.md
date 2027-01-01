# Mehrfach-Routing mit begrenzten Durchläufen

Der große Modellpool (Einstellungen → Agent-Routing) erweitert die Kandidaten auf alle
kostenlosen Modelle und Key-Provider. **Er führt niemals zu einer Endlosschleife:**
`AgentRoutes.MAX_AGENT_ROUTE_ROUNDS` begrenzt den Agenten auf drei vollständige Durchläufe.
Zwischen Durchläufen kann eine 15-Sekunden-Pause liegen. Stop bricht den Lauf ab.

## Provider und Limits

- **Hugging Face ZeroGPU Space:** 2 Minuten GPU-Zeit pro Tag unangemeldet bzw. 5 Minuten
  für Free-Accounts. Das Kontingent ist konto-/zeitbezogen; ein IP-Wechsel erneuert es nicht.
- **Pollinations:** aktueller OpenAI-kompatibler Endpoint `https://gen.pollinations.ai/v1`;
  API-Key und berechtigter Saldo erforderlich. Free-Modelle: 20 RPM und 2.000 Anfragen
  pro rollierende 24 Stunden; niedrigere Modellgrenzen und Retry-After können gelten.
- **OpenRouter `:free`:** 20 RPM und 50 RPD; nach mindestens 10 USD gekauften Credits
  kann das Tageslimit auf 1.000 steigen. Die App zeigt die konservative Free-Quote.
- **Groq GPT-OSS 120B:** Free-Plan 10 RPM / 100 RPD für dieses Modell; andere Modelle
  und Organisationskonten können andere Limits haben.
- **Cohere Trial:** Chat 20 RPM und 1.000 API-Aufrufe pro Monat.
- **Z.ai GLM-4.7-Flash:** kostenloser Tokenpreis; eine universelle RPM-/Tagesquote ist
  nicht veröffentlicht und muss im Konto geprüft werden.
- **NagaAI / ElectronHub:** bedingte Free-Tiers; die angezeigten Limits können von Konto,
  Modell und Ad-Rewards abhängen.
- **NVIDIA NIM, ModelScope, SiliconFlow und weitere:** Modell-/kontoabhängige Limits;
  keine pauschalen RPM-/RPD-Versprechen.

Provider-Limits werden im Provider-/API-Key-Bereich mit Standdatum und Link zur Dokumentation
angezeigt. Unbekannte oder kontoabhängige Zahlen werden nicht erfunden. HTTP 429 und
`Retry-After` werden ausgewertet; nach einem erschöpften Provider-Kontingent wird derselbe
Provider im aktuellen Agent-Lauf nicht in jeder Runde erneut aufgerufen.

## IP-Wechsel

Bekannte Provider verwenden überwiegend Modell-, Account- oder Organisationskontingente.
Deshalb versucht die App bei diesen Anbietern keinen IP-Wechsel. IP-Rotation bleibt nur für
benutzerdefinierte Endpunkte verfügbar, wenn deren Limits tatsächlich IP-basiert sind.

## Lokale Modelle

`llama.cpp` ist als lokaler OpenAI-kompatibler Provider eingebunden. FullAiContr kann über
Termux `llama-server` bauen, GGUF-Modelle starten und stoppen sowie `/v1/models` erkennen.
Agent-Tool-Calling hängt davon ab, ob das Modell und sein Chat-Template Tools unterstützen.
Die Legacy-Route `LocalLLM` über `/completion` bleibt textbasiert.

Siehe [LOCAL_MODELS_TERMUX.md](LOCAL_MODELS_TERMUX.md) für Einrichtung und Bedienung.
