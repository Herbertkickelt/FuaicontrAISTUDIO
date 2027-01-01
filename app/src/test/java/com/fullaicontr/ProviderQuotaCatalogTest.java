package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProviderQuotaCatalogTest {
    @Test public void documentedLimitsAreExplicitAndSeparate() {
        ProviderQuotaCatalog.Policy poll = ProviderQuotaCatalog.get("Pollinations");
        assertNotNull(poll);
        assertEquals(20, poll.rpm);
        assertEquals(2000, poll.rpd);
        assertTrue(poll.summary.contains("2.000"));

        ProviderQuotaCatalog.Policy hf = ProviderQuotaCatalog.get("Gemma 4 Unzensiert (HF Space)");
        assertNotNull(hf);
        assertEquals(120, hf.anonymousGpuSecondsPerDay);
        assertEquals(300, hf.freeAccountGpuSecondsPerDay);

        ProviderQuotaCatalog.Policy openRouter = ProviderQuotaCatalog.get("OpenRouter");
        assertEquals(20, openRouter.rpm);
        assertEquals(50, openRouter.rpd);
        assertEquals(1000, openRouter.upgradedDailyCalls);

        ProviderQuotaCatalog.Policy cohere = ProviderQuotaCatalog.get("Cohere");
        assertEquals(20, cohere.rpm);
        assertEquals(1000, cohere.monthlyCalls);
    }

    @Test public void unknownProvidersAreNotAssignedInventedLimits() {
        assertNull(ProviderQuotaCatalog.get("A future provider"));
    }
}
