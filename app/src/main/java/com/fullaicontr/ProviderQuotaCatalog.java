package com.fullaicontr;

/**
 * Snapshot of provider quota documentation checked on 2027-01-01.
 * -1 means that the provider does not publish a stable universal number.
 * Limits are informational only; live account/model limits and Retry-After headers win.
 */
public final class ProviderQuotaCatalog {
    public static final String VERIFIED_AT = "2027-01-01";

    public static final class Policy {
        public final int rpm;
        public final int rpd;
        public final int monthlyCalls;
        public final int anonymousGpuSecondsPerDay;
        public final int freeAccountGpuSecondsPerDay;
        public final int upgradedDailyCalls;
        public final String summary;
        public final String sourceUrl;

        Policy(int rpm, int rpd, int monthlyCalls, int anonymousGpuSecondsPerDay,
               int freeAccountGpuSecondsPerDay, int upgradedDailyCalls,
               String summary, String sourceUrl) {
            this.rpm = rpm;
            this.rpd = rpd;
            this.monthlyCalls = monthlyCalls;
            this.anonymousGpuSecondsPerDay = anonymousGpuSecondsPerDay;
            this.freeAccountGpuSecondsPerDay = freeAccountGpuSecondsPerDay;
            this.upgradedDailyCalls = upgradedDailyCalls;
            this.summary = summary;
            this.sourceUrl = sourceUrl;
        }
    }

    private ProviderQuotaCatalog() { }

