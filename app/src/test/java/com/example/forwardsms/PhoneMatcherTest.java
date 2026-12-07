package com.example.forwardsms;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PhoneMatcherTest {

    @Test
    public void wildcardMatchesNonBlankSendersOnly() {
        assertTrue(PhoneMatcher.isWildcard("*"));
        assertTrue(PhoneMatcher.isWildcard(" * "));
        assertFalse(PhoneMatcher.isWildcard(""));

        assertTrue(PhoneMatcher.matchesSender("*", "+905551234567"));
        assertTrue(PhoneMatcher.matchesSender("*", "GARANTI"));
        assertFalse(PhoneMatcher.matchesSender("*", ""));
        assertFalse(PhoneMatcher.matchesSender("*", "   "));
    }

    @Test
    public void turkishAndInternationalFormatsMatch() {
        assertTrue(PhoneMatcher.matchesSender("0532 111 22 33", "+90 (532) 111-2233"));
        assertTrue(PhoneMatcher.matchesSender("+905321112233", "00905321112233"));
        assertTrue(PhoneMatcher.matchesSender("5321112233", "+90 532 111 22 33"));
        assertTrue(PhoneMatcher.matchesSender("05321112233", "5321112233"));
    }

    @Test
    public void differentAreaCodesDoNotCollide() {
        assertFalse(PhoneMatcher.matchesSender("0212 123 45 67", "+90 216 123 45 67"));
    }

    @Test
    public void differentExplicitCountryCodesDoNotCollide() {
        assertFalse(PhoneMatcher.matchesSender("+1 532 111 2233", "+91 532 111 2233"));
    }

    @Test
    public void shortcodesDoNotFalselyMatchFullNumbers() {
        assertTrue(PhoneMatcher.matchesSender("3344", "3344"));
        assertFalse(PhoneMatcher.matchesSender("3344", "+905321113344"));
        assertFalse(PhoneMatcher.matchesSender("+905321113344", "3344"));
    }

    @Test
    public void alphanumericSenderIdsMatchCaseInsensitively() {
        assertTrue(PhoneMatcher.matchesSender("GARANTI", "garanti"));
        assertTrue(PhoneMatcher.matchesSender("Ziraat Bank", "ziraat   bank"));
        assertFalse(PhoneMatcher.matchesSender("GARANTI", "AKBANK"));
    }

    @Test
    public void destinationValidationAndSanitizationWork() {
        assertFalse(PhoneMatcher.isValidDestinationNumber("*"));
        assertFalse(PhoneMatcher.isValidDestinationNumber(""));
        assertFalse(PhoneMatcher.isValidDestinationNumber("   "));
        assertFalse(PhoneMatcher.isValidDestinationNumber("GARANTI"));
        assertFalse(PhoneMatcher.isValidDestinationNumber("12"));

        assertTrue(PhoneMatcher.isValidDestinationNumber("+905321112233"));
        assertTrue(PhoneMatcher.isValidDestinationNumber("0532 111 22 33"));
        assertTrue(PhoneMatcher.isValidDestinationNumber("3344"));

        assertEquals("+905321112233", PhoneMatcher.sanitizeDialNumber("+90 (532) 111-2233"));
        assertEquals("05321112233", PhoneMatcher.sanitizeDialNumber("0532 111 22 33"));
    }
}
