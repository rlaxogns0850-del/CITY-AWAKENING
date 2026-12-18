package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CombatLedgerTest {
    @Test
    void awardsAssistOnlyToMeaningfulRecentContributors() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID killer = UUID.randomUUID();
        UUID assistant = UUID.randomUUID();
        UUID tinyHit = UUID.randomUUID();
        ledger.record(victim, assistant, 8.0, 10_000L);
        ledger.record(victim, tinyHit, 1.0, 10_100L);
        ledger.record(victim, killer, 11.0, 10_200L);
        var result = ledger.resolve(victim, killer, 10_300L, 30_000L, 4.0);
        assertEquals(killer, result.killer());
        assertEquals(java.util.List.of(assistant), result.assists());
        assertEquals(20.0, result.recentDamage().values().stream().mapToDouble(Double::doubleValue).sum(), 0.0001);
    }

    @Test
    void fallsBackToLatestRecentAttackerWhenDeathHasNoKiller() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID last = UUID.randomUUID();
        ledger.record(victim, first, 7.0, 1_000L);
        ledger.record(victim, last, 9.0, 2_000L);
        var result = ledger.resolve(victim, null, 2_100L, 30_000L, 4.0);
        assertEquals(last, result.killer());
        assertEquals(java.util.List.of(first), result.assists());
    }

    @Test
    void ignoresExpiredDamageAndSelfDamage() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        ledger.record(victim, victim, 99.0, 1_000L);
        ledger.record(victim, attacker, 10.0, 1_000L);
        var result = ledger.resolve(victim, null, 40_000L, 30_000L, 4.0);
        assertNull(result.killer());
        assertTrue(result.assists().isEmpty());
        assertTrue(result.recentDamage().isEmpty());
    }

    @Test
    void countsOnlyTheActualRollingWindowNotOldDamageFromSameAttacker() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID killer = UUID.randomUUID();
        UUID assistant = UUID.randomUUID();
        ledger.record(victim, assistant, 20.0, 1_000L);
        ledger.record(victim, assistant, 1.0, 40_000L);
        ledger.record(victim, killer, 9.0, 40_100L);
        var result = ledger.resolve(victim, killer, 40_200L, 30_000L, 4.0);
        assertFalse(result.assists().contains(assistant));
        assertEquals(1.0, result.recentDamage().get(assistant), 0.0001);
    }

    @Test
    void clearVictimRemovesDamageBeforeTheNextFight() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID oldAttacker = UUID.randomUUID();
        UUID newAttacker = UUID.randomUUID();
        ledger.record(victim, oldAttacker, 15.0, 1_000L);
        ledger.clearVictim(victim);
        ledger.record(victim, newAttacker, 6.0, 2_000L);

        var result = ledger.resolve(victim, null, 2_100L, 35_000L, 4.0);
        assertEquals(newAttacker, result.killer());
        assertTrue(result.assists().isEmpty());
        assertEquals(6.0, result.recentDamage().get(newAttacker), 0.0001);
    }

    @Test
    void attributesDamageWithinTheExtendedDownTimerWindow() {
        CombatLedger ledger = new CombatLedger();
        UUID victim = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        ledger.record(victim, attacker, 5.0, 1_000L);
        var result = ledger.resolve(victim, null, 35_500L, 35_000L, 4.0);
        assertEquals(attacker, result.killer());
    }

}
