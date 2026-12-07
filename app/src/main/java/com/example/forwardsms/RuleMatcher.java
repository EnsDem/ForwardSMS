package com.example.forwardsms;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class RuleMatcher {

    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr");

    private RuleMatcher() {
    }

    public static final class ForwardAction {
        private final ForwardRule rule;
        private final String destination;
        private final String formattedMessage;

        public ForwardAction(ForwardRule rule, String destination, String formattedMessage) {
            this.rule = rule;
            this.destination = destination;
            this.formattedMessage = formattedMessage;
        }

        public ForwardRule getRule() {
            return rule;
        }

        public String getDestination() {
            return destination;
        }

        public String getFormattedMessage() {
            return formattedMessage;
        }
    }

    public static boolean matchesKeyword(String keywordFilter, String messageBody) {
        if (keywordFilter == null || keywordFilter.trim().isEmpty()) {
            return true;
        }
        List<String> tokens = parseKeywordTokens(keywordFilter);
        if (tokens.isEmpty()) {
            return true;
        }
        if (messageBody == null || messageBody.isEmpty()) {
            return false;
        }

        String lowerTr = messageBody.toLowerCase(TR_LOCALE);
        String lowerRoot = messageBody.toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            String tokenTr = token.toLowerCase(TR_LOCALE);
            String tokenRoot = token.toLowerCase(Locale.ROOT);
            if (lowerTr.contains(tokenTr) || lowerRoot.contains(tokenRoot)) {
                return true;
            }
        }
        return false;
    }

    public static String formatForwardedMessage(ForwardRule rule, String sender, String body) {
        String safeBody = body != null ? body : "";
        String safeSender = sender != null ? sender.trim() : "";
        if (rule.isIncludeSender() && !safeSender.isEmpty()) {
            return "[Gelen: " + safeSender + "]\n" + safeBody;
        }
        return safeBody;
    }

    public static boolean isDuplicateRule(List<ForwardRule> existingRules, ForwardRule candidate, long ignoreRuleId) {
        if (existingRules == null || candidate == null) {
            return false;
        }
        Set<String> candidateKeywords = canonicalKeywordSet(candidate.getKeyword());
        for (ForwardRule existing : existingRules) {
            if (existing.getId() == ignoreRuleId) {
                continue;
            }
            boolean sameSender;
            if (candidate.isWildcard() || existing.isWildcard()) {
                sameSender = candidate.isWildcard() && existing.isWildcard();
            } else {
                sameSender = PhoneMatcher.matchesSender(existing.getReceiveNo(), candidate.getReceiveNo());
            }
            if (!sameSender) {
                continue;
            }
            if (!PhoneMatcher.matchesSender(existing.getForwardNo(), candidate.getForwardNo())) {
                continue;
            }
            if (canonicalKeywordSet(existing.getKeyword()).equals(candidateKeywords)) {
                return true;
            }
        }
        return false;
    }

    public static List<ForwardAction> findMatchingActions(List<ForwardRule> rules,
                                                          String incomingSender,
                                                          String messageBody) {
        List<ForwardAction> actions = new ArrayList<>();
        if (rules == null || rules.isEmpty() || incomingSender == null || incomingSender.trim().isEmpty()) {
            return actions;
        }

        for (ForwardRule rule : rules) {
            if (!rule.isEnabled()) {
                continue;
            }
            if (!PhoneMatcher.matchesSender(rule.getReceiveNo(), incomingSender)) {
                continue;
            }
            // Prevent forwarding a message right back to the number that sent it
            if (PhoneMatcher.matchesSender(rule.getForwardNo(), incomingSender)) {
                continue;
            }
            if (!matchesKeyword(rule.getKeyword(), messageBody)) {
                continue;
            }
            String destination = rule.getForwardNo();
            if (!PhoneMatcher.isValidDestinationNumber(destination)) {
                continue;
            }
            boolean alreadyTargeted = false;
            for (ForwardAction existingAction : actions) {
                if (PhoneMatcher.matchesSender(existingAction.getDestination(), destination)) {
                    alreadyTargeted = true;
                    break;
                }
            }
            if (alreadyTargeted) {
                continue;
            }
            String formattedMessage = formatForwardedMessage(rule, incomingSender, messageBody);
            actions.add(new ForwardAction(rule, destination, formattedMessage));
        }
        return actions;
    }

    private static List<String> parseKeywordTokens(String keywordFilter) {
        List<String> tokens = new ArrayList<>();
        String[] parts = keywordFilter.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                tokens.add(trimmed);
            }
        }
        return tokens;
    }

    private static Set<String> canonicalKeywordSet(String keywordFilter) {
        Set<String> set = new TreeSet<>();
        if (keywordFilter == null) {
            return set;
        }
        for (String token : parseKeywordTokens(keywordFilter)) {
            set.add(token.toLowerCase(TR_LOCALE));
        }
        return set;
    }
}
