package com.example.forwardsms;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RuleMatcherTest {

    @Test
    public void disabledRulesAreSkipped() {
        ForwardRule disabled = new ForwardRule(1L, "*", "+905329998877", "", false, true, "");
        ForwardRule enabled = new ForwardRule(2L, "+905551112233", "+905329998877", "", true, true, "");

        List<RuleMatcher.ForwardAction> actions = RuleMatcher.findMatchingActions(
                Arrays.asList(disabled, enabled),
                "05551112233",
                "Merhaba"
        );

        assertEquals(1, actions.size());
        assertEquals(2L, actions.get(0).getRule().getId());
    }

    @Test
    public void keywordFilteringSupportsBlankSingleAndCommaSeparatedTokens() {
        assertTrue(RuleMatcher.matchesKeyword("", "Herhangi bir mesaj"));
        assertTrue(RuleMatcher.matchesKeyword("   ", "Herhangi bir mesaj"));
        assertTrue(RuleMatcher.matchesKeyword("kod", "Doğrulama kodunuz: 1234"));
        assertTrue(RuleMatcher.matchesKeyword("otp, şifre, kod", "Tek kullanımlık ŞİFRE: 9988"));
        assertFalse(RuleMatcher.matchesKeyword("otp, şifre", "Kargonuz teslim edildi"));
    }

    @Test
    public void turkishAndEnglishCaseInsensitivityWorks() {
        assertTrue(RuleMatcher.matchesKeyword("ŞİFRE", "yeni şifre talebi"));
        assertTrue(RuleMatcher.matchesKeyword("şifre", "YENİ ŞİFRE TALEBİ"));
        assertTrue(RuleMatcher.matchesKeyword("İPTAL", "abonelik iptal edildi"));
        assertTrue(RuleMatcher.matchesKeyword("iptal", "ABONELİK İPTAL EDİLDİ"));
        assertTrue(RuleMatcher.matchesKeyword("INFO", "Account info update"));
        assertTrue(RuleMatcher.matchesKeyword("info", "ACCOUNT INFO UPDATE"));
    }

    @Test
    public void circularLoopGuardPreventsForwardingBackToSender() {
        ForwardRule wildcardRule = new ForwardRule(
                1L, "*", "+905321112233", "", true, true, "All");

        List<RuleMatcher.ForwardAction> sameSenderActions = RuleMatcher.findMatchingActions(
                Collections.singletonList(wildcardRule),
                "0532 111 22 33",
                "Test mesaji"
        );
        assertTrue(sameSenderActions.isEmpty());

        List<RuleMatcher.ForwardAction> otherSenderActions = RuleMatcher.findMatchingActions(
                Collections.singletonList(wildcardRule),
                "+905559990000",
                "Test mesaji"
        );
        assertEquals(1, otherSenderActions.size());
    }

    @Test
    public void destinationDeduplicationAvoidsSendingTwiceToSameTarget() {
        ForwardRule rule1 = new ForwardRule(1L, "*", "05321112233", "", true, true, "Rule 1");
        ForwardRule rule2 = new ForwardRule(2L, "GARANTI", "+90 532 111 22 33", "kod", true, false, "Rule 2");
        ForwardRule rule3 = new ForwardRule(3L, "GARANTI", "+905334445566", "kod", true, true, "Rule 3");

        List<RuleMatcher.ForwardAction> actions = RuleMatcher.findMatchingActions(
                Arrays.asList(rule1, rule2, rule3),
                "GARANTI",
                "Giriş kodunuz: 4567"
        );

        assertEquals(2, actions.size());
        assertEquals("05321112233", actions.get(0).getDestination());
        assertEquals("+905334445566", actions.get(1).getDestination());
    }

    @Test
    public void messageFormattingRespectsIncludeSenderFlag() {
        ForwardRule withSender = new ForwardRule(1L, "*", "+905321112233", "", true, true, "");
        ForwardRule withoutSender = new ForwardRule(2L, "*", "+905321112233", "", true, false, "");

        assertEquals(
                "[Gelen: GARANTI]\nKod: 1234",
                RuleMatcher.formatForwardedMessage(withSender, "GARANTI", "Kod: 1234")
        );
        assertEquals(
                "Kod: 1234",
                RuleMatcher.formatForwardedMessage(withoutSender, "GARANTI", "Kod: 1234")
        );
    }

    @Test
    public void duplicateRuleDetectionRespectsIgnoreRuleId() {
        ForwardRule existing = new ForwardRule(
                10L, "0555 123 45 67", "+905329998877", "kod, şifre", true, true, "");

        ForwardRule duplicate = new ForwardRule(
                0L, "+905551234567", "0532 999 88 77", "ŞİFRE, kod", true, false, "");

        ForwardRule differentKeyword = new ForwardRule(
                0L, "+905551234567", "0532 999 88 77", "fatura", true, true, "");

        List<ForwardRule> list = Collections.singletonList(existing);
        assertTrue(RuleMatcher.isDuplicateRule(list, duplicate, -1L));
        assertFalse(RuleMatcher.isDuplicateRule(list, duplicate, 10L));
        assertFalse(RuleMatcher.isDuplicateRule(list, differentKeyword, -1L));
    }
}
