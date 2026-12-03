package com.khamar.util;

import java.util.regex.Pattern;

/**
 * Masks personal data (e-mail addresses and phone numbers) before text leaves the application,
 * for example before a prompt is sent to an external AI model.
 * <p>
 * Example: {@code mask("Call 01712345678 or mail a.b@example.com")} returns
 * {@code "Call [phone] or mail [email]"}.
 */
public final class PiiMasker {

    public static final String EMAIL_TOKEN = "[email]";
    public static final String PHONE_TOKEN = "[phone]";

    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /**
     * A phone number: optional '+', then 8 to 15 digits (ASCII or Bangla) that may be separated by single
     * spaces, dots or hyphens, not glued to other letters or digits. Covers Bangladeshi mobiles such as
     * {@code 01712345678}, {@code +8801712345678} and {@code 017-1234-5678}.
     */
    private static final Pattern PHONE = Pattern.compile(
            "(?<![\\p{L}\\p{N}])\\+?(?:[0-9০-৯][\\s.\\-]?){7,14}[0-9০-৯](?![\\p{L}\\p{N}])");

    private PiiMasker() {
    }

    /** @return the text with e-mail addresses and phone numbers replaced; {@code null} stays {@code null}. */
    public static String mask(String text) {
        if (text == null) {
            return null;
        }
        String withoutEmails = EMAIL.matcher(text).replaceAll(EMAIL_TOKEN);
        return PHONE.matcher(withoutEmails).replaceAll(PHONE_TOKEN);
    }
}
