package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class EncryptedSyncStoreTest {
    @Test
    public void encryptsAndDecryptsDataSecurelyWithPassword() throws Exception {
        String original = "{\"projects\":[\"demo\"],\"api_key\":\"secret-123\"}";
        String password = "secure-sync-passphrase";

        String encrypted = EncryptedSyncStore.encrypt(original, password);
        assertNotEquals(original, encrypted);

        String decrypted = EncryptedSyncStore.decrypt(encrypted, password);
        assertEquals(original, decrypted);
    }

    @Test(expected = Exception.class)
    public void decryptionFailsWithWrongPassword() throws Exception {
        String encrypted = EncryptedSyncStore.encrypt("secret data", "correct-pass");
        EncryptedSyncStore.decrypt(encrypted, "wrong-pass");
    }
}
