package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AbilityProgressionManagerTest {
    @Test void everyWeaponIdIsCovered() {
        assertEquals(50, AbilityProgressionManager.rosterIds().size());
    }

    @Test void awakeningThresholdsAreExact() {
        assertEquals(AbilityProgressionManager.Rank.DORMANT, AbilityProgressionManager.rankForScore(0));
        assertEquals(AbilityProgressionManager.Rank.DORMANT, AbilityProgressionManager.rankForScore(2));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_I, AbilityProgressionManager.rankForScore(3));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_I, AbilityProgressionManager.rankForScore(5));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_II, AbilityProgressionManager.rankForScore(6));
        assertEquals(AbilityProgressionManager.Rank.AWAKENED_II, AbilityProgressionManager.rankForScore(9));
        assertEquals(AbilityProgressionManager.Rank.TRANSCENDENT, AbilityProgressionManager.rankForScore(10));
        assertEquals(AbilityProgressionManager.Rank.TRANSCENDENT, AbilityProgressionManager.rankForScore(100));
    }

    @Test void finalRankHasBoundedAndSeparateCooldownBonuses() {
        var rank = AbilityProgressionManager.rankForScore(10);
        assertEquals(1.24, rank.weaponMultiplier(), 0.0001);
        assertEquals(1.24, rank.effectMultiplier(), 0.0001);
        assertEquals(0.88, rank.cooldownMultiplier(), 0.0001);
        assertEquals(0.90, rank.ultimateCooldownMultiplier(), 0.0001);
    }
}
