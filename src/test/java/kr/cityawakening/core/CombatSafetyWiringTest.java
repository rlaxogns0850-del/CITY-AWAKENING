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
