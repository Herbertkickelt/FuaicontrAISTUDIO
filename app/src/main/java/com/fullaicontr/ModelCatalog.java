package com.fullaicontr;
import java.util.*;

/**
 * Modell-Katalog.
 *
 * Modell-IDs und Tarifhinweise sind zeitabhängig. Nur explizit dokumentierte Kontingente
 * werden als Zahlen angezeigt; übrige Limits sind konto-/modellabhängig und keine Garantie.
 * Automatisierter Struktur-/OpenRouter-Check: scripts/verify_catalog.py.
 *
 * Filter-Kategorien (filterType):
 *   "No Filter"  = Modelle ohne / mit schwacher Zensur (Open-Weight, Spezial-Finetunes)
 *   "Filtered"   = Modelle mit Hersteller-Safety-Filter (OpenAI, Anthropic, Google)
 *
 * Funktions-Kategorien (category):
 *   "Chat", "Coding", "Reasoning", "Image", "Uncensored"
 *
 * free      = API-Modell mit kostenlosem Tarif/Kontingent (kein Startguthaben)
 * needsKey  = false -> kein API-Key nötig (lokal oder anonymer öffentlicher Space)
 */
public class ModelCatalog {
    public static class ModelEntry {
        public final String name, provider, modelId, category, filterType, description, apiBase;
        public final boolean needsKey, free;
        public ModelEntry(String name, String provider, String modelId, String category,
                          String filterType, String description, boolean needsKey, boolean free, String apiBase) {
            this.name = name; this.provider = provider; this.modelId = modelId; this.category = category;
            this.filterType = filterType; this.description = description; this.needsKey = needsKey; this.free = free; this.apiBase = apiBase;
        }
    }

    // ---- Basis-URLs (ohne Endpoint; ApiClient.normalizeUrl haengt /chat/completions an) ----
    private static final String OR      = "https://openrouter.ai/api/v1";
    private static final String GROQ    = "https://api.groq.com/openai/v1";
    private static final String CEREBRAS= "https://api.cerebras.ai/v1";
    private static final String DEEPSEEK= "https://api.deepseek.com/v1";
    private static final String MISTRAL = "https://api.mistral.ai/v1";
    private static final String COHERE  = "https://api.cohere.ai/compatibility/v1";
    private static final String PERPLEXITY = "https://api.perplexity.ai";
    private static final String OPENAI  = "https://api.openai.com/v1";
    private static final String ANTHROPIC = "https://api.anthropic.com/v1";
    private static final String GOOGLE  = "https://generativelanguage.googleapis.com/v1beta";
    private static final String GOOGLE_NATIVE = "https://generativelanguage.googleapis.com/v1beta";
    // --- neu: kostenlos bzw. unzensiert ---
    private static final String POLL    = "https://gen.pollinations.ai/v1";
    private static final String NV      = "https://integrate.api.nvidia.com/v1";
    private static final String HF      = "https://router.huggingface.co/v1";
    private static final String SMB     = "https://api.sambanova.ai/v1";
    private static final String ZAI     = "https://api.z.ai/api/paas/v4";
    private static final String ZAI_CODING = "https://api.z.ai/api/coding/paas/v4";
    private static final String DASH    = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1";
    private static final String MS      = "https://api-inference.modelscope.cn/v1";
    private static final String SF      = "https://api.siliconflow.cn/v1";
    private static final String CHUTES  = "https://llm.chutes.ai/v1";
    private static final String GLAMA   = "https://glama.ai/api/gateway/openai/v1";
    private static final String SYN     = "https://api.synthetic.new/v1";
    private static final String INFNET  = "https://api.inference.net/v1";
    private static final String VENICE  = "https://api.venice.ai/api/v1";
    private static final String FEATHER = "https://api.featherless.ai/v1";
    private static final String EHUB    = "https://api.electronhub.ai/v1";
    private static final String NAGA    = "https://api.naga.ac/v1";
    private static final String TOG     = "https://api.together.xyz/v1";
    private static final String FW      = "https://api.fireworks.ai/inference/v1";
    private static final String DI      = "https://api.deepinfra.com/v1/openai";
    private static final String NEB     = "https://api.studio.nebius.com/v1";
    private static final String MOON    = "https://api.moonshot.ai/v1";
    private static final String INFM    = "https://api.infermatic.ai/v1";
    private static final String NANO    = "https://nano-gpt.com/api/v1";
    private static final String SCW     = "https://api.scaleway.ai/v1";
    private static final String NF      = "https://chat.nofilter.ai/api/v1";
    private static final String UAI     = "https://xpasfhcxsldtjymqemey.supabase.co";
    private static final String HFG     = "https://mxderncultxre-gemma4-31b-uncensored-assistant.hf.space";   // Gradio-Space (Protokoll 'gradio'), anonym

    // ---- Remote-Overrides (CatalogRemote): Ersatz/Aufnahme ohne App-Update ----
    // Jeder Override ersetzt Basis-Eintraege mit gleichem provider+modelId (Merge in
    // applyOverrides, angewandt in getAll()); applyRemote wird von CatalogRemote.applyFromUrl
    // nach erfolgreichem Fetch aufgerufen. Volatile, weil applyFromUrl im Hintergrund-Thread laeuft.
    private static volatile List<ModelEntry> REMOTE_OVERRIDES = Collections.emptyList();

    /** Ersetzt die komplette Remote-Override-Liste (immutable Kopie; null leert sie). */
    public static void applyRemote(List<ModelEntry> overrides) {
        List<ModelEntry> copy = (overrides == null)
                ? new ArrayList<ModelEntry>() : new ArrayList<>(overrides);
        REMOTE_OVERRIDES = Collections.unmodifiableList(copy);
    }