    public static Policy get(String provider) {
        if (provider == null) return null;
        switch (provider) {
            case "Pollinations":
                return new Policy(20, 2000, -1, -1, -1, -1,
                        "Free-Modelle: 20 RPM und 2.000 Anfragen pro rollierende 24 h; positiver berechtigter Saldo + API-Key nötig. Einzelne Modelle können niedriger liegen.",
                        "https://gen.pollinations.ai/docs");
            case "Gemma 4 Unzensiert (HF Space)":
                return new Policy(-1, -1, -1, 120, 300, -1,
                        "ZeroGPU: 2 Minuten/Tag unangemeldet, 5 Minuten/Tag Free-Account; Kontingent pro Account, Reset 24 h nach erster Nutzung.",
                        "https://huggingface.co/docs/hub/en/spaces-zerogpu");
            case "OpenRouter":
                return new Policy(20, 50, -1, -1, -1, 1000,
                        "Free-Varianten (:free): 20 RPM / 50 RPD; 1.000 RPD nach mindestens 10 USD gekauften Credits. Fehlversuche zählen.",
                        "https://openrouter.ai/docs/api_reference/limits");
            case "Groq":
                return new Policy(10, 100, -1, -1, -1, -1,
                        "GPT-OSS 120B Free-Plan: 10 RPM / 100 RPD; Limits gelten auf Organisationsebene. Andere Modelle/Konten weichen ab.",
                        "https://console.groq.com/docs/rate-limits");
            case "Cohere":
                return new Policy(20, -1, 1000, -1, -1, -1,
                        "Trial-Key: Chat 20 RPM und insgesamt 1.000 API-Aufrufe pro Monat; Produktionskeys sind kostenpflichtig.",
                        "https://docs.cohere.com/docs/cohere-faqs");
            case "Z.ai":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "GLM-4.7-Flash ist laut Preisliste kostenlos bepreist; eine universelle RPM-/Tagesquote ist nicht veröffentlicht. Konto-Limits prüfen.",
                        "https://docs.z.ai/guides/overview/pricing");
            case "NagaAI":
                return new Policy(10, 100, -1, -1, -1, -1,
                        "Free-Modelle: 10 RPM / 100 RPD; konto-/modellabhängig.",
                        "https://naga.ac");
            case "ElectronHub":
                return new Policy(5, 200, -1, -1, -1, -1,
                        "Free-Plan: 5 RPM; Wochen-Credits und Ad-Rewards können bis zu 200 Modellaufrufe/Tag ermöglichen.",
                        "https://electronhub.ai");
            case "NVIDIA NIM":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Developer-Free-Zugang; Quoten hängen von Modell und Konto ab. Keine pauschale RPM-Zahl zusichern.",
                        "https://build.nvidia.com");
            case "HuggingFace":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Inference API nicht mit öffentlichen ZeroGPU-Spaces verwechseln; keine pauschalen enthaltenen Free-Inference-Credits.",
                        "https://huggingface.co/docs/inference-providers/pricing");
            case "SambaNova":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "API benötigt Zahlungsmethode und Credits; kein allgemeines dauerhaft kostenloses Kontingent.",
                        "https://docs.sambanova.ai/");
            case "ModelScope":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Limits sind modell- und kontoabhängig; 2.000 Aufrufe/Tag nicht als universelle Zusage behandeln.",
                        "https://modelscope.cn");
            case "Venice AI":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kostenlose Web-Prompts sind kein zugesichertes API-Kontingent; API-Credits/Tarif separat prüfen.",
                        "https://venice.ai/settings/api");
            case "Chutes":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein dauerhaftes kostenloses Tagesbudget garantiert; Credits/Tarif vor Nutzung prüfen.",
                        "https://llm.chutes.ai");
            case "Featherless":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Das behauptete allgemeine 7-Tage-API-Testfenster ist nicht bestätigt.",
                        "https://featherless.ai");
            case "Inference.net":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Aufladung oder Inference-Pass erforderlich; kein dauerhaft kostenloses API-Kontingent.",
                        "https://inference.net");
            case "DashScope":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Neue-Nutzer-Quoten sind regional/zeitlich beschränkt und für Österreich nicht zugesichert.",
                        "https://dashscope.console.aliyun.com/");
            case "Scaleway":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Free-Tier bis zu 1 Mio. Tokens; danach kostenpflichtig. Kontobedingungen und Ablauf im Console-Konto prüfen.",
                        "https://www.scaleway.com/en/generative-apis/");
            case "Cerebras":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Startguthaben ist ein einmaliger Credit und kein dauerhaftes kostenloses API-Kontingent.",
                        "https://cloud.cerebras.ai/");
            case "Google":
            case "Gemini":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Free-Tier ist modell- und projektabhängig; die aktuelle AI-Studio-Quota pro Modell prüfen.",
                        "https://ai.google.dev/gemini-api/docs/rate-limits");
            case "Mistral":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein allgemein zugesichertes kostenloses API-Kontingent; Abrechnung nach API-Tarif.",
                        "https://console.mistral.ai/");
            case "DeepSeek API":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Pay-per-token; kein allgemein zugesichertes kostenloses API-Kontingent.",
                        "https://platform.deepseek.com/api_keys");
            case "OpenAI":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein allgemeines kostenloses API-Kontingent für alle Konten/Regionen; API-Abrechnung separat vom ChatGPT-Tarif.",
                        "https://platform.openai.com/docs/pricing");
            case "Anthropic":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein allgemeines kostenloses API-Kontingent; API wird separat nach Verbrauch abgerechnet.",
                        "https://console.anthropic.com/settings/keys");
            case "Together":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein automatisch zugesichertes Startguthaben; API-Zugang und Abrechnung im Konto prüfen.",
                        "https://api.together.xyz/settings/api-keys");
            case "Fireworks":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Credits-/Pay-per-Token-Tarif; kein allgemeines dauerhaft kostenloses API-Kontingent bestätigt.",
                        "https://fireworks.ai/account/api-keys");
            case "DeepInfra":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Angebliches Startguthaben nicht bestätigt; als Pay-per-Token-Tarif behandeln.",
                        "https://deepinfra.com/dash/api_keys");
            case "NEBIUS":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein automatisch zugesichertes Startguthaben; Kontotarif prüfen.",
                        "https://studio.nebius.ai/settings/api-keys");
            case "Moonshot":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein allgemein zugesichertes kostenloses API-Kontingent; Pay-per-Token.",
                        "https://platform.moonshot.ai/api-keys");
            case "Perplexity":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "API-Credits oder zeitlich begrenzte Aktionsguthaben; kein dauerhaftes Gratis-Tier.",
                        "https://www.perplexity.ai/settings/api");
            case "NanoGPT":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein kostenloses API-Kontingent pauschal zugesichert; Tarif/Guthaben im Konto prüfen.",
                        "https://nano-gpt.com/settings/api-keys");
            case "Infermatic":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "API ab kostenpflichtigem Plan; kostenlose Webchat-Nutzung ist keine API-Quote.",
                        "https://infermatic.ai/dashboard/api-keys");
            case "NoFilter":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kein kostenloses API-Tier; Business-Zugang/Tarif erforderlich.",
                        "https://nofilter.ai/uncensored-llms/#pricing");
            case "Z.ai Coding":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Coding-Plan-Key erforderlich; nicht mit dem kostenlosen GLM-4.7-Flash-API-Modell verwechseln.",
                        "https://z.ai/manage-apikey/apikey-list");
            case "Glama":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Ein Modellpreis von 0 USD garantiert keinen kostenlosen Gateway-/API-Zugang.",
                        "https://glama.ai/settings");
            case "Uncensored.ai":
                return new Policy(-1, -1, -1, -1, -1, -1,
                        "Kostenlose Webchat-Quote nicht als kostenlose API-Quote verwenden; API-Zugang ist Pro-pflichtig.",
                        "https://uncensored.ai/");
            default:
                return null;
        }
    }
}
