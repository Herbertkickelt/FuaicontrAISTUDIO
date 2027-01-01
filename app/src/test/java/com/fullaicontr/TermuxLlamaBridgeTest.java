package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class TermuxLlamaBridgeTest {
    @Test public void shellArgumentsAreQuotedWithoutInjection() {
        assertEquals("'/storage/emulated/0/Download/model file.gguf'",
                TermuxLlamaBridge.quote("/storage/emulated/0/Download/model file.gguf"));
        assertEquals("'a'\\''b'", TermuxLlamaBridge.quote("a'b"));
    }
}
