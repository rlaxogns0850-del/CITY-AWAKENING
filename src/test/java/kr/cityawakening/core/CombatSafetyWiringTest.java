package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CombatSafetyWiringTest {
    @Test
    void abilityEffectsAreRestrictedToCurrentMatchParticipants() throws IOException {
        String ability = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));
        String unique = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));

        assertTrue(ability.contains("!match.isParticipant(player.getUniqueId())"),
            "Base direct damage must ignore spectators and nonparticipants");
        assertTrue(ability.contains("!match.isParticipant(target.getUniqueId())"),
            "Base debuffs/reveals must ignore spectators and nonparticipants");
        assertTrue(unique.contains("!plugin.getMatchManager().isParticipant(player.getUniqueId())"),
            "Unique PvP effects must only affect current match opponents");
        assertTrue(unique.contains("plugin.getPveExpeditionManager().isOwnedMob(target)"),
            "Unique PvE effects may only target enemies tagged to the active expedition");
    }

    @Test
    void cooperativePartyMembersAreAlliesForMeleeAndAbilityDamage() throws IOException {
        String listener = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchListener.java"));
        String ability = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));
        String unique = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));

        assertTrue(listener.contains("match.getMode() == GameModeType.PVE"),
            "PvE party members must be protected from player damage");
        assertTrue(listener.contains("priority = EventPriority.HIGHEST, ignoreCancelled = false"),
            "Friendly-fire protection must still run when a protection plugin cancelled the interaction");
        String downed = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/DownedManager.java"));
        assertTrue(downed.contains("plugin.getTeamManager().isSameTeam(attacker.getUniqueId(), player.getUniqueId())"),
            "A teammate hit must not trigger the downed state before the global damage guard runs");
        assertTrue(ability.contains("if (match.getMode() == GameModeType.PVE) return false;"),
            "Base abilities must not treat PvE party members as enemy targets");
        assertTrue(unique.contains("plugin.getMatchManager().getMode() == GameModeType.PVE"),
            "Unique abilities must distinguish PvE allies from PvP enemies");
    }

    @Test
    void experienceBarIsClearedForMatchHudAndRestoredFromSnapshot() throws IOException {
        String match = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchManager.java"));
        String snapshot = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchPlayerSnapshot.java"));
        assertTrue(match.contains("player.setExp(0.0f)"));
        assertTrue(match.contains("player.setLevel(0)"));
        assertTrue(match.contains("player.setTotalExperience(0)"));
        assertTrue(snapshot.contains("player.setExp(exp)"));
        assertTrue(snapshot.contains("player.setLevel(level)"));
    }

    @Test
    void healingSuppliesHandleCancelledInteractionsAndEitherHand() throws IOException {
        String supply = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CombatSupplyManager.java"));
        assertTrue(supply.contains("priority = EventPriority.HIGHEST, ignoreCancelled = false"));
        assertTrue(supply.contains("EquipmentSlot.OFF_HAND"));
        assertTrue(supply.contains("event.setUseItemInHand(Event.Result.DENY)"));
        assertTrue(supply.contains("consumeOne(player, hand, held)"));
    }

    @Test
    void downedPlayersCannotUseAbilitiesOrAttack() throws IOException {
        String ability = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));
        String listener = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/MatchListener.java"));

        assertTrue(ability.contains("쓰러진 상태에서는 능력을 사용할 수 없습니다."),
            "Ability use must be blocked while downed");
        assertTrue(ability.contains("plugin.getDownedManager().isDowned(player.getUniqueId())"),
            "Passive effects must pause while downed");
        assertTrue(listener.contains("isDowned(attacker.getUniqueId())"),
            "Melee/projectile attacks from downed players must be cancelled");
    }
}