    /** Entfernt alle Remote-Overrides (Basis-Katalog ohne Merge; fuer Tests/Reset). */
    public static void clearRemote() {
        REMOTE_OVERRIDES = Collections.emptyList();
    }

    /** Aktuelle Remote-Overrides (fuer Anzeige/Tests, unveränderlich). */
    public static List<ModelEntry> getRemoteOverrides() {
        return REMOTE_OVERRIDES;
    }

    /**
     * Merged Basis-Liste mit REMOTE_OVERRIDES: pro provider+modelId gewinnt der Override
     * (Basis-Eintrag entfällt), Overrides ohne Basis-Match werden zusätzlich aufgenommen.
     * Doppelte Overrides untereinander werden dedupliziert (letzter gewinnt).
     * Ohne Overrides wird die Basis-Liste unverändert zurückgegeben.
     */
    static List<ModelEntry> applyOverrides(List<ModelEntry> basis) {
        List<ModelEntry> overrides = REMOTE_OVERRIDES;
        if (overrides.isEmpty()) return basis;
        Map<String, ModelEntry> byKey = new LinkedHashMap<>();
        for (ModelEntry o : overrides) byKey.put(o.provider + "\n" + o.modelId, o);
        List<ModelEntry> result = new ArrayList<>(basis.size() + byKey.size());
        for (ModelEntry b : basis) if (!byKey.containsKey(b.provider + "\n" + b.modelId)) result.add(b);
        result.addAll(byKey.values());
        return result;
    }

