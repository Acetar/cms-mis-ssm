package com.lab.cms;

import com.lab.cms.security.PasswordService;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PasswordServiceTest {
    private final PasswordService passwordService = new PasswordService();

    @Test
    public void encodeAndMatch() {
        String hash = passwordService.encode("Admin@123456");
        assertNotEquals("Admin@123456", hash);
        assertTrue(passwordService.matches("Admin@123456", hash));
        assertFalse(passwordService.matches("wrong-password", hash));
    }

    @Test
    public void invalidHashReturnsFalse() {
        assertFalse(passwordService.matches("anything", "not-a-bcrypt-hash"));
        assertFalse(passwordService.matches(null, null));
    }
}
