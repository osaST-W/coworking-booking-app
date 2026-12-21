package ru.oksei.coworking;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DemoSessionTest {
    @Test
    public void acceptsEachDemoPairAndRejectsMismatchedCredentials() {
        assertFalse(DemoSession.signIn("admin", "user123"));
        assertFalse(DemoSession.signIn("", ""));
        assertTrue(DemoSession.signIn("user", "user123"));
        assertTrue(DemoSession.signIn("admin", "admin123"));
    }
}
