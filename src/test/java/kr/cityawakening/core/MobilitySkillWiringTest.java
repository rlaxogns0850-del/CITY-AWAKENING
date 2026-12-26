package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MobilitySkillWiringTest {
    private String source(String name) throws IOException {
        return Files.readString(Path.of("src/main/java/kr/cityawakening/core/" + name + ".java"));
    }

    @Test
    void mobilityItemIsPartOfTheMatchLoadoutAndHasItsOwnPersistentTag() throws IOException {
        String ability = source("AbilityManager");
        assertTrue(ability.contains("new NamespacedKey(plugin, \"city_mobility\")"));
        assertTrue(ability.contains("private ItemStack createMobilityItem()"));
        assertTrue(ability.contains("meta.getPersistentDataContainer().set(mobilityKey, PersistentDataType.BYTE, (byte) 1)"));
        assertTrue(ability.contains("player.getInventory().addItem(createMobilityItem())"));
        assertTrue(ability.contains("data.has(mobilityKey, PersistentDataType.BYTE)"));
    }

    @Test
    void rightClickAndSneakRightClickSelectDifferentMovementProfiles() throws IOException {
        String ability = source("AbilityManager");
        assertTrue(ability.contains("MobilitySkillPolicy.Mode.SPRINT"));
        assertTrue(ability.contains("MobilitySkillPolicy.Mode.DASH"));
        assertFalse(ability.contains("MobilitySkillPolicy.Mode.LEAP"), "Default mobility must not use the old leap profile.");
        assertTrue(ability.contains("전방 돌진!"));
        assertFalse(ability.contains("질풍 도약!"),"Normal mobility must be presented as a forward dash, not a jump.");
        assertTrue(ability.contains("boolean sprint = player.isSneaking();"));
        assertTrue(ability.contains("if (!player.isOnGround())"));
        assertTrue(ability.indexOf("if (readyAt > now)") < ability.indexOf("if (!player.isOnGround())"),
            "Cooldown feedback must be checked before the landing-state gate.");
        assertTrue(ability.contains("mobilityCooldowns.put(player.getUniqueId(), now + MOBILITY_COOLDOWN_MILLIS)"));
        assertTrue(ability.contains("private static final long MOBILITY_COOLDOWN_MILLIS = 16_000L"));
    }

    @Test
    void mobilityItemAndCooldownAreRemovedWhenTheMatchEndsOrPlayerLeaves() throws IOException {
        String ability = source("AbilityManager");
        assertTrue(ability.contains("data.has(mobilityKey, PersistentDataType.BYTE))"));
        assertTrue(ability.contains("mobilityCooldowns.remove(id)"));
        assertTrue(ability.contains("mobilityCooldowns.clear()"));
    }

    @Test
    void sidebarAndActionbarBothDisplayMobilityCooldown() throws IOException {
        String match = source("MatchManager");
        assertTrue(match.contains("mobilityCooldownRemainingSeconds(id)"));
        assertTrue(match.contains("기동: "));
        assertTrue(match.contains("↗ 기동 "));
    }
}