    public static List<ModelEntry> getAll() {
        List<ModelEntry> list = new ArrayList<>();
        String U = "Uncensored", NF_ = "No Filter", F = "Filtered", C = "Chat", R = "Reasoning", CODE = "Coding";

        // ===================== ANONYME / LOKALE MODELLE =====================
        // ANONYM + UNZENSIERT: HF-Space auf ZeroGPU. Laut HF-Doku: 2 min/Tag unangemeldet,
        // 5 min/Tag mit Free-Account; Kontingent pro Account, Reset 24 h nach erster Nutzung.
        // Erster Eintrag bleibt Standard-Auswahl im Dropdown.
        list.add(new ModelEntry("Gemma 4 31B Unzensiert (HF Space, ANONYM)", "Gemma 4 Unzensiert (HF Space)",
                "gemma-4-31b-uncensored", U, NF_,
                "Ohne Key: ZeroGPU 2 min/Tag unangemeldet oder 5 min/Tag Free-Account; kontoabhängig", false, true, HFG));
        list.add(new ModelEntry("GPT-OSS 20B (Pollinations, API-Key)", "Pollinations",
                "openai/gpt-oss-20b", C, NF_, "Free-Modell: 20 RPM / 2.000 Anfragen pro rollierende 24 h; API-Key und positiver berechtigter Saldo erforderlich", true, true, POLL));

        // ===================== UNZENSIERT / FILTERLOS =====================
        // Explicit als unzensiert bezeichnete bzw. fuer Rollenspiel/Story ohne Safety-Finetune bekannte Modelle.
        // --- NagaAI (Gratis-Tier, Discord-Login) - die Uncensored-Zentrale ---
        list.add(new ModelEntry("Cydonia 24B v4.1 (NagaAI)", "NagaAI", "thedrummer/cydonia-24b-v4.1", U, NF_,
                "Mistral-Small-Finetune, unzensiert, 128k Kontext, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("Dolphin Mistral 24B Venice (NagaAI)", "NagaAI", "cognitivecomputations/dolphin-mistral-24b-venice-edition", U, NF_,
                "Dolphin-Finetune ohne Zensur, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("Skyfall 36B v2 (NagaAI)", "NagaAI", "thedrummer/skyfall-36b-v2", U, NF_,
                "RP/Story-Finetune ohne Zensur, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("UnslopNemo 12B (NagaAI)", "NagaAI", "thedrummer/unslopnemo-12b", U, NF_,
                "Sehr filterarm, 1M Kontext, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("Lunaris 8B RP (NagaAI)", "NagaAI", "sao10k/l3-lunaris-8b", U, NF_,
                "Llama-3-RP-Finetune, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("MythoMax L2 13B (NagaAI)", "NagaAI", "gryphe/mythomax-l2-13b", U, NF_,
                "Klassiker fuer Story/RP, Gratis-Tier", true, true, NAGA));
        list.add(new ModelEntry("Aion RP Llama 3.1 8B (NagaAI)", "NagaAI", "aion-labs/aion-rp-llama-3.1-8b", U, NF_,
                "RP-Finetune, Gratis-Tier", true, true, NAGA));
        // --- Chutes (kein garantiertes Gratis-Tagesbudget) ---
        list.add(new ModelEntry("DeepSeek V4.1 Flash UNCENSORED (Chutes)", "Chutes",
                "dealignai/DeepSeek-V4.1-Flash-1214-UNCENSORED-TEE", U, NF_,
                "De-alignte Version, TEE; kein garantiertes Gratis-Tagesbudget", true, false, CHUTES));
        list.add(new ModelEntry("GLM 5.3 Flash UNCENSORED (Chutes)", "Chutes",
                "dealignai/GLM-5.3-Flash-UNCENSORED-TEE", U, NF_, "De-alignt; kein garantiertes Gratis-Tagesbudget", true, false, CHUTES));
        list.add(new ModelEntry("Qwen3.8 27B Uncensored (Chutes)", "Chutes",
                "orcarouter/Qwen3.8-27B-Uncensored-TEE", U, NF_, "De-alignt; kein garantiertes Gratis-Tagesbudget", true, false, CHUTES));
        list.add(new ModelEntry("Gemma 4 31B Heretic (Chutes)", "Chutes",
                "coder3101/gemma-4-31B-it-heretic-TEE", U, NF_, "Heretic-Finetune; kein garantiertes Gratis-Tagesbudget", true, false, CHUTES));
        // --- ElectronHub (Gratis-Tier, Discord-Login) ---
        list.add(new ModelEntry("Llama 3.1 8B Lexi Uncensored v2 (ElectronHub)", "ElectronHub",
                "llama-3.1-8b-lexi-uncensored-v2", U, NF_, "Lexi v2 (weniger Refusals), 32k, $0.80/$1.20 pro M", true, true, EHUB));
        list.add(new ModelEntry("Gemma 4 31B Gembrain Uncensored Heretic (ElectronHub)", "ElectronHub",
                "gemma-4-31b-gembrain-uncensored-heretic", U, NF_, "Gemma-4-Heretic-Finetune", true, true, EHUB));
        list.add(new ModelEntry("Aion RP Llama 3.1 8B (ElectronHub)", "ElectronHub",
                "aion-rp-llama-3.1-8b", U, NF_, "RP-Finetune", true, true, EHUB));
        // --- Featherless (Testfenster nicht bestätigt) ---
        list.add(new ModelEntry("Muse-Glimmer 1.5 30B Uncensored (Featherless)", "Featherless",
                "OpenUncensored/Muse-Glimmer-1.5-30B-Uncensored", U, NF_, "Meta Muse-Glimmer, unzensiert; allgemeines 7-Tage-API-Fenster nicht bestätigt", true, false, FEATHER));
        list.add(new ModelEntry("Muse-Glimmer 1.5 30B OBLITERATED (Featherless)", "Featherless",
                "OBLITERATUS/Muse-Glimmer-1.5-30B-OBLITERATED", U, NF_, "Abliteriert; allgemeines 7-Tage-API-Fenster nicht bestätigt", true, false, FEATHER));
        list.add(new ModelEntry("Qwen3.8 27B Abliterated (Featherless)", "Featherless",
                "huihui-ai/Huihui-Qwen3.8-27B-abliterated", U, NF_, "Huihui-Abliteration; allgemeines 7-Tage-API-Fenster nicht bestätigt", true, false, FEATHER));
        list.add(new ModelEntry("Amuse-Glummer 30B (Featherless)", "Featherless",
                "TheDrummer/Amuse-Glummer-30B-v1", U, NF_, "TheDrummer-Finetune; allgemeines 7-Tage-API-Fenster nicht bestätigt", true, false, FEATHER));
        list.add(new ModelEntry("Repressed Mouse (Featherless)", "Featherless",
                "Eas00000n/RepressedMouse", U, NF_, "Unzensiert; allgemeines 7-Tage-API-Fenster nicht bestätigt", true, false, FEATHER));
        // --- Venice AI (Web-Free-Tier nicht mit API-Quote verwechseln) ---
        list.add(new ModelEntry("Venice Uncensored 1.2", "Venice AI", "venice-uncensored-1-2", U, NF_,
                "Venice-eigenes unzensiertes Modell, 128k; kostenlose Webprompts sind keine API-Quote", true, false, VENICE));
        list.add(new ModelEntry("Venice Uncensored Role Play", "Venice AI", "venice-uncensored-role-play", U, NF_,
                "RP-Variante, 128k, $0.50/$2 pro M", true, false, VENICE));
        list.add(new ModelEntry("DeepSeek V4.1 Flash Uncensored (Venice)", "Venice AI", "deepseek-v4-1-flash-uncensored", U, NF_,
                "De-alignt, 128k", true, false, VENICE));
        list.add(new ModelEntry("GLM 5.3 Flash Uncensored (Venice)", "Venice AI", "glm-5-3-flash-uncensored", U, NF_,
                "De-alignt, 128k", true, false, VENICE));
        list.add(new ModelEntry("Gemma 4 26B A4B Uncensored E2EE (Venice)", "Venice AI", "e2ee-gemma-4-26b-a4b-uncensored-p", U, NF_,
                "Ende-zu-Ende-verschluesselt, unzensiert", true, false, VENICE));
        // --- Glama (guenstig, Pay-per-Token) ---
        list.add(new ModelEntry("Cydonia 24B v4.1 (Glama)", "Glama", "thedrummer/cydonia-24b-v4.1", U, NF_,
                "$0.30/$0.50 pro M, 128k", true, false, GLAMA));
        list.add(new ModelEntry("Dolphin Mistral 24B Venice (Glama)", "Glama", "cognitivecomputations/dolphin-mistral-24b-venice-edition", U, NF_,
                "$0.30/$0.50 pro M", true, false, GLAMA));
        list.add(new ModelEntry("UnslopNemo 12B (Glama)", "Glama", "thedrummer/unslopnemo-12b", U, NF_,
                "$0.10/$0.30 pro M", true, false, GLAMA));
        // --- Infermatic ($5 Startguthaben) ---
        list.add(new ModelEntry("Cydonia 24B v4.1 (Infermatic)", "Infermatic", "thedrummer/cydonia-24b-v4.1", U, NF_,
                "Kein allgemein zugesichertes Startguthaben; Pay-per-Token-Tarif", true, false, INFM));
        // --- OpenRouter (bereits verifiziert) ---
        list.add(new ModelEntry("Dolphin Mistral 24B Venice (OpenRouter)", "OpenRouter",
                "cognitivecomputations/dolphin-mistral-24b-venice-edition", U, NF_, "Dolphin-Finetune ohne Zensur, 128k", true, false, OR));
        list.add(new ModelEntry("Cydonia 24B v4.1 (OpenRouter)", "OpenRouter",
                "thedrummer/cydonia-24b-v4.1", U, NF_, "Mistral-Nemo-Finetune, unzensiert, 128k", true, false, OR));
        list.add(new ModelEntry("UnslopNemo 12B (OpenRouter)", "OpenRouter",
                "thedrummer/unslopnemo-12b", U, NF_, "Sehr filterarm, 1M Kontext", true, false, OR));
        list.add(new ModelEntry("Skyfall 36B v2 (OpenRouter)", "OpenRouter",
                "thedrummer/skyfall-36b-v2", U, NF_, "RP/Story-Finetune ohne Zensur, 32k", true, false, OR));
        list.add(new ModelEntry("MythoMax L2 13B (OpenRouter)", "OpenRouter",
                "gryphe/mythomax-l2-13b", U, NF_, "Klassiker fuer Story/RP, 4k", true, false, OR));
        list.add(new ModelEntry("Lunaris 8B (OpenRouter)", "OpenRouter",
                "sao10k/l3-lunaris-8b", U, NF_, "Llama-3-RP-Finetune, sehr guenstig, 8k", true, false, OR));
        // --- nofilter.ai / uncensored.ai ---
        list.add(new ModelEntry("Uncensored.ai (API-Pro erforderlich)", "Uncensored.ai", "default", U, NF_,
                "Login mit 'email:passwort'; kostenloser Webchat (3/Tag) ist keine kostenlose API-Quote, API Pro-pflichtig", true, false, UAI));
        list.add(new ModelEntry("NoFilter Standard (Business)", "NoFilter", "standard", U, NF_,
                "NUR mit Business-Key (ab $79/Monat, kein anonymer Zugang). Ohne Key antwortet automatisch der HF-Space", true, false, NF));
        // --- lokal ---
        list.add(new ModelEntry("Llama-3-8B Lexi Uncensored (lokal, Legacy)", "LocalLLM",
                "", U, NF_, "Legacy llama.cpp /completion, Textmodus ohne Agent-Tool-Calling", false, true, "http://127.0.0.1:8080/completion"));
        list.add(new ModelEntry("GGUF lokal (llama.cpp via Termux)", "llama.cpp",
                "local-model", C, NF_, "llama-server wird aus der App über Termux gestartet; OpenAI-kompatibel, Tool-Calling abhängig von Modell/Chat-Template",
                false, true, "http://127.0.0.1:8080/v1"));
        list.add(new ModelEntry("Ollama (lokales Modell wählen)", "Ollama",
                "", U, NF_, "Ollama auf 127.0.0.1:11434; Modell-ID wird per lokalen Laufzeiten erkannt",
                false, true, "http://127.0.0.1:11434/v1"));
        list.add(new ModelEntry("LM Studio (lokales Modell wählen)", "LM Studio",
                "", U, NF_, "LM Studio auf 127.0.0.1:1234; Modell-ID wird per lokalen Laufzeiten erkannt",
                false, true, "http://127.0.0.1:1234/v1"));

        // ===================== OPENROUTER FREE-VARIANTEN (20 RPM / 50 RPD) =====================
        list.add(new ModelEntry("Gemma 4 31B (free)", "OpenRouter", "google/gemma-4-31b-it:free", C, NF_, "Google Open-Weight, 262k, multimodal", true, true, OR));
        list.add(new ModelEntry("Gemma 4 26B A4B (free)", "OpenRouter", "google/gemma-4-26b-a4b-it:free", C, NF_, "Google Open-Weight, 262k, multimodal", true, true, OR));
        list.add(new ModelEntry("GLM 5.3 (free)", "OpenRouter", "z-ai/glm-5.3:free", C, NF_, "Z.ai, 1M Kontext", true, true, OR));
        list.add(new ModelEntry("Nemotron 3 Ultra 550B (free)", "OpenRouter", "nvidia/nemotron-3-ultra-550b-a55b:free", R, NF_, "NVIDIA, 1M Kontext", true, true, OR));
        list.add(new ModelEntry("Nemotron 3.5 Lightning (free)", "OpenRouter", "nvidia/nemotron-3.5-lightning:free", C, NF_, "NVIDIA, 1M Kontext, schnell", true, true, OR));
        list.add(new ModelEntry("Nemotron 3.5 Super VL (free)", "OpenRouter", "nvidia/nemotron-3.5-super-vl:free", C, NF_, "NVIDIA, multimodal, 1M Kontext", true, true, OR));
        list.add(new ModelEntry("Nemotron Nano Omni 30B (free, reasoning)", "OpenRouter", "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free", R, NF_, "NVIDIA, multimodal (Bild/Audio/Video)", true, true, OR));
        list.add(new ModelEntry("INTELLECT-4 (free)", "OpenRouter", "prime-intellect/intellect-4:free", C, NF_, "Prime Intellect, 1M Kontext", true, true, OR));
        list.add(new ModelEntry("Particle-1 (free)", "OpenRouter", "particle-ai/particle-1:free", C, NF_, "Particle AI, 1M Kontext, multimodal", true, true, OR));
        list.add(new ModelEntry("Flint 1.1 (free)", "OpenRouter", "recursive/flint-v1.1:free", C, NF_, "Recursive, 262k Kontext", true, true, OR));
        list.add(new ModelEntry("LFM3 1.7B (free)", "OpenRouter", "liquid/lfm-3-1.7b:free", C, NF_, "LiquidAI, klein & schnell, 262k", true, true, OR));

        // ===================== NVIDIA NIM (Developer-Free, Limits modell-/kontoabhängig) =====================
        list.add(new ModelEntry("Nemotron 3.5 Lightning 30B (NVIDIA)", "NVIDIA NIM", "nvidia/nemotron-3.5-lightning-30b-a3b", C, NF_, "Developer-Free; Modell-/Kontolimit dynamisch, keine pauschale RPM-Zahl", true, true, NV));
        list.add(new ModelEntry("Nemotron 3.5 Super VL 120B (NVIDIA)", "NVIDIA NIM", "nvidia/nemotron-3.5-super-vl-120b-a12b", C, NF_, "Developer-Free; modell-/kontoabhängige Quote, multimodal", true, true, NV));
        list.add(new ModelEntry("Nemotron 3 Ultra 550B (NVIDIA)", "NVIDIA NIM", "nvidia/nemotron-3-ultra-550b-a55b", R, NF_, "Developer-Free; modell-/kontoabhängige Quote, Reasoning", true, true, NV));
        list.add(new ModelEntry("Nemotron Nano Omni 30B (NVIDIA)", "NVIDIA NIM", "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning", R, NF_, "Developer-Free; modell-/kontoabhängige Quote, multimodal", true, true, NV));
        list.add(new ModelEntry("GLM 5.3 Flash (NVIDIA)", "NVIDIA NIM", "z-ai/glm-5.3-flash", C, NF_, "Developer-Free; Modell-/Kontolimit dynamisch", true, true, NV));
        list.add(new ModelEntry("Kimi K3.1 Pro (NVIDIA)", "NVIDIA NIM", "moonshotai/kimi-k3.1-pro", R, NF_, "Developer-Free; modell-/kontoabhängige Quote, Moonshot", true, true, NV));
        list.add(new ModelEntry("Qwen4 35B A3B (NVIDIA)", "NVIDIA NIM", "qwen/qwen4-35b-a3b", C, NF_, "Developer-Free; modell-/kontoabhängige Quote, Alibaba", true, true, NV));
        list.add(new ModelEntry("Gemma 3 12B (NVIDIA)", "NVIDIA NIM", "google/gemma-3-12b-it", C, NF_, "Developer-Free; modell-/kontoabhängige Quote, Google", true, true, NV));
        list.add(new ModelEntry("MiniMax M3.1 Flash (NVIDIA)", "NVIDIA NIM", "minimaxai/minimax-m3.1-flash", C, NF_, "Developer-Free; Modell-/Kontolimit dynamisch", true, true, NV));

        // ===================== SambaNova (Credits/Zahlungsmethode erforderlich) =====================
        list.add(new ModelEntry("GLM 5.3 (SambaNova)", "SambaNova", "GLM-5.3", C, NF_, "API-Zugang mit Zahlungsmethode/Credits; kein allgemeines Gratis-Tier", true, false, SMB));
        list.add(new ModelEntry("gpt-oss 120B (SambaNova)", "SambaNova", "gpt-oss-120b", R, NF_, "API-Zugang mit Zahlungsmethode/Credits; kein allgemeines Gratis-Tier", true, false, SMB));
        list.add(new ModelEntry("Gemma 4 31B (SambaNova)", "SambaNova", "gemma-4-31B-it", C, NF_, "API-Zugang mit Zahlungsmethode/Credits; kein allgemeines Gratis-Tier", true, false, SMB));
        list.add(new ModelEntry("MiniMax M3.1 Flash (SambaNova)", "SambaNova", "MiniMax-M3.1-Flash", C, NF_, "Kein allgemeines kostenloses API-Kontingent bestätigt", true, false, SMB));


        // ===================== HuggingFace Inference API (keine pauschalen Free-Credits) =====================
        list.add(new ModelEntry("gpt-oss 120B (HuggingFace)", "HuggingFace", "openai/gpt-oss-120b", R, NF_, "Kein pauschales Inference-Free-Kontingent; Tarif/Credits prüfen", true, false, HF));
        list.add(new ModelEntry("gpt-oss 20B (HuggingFace)", "HuggingFace", "openai/gpt-oss-20b", R, NF_, "Kein pauschales Inference-Free-Kontingent; Tarif/Credits prüfen", true, false, HF));
        list.add(new ModelEntry("DeepSeek V4.1 Flash (HuggingFace)", "HuggingFace", "deepseek-ai/DeepSeek-V4.1-Flash", C, NF_, "Kein pauschales Inference-Free-Kontingent; Tarif/Credits prüfen", true, false, HF));

        // ===================== Chutes (Credits/Tarif prüfen) =====================
        list.add(new ModelEntry("DeepSeek V4.1 Flash (Chutes)", "Chutes", "deepseek-ai/DeepSeek-V4.1-Flash", C, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("GLM 5.3 (Chutes)", "Chutes", "zai-org/GLM-5.3", C, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("GLM 5.4 (Chutes)", "Chutes", "zai-org/GLM-5.4", C, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("Qwen4 Max (Chutes)", "Chutes", "Qwen/Qwen4-Max", C, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("gpt-oss 120B (Chutes)", "Chutes", "openai/gpt-oss-120b-TEE", R, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("Kimi K3.1 Pro (Chutes)", "Chutes", "moonshotai/Kimi-K3.1-Pro-TEE", R, NF_, "Kein garantiertes Gratis-Tagesbudget; Tarif/Credits prüfen", true, false, CHUTES));
        list.add(new ModelEntry("Qwen3 Coder Next (Chutes)", "Chutes", "Qwen/Qwen3-Coder-Next-TEE", CODE, NF_, "Kein garantiertes Gratis-Tagesbudget; Coding-Tarif prüfen", true, false, CHUTES));

        // ===================== Glama (Gateway-Tarif trotz $0-Modellpreis prüfen) =====================
        list.add(new ModelEntry("OpenRouter-Free-Sammlung (Glama, $0)", "Glama", "openrouter/free", C, NF_, "Modellpreis $0; Glama-Gateway-Zugang/Tarif kann trotzdem kostenpflichtig sein", true, false, GLAMA));
        list.add(new ModelEntry("Ling 3.1 Flash (Glama, $0)", "Glama", "inclusionai/ling-3.1-flash", C, NF_, "Modellpreis $0; Glama-Gateway-Zugang/Tarif kann trotzdem kostenpflichtig sein", true, false, GLAMA));
        list.add(new ModelEntry("Qwen3.7 Flash (Glama)", "Glama", "alibaba/qwen3.7-flash", C, NF_, "$0.03/$0.13 pro M", true, false, GLAMA));
        list.add(new ModelEntry("Mistral Nemo (Glama)", "Glama", "mistral/mistral-nemo", C, NF_, "$0.02/$0.03 pro M", true, false, GLAMA));

        // ===================== Synthetic (Startguthaben nicht bestätigt) =====================
        list.add(new ModelEntry("gpt-oss 120B (Synthetic)", "Synthetic", "hf:openai/gpt-oss-120b", R, NF_, "Startguthaben nicht bestätigt; Konto/Tarif prüfen", true, false, SYN));
        list.add(new ModelEntry("GLM 5.3 Flash (Synthetic)", "Synthetic", "hf:zai-org/GLM-5.3-Flash", C, NF_, "Startguthaben nicht bestätigt; Konto/Tarif prüfen", true, false, SYN));
        list.add(new ModelEntry("DeepSeek V4.1 Flash (Synthetic)", "Synthetic", "hf:deepseek-ai/DeepSeek-V4.1-Flash-1214", C, NF_, "Startguthaben nicht bestätigt; Konto/Tarif prüfen", true, false, SYN));
        list.add(new ModelEntry("Syn Small Text (Synthetic)", "Synthetic", "syn:small:text", C, NF_, "Eigenes Small-Modell", true, false, SYN));

        // ===================== Inference.net (Aufladung/Pass erforderlich) =====================
        list.add(new ModelEntry("GLM 5.3 Flash (Inference.net)", "Inference.net", "glm-5.3-flash", C, NF_, "Kein allgemeines kostenloses API-Kontingent bestätigt", true, false, INFNET));
        list.add(new ModelEntry("GLM 5.4 (Inference.net)", "Inference.net", "glm-5.4", C, NF_, "Kein allgemeines kostenloses API-Kontingent bestätigt", true, false, INFNET));
        list.add(new ModelEntry("DeepSeek V4.1 Flash (Inference.net)", "Inference.net", "deepseek-v4.1-flash", C, NF_, "Kein allgemeines kostenloses API-Kontingent bestätigt", true, false, INFNET));
        list.add(new ModelEntry("Ergo 1.0 (Inference.net)", "Inference.net", "ergo-1.0", C, NF_, "Amazon Ergo, 1M Kontext, $0.90/$2.10 pro M", true, false, INFNET));
        list.add(new ModelEntry("Gemma 3 27B (Inference.net)", "Inference.net", "gemma-3-27b-it", C, NF_, "Google, Open-Weight", true, false, INFNET));

        // ===================== KOSTENLOS: Z.ai / DashScope / ModelScope / SiliconFlow =====================
        list.add(new ModelEntry("GLM 4.7 Flash (Z.ai, gratis)", "Z.ai", "glm-4.7-flash", C, NF_, "Tokenpreis aktuell 0 USD; genaue API-Quote kontoabhängig, nicht pauschal veröffentlicht", true, true, ZAI));
        list.add(new ModelEntry("GLM 5.3 (Z.ai)", "Z.ai", "glm-5.3", C, NF_, "Flaggschiff, guenstig", true, false, ZAI));
        list.add(new ModelEntry("GLM 5.4 (Z.ai)", "Z.ai", "glm-5.4", C, NF_, "Neueste Generation (2026-Doku)", true, false, ZAI));
        list.add(new ModelEntry("GLM 4.6 (Z.ai Coding Plan)", "Z.ai Coding", "glm-4.6", C, NF_, "Coding-Plan-Key (Endpoint coding/paas/v4)", true, false, ZAI_CODING));
        list.add(new ModelEntry("Qwen Plus (DashScope)", "DashScope", "qwen-plus", C, NF_, "Regionale/zeitlich begrenzte Quote; für Österreich nicht zugesichert", true, false, DASH));
        list.add(new ModelEntry("Qwen3 Max (DashScope)", "DashScope", "qwen3-max", R, NF_, "Regionale/zeitlich begrenzte Quote; für Österreich nicht zugesichert", true, false, DASH));
        list.add(new ModelEntry("Qwen3 Coder Plus (DashScope)", "DashScope", "qwen3-coder-plus", CODE, NF_, "Alibaba, Coding", true, false, DASH));
        list.add(new ModelEntry("Qwen3 235B A22B (ModelScope)", "ModelScope", "Qwen/Qwen3-235B-A22B", C, NF_, "Modell-/kontoabhängiges Kontingent; keine allgemeine 2.000/Tag-Garantie", true, true, MS));
        list.add(new ModelEntry("DeepSeek V3 (ModelScope)", "ModelScope", "deepseek-ai/DeepSeek-V3", C, NF_, "Modell-/kontoabhängiges Kontingent; keine allgemeine 2.000/Tag-Garantie", true, true, MS));
        list.add(new ModelEntry("Kimi K2 Instruct (ModelScope)", "ModelScope", "moonshotai/Kimi-K2-Instruct", C, NF_, "Modell-/kontoabhängiges Kontingent; keine allgemeine 2.000/Tag-Garantie", true, true, MS));
        list.add(new ModelEntry("Qwen2.5 7B (SiliconFlow, gratis)", "SiliconFlow", "Qwen/Qwen2.5-7B-Instruct", C, NF_, "Free-Modelle je nach Modell/Konto; tatsächliche Quote im Dashboard prüfen", true, true, SF));
        list.add(new ModelEntry("GLM 4 9B (SiliconFlow, gratis)", "SiliconFlow", "THUDM/glm-4-9b-chat", C, NF_, "Free-Modelle je nach Modell/Konto; tatsächliche Quote im Dashboard prüfen", true, true, SF));
        list.add(new ModelEntry("Qwen2.5 Coder 7B (SiliconFlow, gratis)", "SiliconFlow", "Qwen/Qwen2.5-Coder-7B-Instruct", CODE, NF_, "Free-Modell je nach Modell/Konto; Coding-Quote im Dashboard prüfen", true, true, SF));

        // ===================== FREE / TRIAL API-MODELLE =====================
        list.add(new ModelEntry("GPT-OSS 120B (Groq)", "Groq", "openai/gpt-oss-120b", C, NF_, "Free-Tier: 10 RPM / 100 RPD für dieses Modell; Limits gelten auf Organisationsebene", true, true, GROQ));
        list.add(new ModelEntry("Llama 3.1 8B (Cerebras)", "Cerebras", "llama3.1-8b", C, NF_, "Einmaliges Startguthaben, kein dauerhaftes Gratis-Kontingent", true, false, CEREBRAS));
        list.add(new ModelEntry("Mistral Small 3.2 24B (API-Tarif)", "Mistral", "mistral-small-3.2-24b-instruct", C, NF_, "API-Tarif kostenpflichtig; kein allgemeines Free-Kontingent, 131k", true, false, MISTRAL));
        list.add(new ModelEntry("Command R7B (Cohere, Trial-Key)", "Cohere", "command-r7b-12-2024", C, NF_, "Trial-Key: Chat 20 RPM / 1.000 API-Aufrufe pro Monat, 128k", true, true, COHERE));
        list.add(new ModelEntry("Llama 3.3 70B (Venice AI, API-Tarif)", "Venice AI", "llama-3.3-70b", C, NF_, "128k, $0.70/$2.80 pro M; kostenlose Webprompts sind keine API-Quote", true, false, VENICE));

        // ===================== STARTGUTHABEN (einmalig gratis, danach Bezahlung) =====================
        list.add(new ModelEntry("Llama 3.3 70B (Scaleway Free Tier)", "Scaleway", "llama-3.3-70b-instruct", C, NF_, "Free-Tier bis zu 1 Mio. Tokens; danach kostenpflichtig, Kontobedingungen prüfen", true, true, SCW));
        list.add(new ModelEntry("DeepSeek R1 Distill 70B (Scaleway Free Tier)", "Scaleway", "deepseek-r1-distill-llama-70b-instruct", R, NF_, "Free-Tier bis zu 1 Mio. Tokens; danach kostenpflichtig, Kontobedingungen prüfen", true, true, SCW));
        list.add(new ModelEntry("Qwen2.5 Coder 32B (Scaleway Free Tier)", "Scaleway", "qwen2.5-coder-32b-instruct", CODE, NF_, "Free-Tier bis zu 1 Mio. Tokens; danach kostenpflichtig, Kontobedingungen prüfen", true, true, SCW));
        list.add(new ModelEntry("Llama 3.3 70B Turbo (Together)", "Together", "meta-llama/Llama-3.3-70B-Instruct-Turbo", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, TOG));
        list.add(new ModelEntry("DeepSeek V3 (Together)", "Together", "deepseek-ai/DeepSeek-V3", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, TOG));
        list.add(new ModelEntry("Llama 3.3 70B (Fireworks)", "Fireworks", "accounts/fireworks/models/llama-v3p3-70b-instruct", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, FW));
        list.add(new ModelEntry("DeepSeek V3 (Fireworks)", "Fireworks", "accounts/fireworks/models/deepseek-v3", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, FW));
        list.add(new ModelEntry("DeepSeek V4.1 Flash (DeepInfra)", "DeepInfra", "deepseek-ai/DeepSeek-V4.1-Flash", C, NF_, "Kein automatisch zugesichertes Startguthaben; Pay-per-Token-Tarif", true, false, DI));
        list.add(new ModelEntry("Llama 3.1 8B (DeepInfra)", "DeepInfra", "meta-llama/Llama-3.1-8B-Instruct", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, DI));
        list.add(new ModelEntry("gpt-oss 120B (DeepInfra)", "DeepInfra", "openai/gpt-oss-120b", R, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, DI));
        list.add(new ModelEntry("DeepSeek V4.1 Flash (NEBIUS)", "NEBIUS", "deepseek-ai/DeepSeek-V4.1-Flash", C, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, NEB));
        list.add(new ModelEntry("gpt-oss 120B (NEBIUS)", "NEBIUS", "openai/gpt-oss-120b", R, NF_, "Kein automatisch zugesichertes Startguthaben; API-Tarif kostenpflichtig", true, false, NEB));
        list.add(new ModelEntry("Kimi K2 0711 (Moonshot)", "Moonshot", "kimi-k2-0711-preview", C, NF_, "Kein allgemein zugesichertes Startguthaben; 256k Kontext", true, false, MOON));
        list.add(new ModelEntry("Kimi K2 Thinking (Moonshot)", "Moonshot", "kimi-k2-thinking", R, NF_, "Kein allgemein zugesichertes Startguthaben; Pay-per-Token-Tarif", true, false, MOON));
        list.add(new ModelEntry("Llama 3.3 70B Instruct (OpenRouter)", "OpenRouter", "meta-llama/llama-3.3-70b-instruct", C, NF_, "131k, $0.59/M", true, false, OR));
        list.add(new ModelEntry("Llama 4 Scout (OpenRouter)", "OpenRouter", "meta-llama/llama-4-scout", C, NF_, "1.3M Kontext, multimodal, $0.10/M", true, false, OR));
        list.add(new ModelEntry("Llama 4 Maverick (OpenRouter)", "OpenRouter", "meta-llama/llama-4-maverick", C, NF_, "524k, multimodal, $0.35/M", true, false, OR));
        list.add(new ModelEntry("Mistral Nemo (OpenRouter)", "OpenRouter", "mistralai/mistral-nemo", C, NF_, "131k, $0.03/M", true, false, OR));
        list.add(new ModelEntry("DeepSeek R1 0528 (OpenRouter)", "OpenRouter", "deepseek/deepseek-r1-0528", R, NF_, "Reasoning, 164k, $0.50/M", true, false, OR));
        list.add(new ModelEntry("Gemma 3 27B (OpenRouter)", "OpenRouter", "google/gemma-3-27b-it", C, NF_, "131k, multimodal, $0.08/M", true, false, OR));

        // ===================== CODING / GUENSTIG =====================
        list.add(new ModelEntry("DeepSeek V3 (Coder)", "DeepSeek API", "deepseek-chat", CODE, NF_, "Sehr guenstig, stark bei Code", true, false, DEEPSEEK));
        list.add(new ModelEntry("DeepSeek Coder", "DeepSeek API", "deepseek-coder", CODE, NF_, "Code-Spezialist", true, false, DEEPSEEK));
        list.add(new ModelEntry("Command A (Cohere)", "Cohere", "command-a-03-2025", C, NF_, "Neueste Generation, 256k", true, false, COHERE));   // FIX: command-r(-08-2024) wurde vom Provider entfernt (404)
        list.add(new ModelEntry("Mistral Large", "Mistral", "mistral-large-latest", C, NF_, "Mistral Flaggschiff", true, false, MISTRAL));
        list.add(new ModelEntry("Sonar (Perplexity)", "Perplexity", "sonar", C, NF_, "Mit Websuche, 128k", true, false, PERPLEXITY));
        list.add(new ModelEntry("Sonar Pro (Perplexity)", "Perplexity", "sonar-pro", C, NF_, "Mit Websuche, staerker", true, false, PERPLEXITY));

        // ===================== GEFILTERT (kommerziell) =====================
        list.add(new ModelEntry("GPT-4o", "OpenAI", "gpt-4o", C, F, "OpenAI", true, false, OPENAI));
        list.add(new ModelEntry("GPT-4o mini", "OpenAI", "gpt-4o-mini", C, F, "OpenAI, guenstig", true, false, OPENAI));
        list.add(new ModelEntry("GPT-4o latest (NanoGPT)", "NanoGPT", "chatgpt-4o-latest", C, F, "Startguthaben nicht bestätigt; API-Tarif/Guthaben prüfen", true, false, NANO));
        list.add(new ModelEntry("DALL-E 3", "OpenAI", "dall-e-3", "Image", F, "Bildgenerierung", true, false, OPENAI));
        list.add(new ModelEntry("Claude 3.5 Sonnet", "Anthropic", "claude-3-5-sonnet-20241022", C, F, "Anthropic", true, false, ANTHROPIC));
        list.add(new ModelEntry("Claude 3 Haiku", "Anthropic", "claude-3-haiku-20240307", C, F, "Anthropic, schnell", true, false, ANTHROPIC));
        list.add(new ModelEntry("Gemini 2.5 Flash", "Google", "gemini-2.5-flash", C, F, "Google, Gratis-Tier (AI Studio)", true, true, GOOGLE));
        list.add(new ModelEntry("Gemini 2.0 Pro", "Google", "gemini-2.0-pro-exp", C, F, "Google", true, false, GOOGLE));
        list.add(new ModelEntry("Imagen 3", "Google", "imagen-3.0-generate-002", "Image", F, "Bildgenerierung", true, false, GOOGLE_NATIVE));

        return applyOverrides(list);
    }

    public static List<ModelEntry> getByFilterType(String filterType) {
        List<ModelEntry> result = new ArrayList<>();
        for (ModelEntry e : getAll()) if (e.filterType.equals(filterType)) result.add(e);
        // Sortierung: Uncensored zuerst, dann Gratis, dann Rest
        Collections.sort(result, (a, b) -> {
            int ua = "Uncensored".equals(a.category) ? 0 : 1, ub = "Uncensored".equals(b.category) ? 0 : 1;
            if (ua != ub) return ua - ub;
            return Boolean.compare(b.free, a.free);
        });
        return result;
    }

    public static List<String> getAllCategories(String filterType) {
        Set<String> set = new LinkedHashSet<>();
        for (ModelEntry e : getAll()) if (e.filterType.equals(filterType)) set.add(e.category);
        return new ArrayList<>(set);
    }

    /** Provider-Namen aller Katalog-Eintraege (fuer Verify-Script / Debug). */
    public static List<String> getProviders() {
        Set<String> set = new LinkedHashSet<>();
        for (ModelEntry e : getAll()) set.add(e.provider);
        return new ArrayList<>(set);
    }
}
