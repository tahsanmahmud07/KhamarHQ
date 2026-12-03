package com.khamar.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PiiMaskerTest {

    @Test
    void masksEmailsAndPhoneNumbers() {
        String input = "Call me at 01712345678 or +8801812-345678, or email farmer.rahim@example.com.";
        String masked = PiiMasker.mask(input);

        assertFalse(masked.contains("01712345678"));
        assertFalse(masked.contains("8801812"));
        assertFalse(masked.contains("farmer.rahim@example.com"));
        assertTrue(masked.contains(PiiMasker.PHONE_TOKEN));
        assertTrue(masked.contains(PiiMasker.EMAIL_TOKEN));
    }

    @Test
    void masksBanglaDigitPhoneNumbers() {
        String input = "আমার নম্বর ০১৭১২৩৪৫৬৭৮।";
        String masked = PiiMasker.mask(input);
        assertFalse(masked.contains("০১৭১২৩৪৫৬৭৮"));
        assertTrue(masked.contains(PiiMasker.PHONE_TOKEN));
    }

    @Test
    void preservesRegularFarmingNumbersAndHandlesNull() {
        assertNull(PiiMasker.mask(null));
        String input = "My cow weighs 250.5 kg and is 24 months old, budget 150000 BDT.";
        assertEquals(input, PiiMasker.mask(input));
    }
}
