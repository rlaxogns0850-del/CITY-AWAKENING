package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AbilityProgressionManagerTest {
    @Test void everyWeaponIdIsCovered() {
        assertEquals(50, AbilityProgressionManager.rosterIds().size());
    }

    @Test void scoreThresholdsMatchMatchScopedSkillDamagePlan() {
        assertEquals(AbilityProgressionManager.Rank.DORMANT, AbilityProgressionManager.rankForScore(0));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_I, AbilityProgressionManager.rankForScore(1));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_II, AbilityProgressionManager.rankForScore(3));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_III, AbilityProgressionManager.rankForScore(5));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_IV, AbilityProgressionManager.rankForScore(8));
        assertEquals(AbilityProgressionManager.Rank.TRANSCENDENT, AbilityProgressionManager.rankForScore(12));
        assertEquals(AbilityProgressionManager.Rank.TRANSCENDENT, AbilityProgressionManager.rankForScore(100));
    }

    @Test void scoreProgressionBuffsOnlySkillDamageAndCapsAtTwentyFivePercent() {
        assertEquals(1.00, AbilityProgressionManager.rankForScore(0).effectMultiplier(), 0.0001);
        assertEquals(1.03, AbilityProgressionManager.rankForScore(1).effectMultiplier(), 0.0001);
        assertEquals(1.07, AbilityProgressionManager.rankForScore(3).effectMultiplier(), 0.0001);
        assertEquals(1.12, AbilityProgressionManager.rankForScore(5).effectMultiplier(), 0.0001);
        assertEquals(1.18, AbilityProgressionManager.rankForScore(8).effectMultiplier(), 0.0001);
        assertEquals(1.25, AbilityProgressionManager.rankForScore(12).effectMultiplier(), 0.0001);
        assertEquals(1.00, AbilityProgressionManager.rankForScore(12).weaponMultiplier(), 0.0001);
        assertEquals(1.00, AbilityProgressionManager.rankForScore(12).cooldownMultiplier(), 0.0001);
        assertEquals(1.00, AbilityProgressionManager.rankForScore(12).ultimateCooldownMultiplier(), 0.0001);
    }
}
