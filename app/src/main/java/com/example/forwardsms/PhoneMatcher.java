package com.example.forwardsms;

import java.util.Locale;

public final class PhoneMatcher {

    public static final String WILDCARD = "*";
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr");

    private PhoneMatcher() {
    }

    public static boolean isWildcard(String value) {
        return value != null && WILDCARD.equals(value.trim());
    }

    public static boolean containsLetters(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isLetter(value.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidDestinationNumber(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || isWildcard(trimmed) || containsLetters(trimmed)) {
            return false;
        }
        String sanitized = sanitizeDialNumber(trimmed);
        if (sanitized.isEmpty()) {
            return false;
        }
        String digitsOnly = sanitized.startsWith("+") ? sanitized.substring(1) : sanitized;
        if (digitsOnly.length() < 3 || digitsOnly.length() > 16) {
            return false;
        }
        for (int i = 0; i < digitsOnly.length(); i++) {
            if (!isAsciiDigit(digitsOnly.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static String sanitizeDialNumber(String value) {
        if (value == null) {
            return "";
        }
        String stripped = stripFormattingChars(value.trim());
        if (stripped.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(stripped.length());
        for (int i = 0; i < stripped.length(); i++) {
            char c = stripped.charAt(i);
            if (c == '+' && sb.length() == 0) {
                sb.append(c);
            } else if (isAsciiDigit(c)) {
                sb.append(c);
            } else {
                return "";
            }
        }
        if ("+".equals(sb.toString())) {
            return "";
        }
        return sb.toString();
    }

    public static boolean matchesSender(String ruleReceiveNo, String incomingSender) {
        if (ruleReceiveNo == null || incomingSender == null) {
            return false;
        }
        String ruleTrimmed = ruleReceiveNo.trim();
        String incomingTrimmed = incomingSender.trim();
        if (ruleTrimmed.isEmpty() || incomingTrimmed.isEmpty()) {
            return false;
        }
        if (WILDCARD.equals(ruleTrimmed)) {
            return true;
        }
        if (containsLetters(ruleTrimmed) || containsLetters(incomingTrimmed)) {
            String normalizedRule = collapseWhitespace(ruleTrimmed);
            String normalizedIncoming = collapseWhitespace(incomingTrimmed);
            return normalizedRule.equalsIgnoreCase(normalizedIncoming)
                    || normalizedRule.toLowerCase(TR_LOCALE).equals(normalizedIncoming.toLowerCase(TR_LOCALE))
                    || normalizedRule.toLowerCase(Locale.ROOT).equals(normalizedIncoming.toLowerCase(Locale.ROOT));
        }

        ParsedNumber parsedRule = parseNumeric(ruleTrimmed);
        ParsedNumber parsedIncoming = parseNumeric(incomingTrimmed);
        if (parsedRule == null || parsedIncoming == null) {
            return false;
        }
        if (parsedRule.digits.equals(parsedIncoming.digits)) {
            return true;
        }
        if (parsedRule.hasInternationalPrefix && parsedIncoming.hasInternationalPrefix) {
            return false;
        }
        if (parsedRule.national.equals(parsedIncoming.national)) {
            return true;
        }
        if (parsedRule.national.length() >= 9 && parsedIncoming.national.length() >= 9) {
            String longer = parsedRule.national.length() >= parsedIncoming.national.length()
                    ? parsedRule.national
                    : parsedIncoming.national;
            String shorter = parsedRule.national.length() >= parsedIncoming.national.length()
                    ? parsedIncoming.national
                    : parsedRule.national;
            int diff = longer.length() - shorter.length();
            return diff >= 1 && diff <= 3 && longer.endsWith(shorter);
        }
        return false;
    }

    private static ParsedNumber parseNumeric(String value) {
        String stripped = stripFormattingChars(value);
        if (stripped.isEmpty()) {
            return null;
        }

        boolean hasInternationalPrefix = false;
        if (stripped.startsWith("+")) {
            hasInternationalPrefix = true;
            stripped = stripped.substring(1);
        }
        if (stripped.isEmpty()) {
            return null;
        }
        for (int i = 0; i < stripped.length(); i++) {
            if (!isAsciiDigit(stripped.charAt(i))) {
                return null;
            }
        }
        if (!hasInternationalPrefix && stripped.startsWith("00") && stripped.length() > 4) {
            hasInternationalPrefix = true;
            stripped = stripped.substring(2);
        }
        String national = (!hasInternationalPrefix && stripped.startsWith("0") && stripped.length() >= 10)
                ? stripped.substring(1)
                : stripped;
        return new ParsedNumber(hasInternationalPrefix, stripped, national);
    }

    private static String stripFormattingChars(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == ' ' || c == '-' || c == '(' || c == ')' || c == '.' || c == '/'
                    || c == '\u00A0' || (c >= '\u202A' && c <= '\u202E')) {
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String collapseWhitespace(String value) {
        return value.replaceAll("\\s+", " ").trim();
    }

    private static boolean isAsciiDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static final class ParsedNumber {
        final boolean hasInternationalPrefix;
        final String digits;
        final String national;

        ParsedNumber(boolean hasInternationalPrefix, String digits, String national) {
            this.hasInternationalPrefix = hasInternationalPrefix;
            this.digits = digits;
            this.national = national;
        }
    }
}
