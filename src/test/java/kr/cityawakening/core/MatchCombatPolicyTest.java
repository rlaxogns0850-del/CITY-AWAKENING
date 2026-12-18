package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchCombatPolicyTest {
    @Test
    void allowsOnlyLiveEnemyParticipantsToDamageOneAnother() {
        assertTrue(MatchCombatPolicy.canDamage(true, true, true,
            false, false, false, false));
    }

    @Test
    void deniesDamageOutsideAnActiveMatch() {
        assertFalse(MatchCombatPolicy.canDamage(false, true, true,
            false, false, false, false));
    }

    @Test
    void deniesSpectatorsAndExternalVisitorsOnEitherSide() {
        assertFalse(MatchCombatPolicy.canDamage(true, false, true,
            false, false, false, false));
        assertFalse(MatchCombatPolicy.canDamage(true, true, false,
            false, false, false, false));
    }

    @Test
    void deniesFriendlyFireAndSelfDamage() {
        assertFalse(MatchCombatPolicy.canDamage(true, true, true,
            true, false, false, false));
        assertFalse(MatchCombatPolicy.canDamage(true, true, true,
            false, false, false, true));
    }

    @Test
    void deniesBothDownedAttackersAndDownedVictims() {
        assertFalse(MatchCombatPolicy.canDamage(true, true, true,
            false, true, false, false));
        assertFalse(MatchCombatPolicy.canDamage(true, true, true,
            false, false, true, false));
    }
}
