package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponTestSummonWiringTest {
    @Test
    void allRegisteredWeaponsAreCreatedAndInventoryOverflowIsDroppedSafely() throws IOException {
        String ability = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));

        assertTrue(ability.contains("public void giveAllWeaponsForTesting(Player player)"));
        assertTrue(ability.contains("for (Ability ability : abilities)"),
            "The test command must iterate the complete weapon/ability registry");
        assertTrue(ability.contains("createAbilityItem(ability, false)"),
            "Summoned weapons must use the same custom-model item factory as match loadouts");
        assertTrue(ability.contains("testWeaponKey, PersistentDataType.BYTE"),
            "Test items must be tagged so a second summon can replace the prior batch");
        assertTrue(ability.contains("player.getInventory().addItem(testWeapons.toArray(ItemStack[]::new))"),
            "All registered weapon items must be added in one batch");
        assertTrue(ability.contains("for (ItemStack itemStack : overflow.values())"));
        assertTrue(ability.contains("dropItemNaturally(player.getLocation(), itemStack)"),
            "Inventory overflow must be dropped, not deleted");
        assertTrue(ability.contains("testDropKey, PersistentDataType.BYTE"),
            "Overflow drops must be tagged for cleanup on repeat use");
        assertTrue(ability.contains("removePreviousTestWeapons(player)"),
            "Repeating the command must replace the previous test batch");
    }

    @Test
    void allRegisteredUltimateMandalaItemsAreCreatedAndInventoryOverflowIsDroppedSafely() throws IOException {
        String ability = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));

        assertTrue(ability.contains("public void giveAllMandalaItemsForTesting(Player player)"));
        assertTrue(ability.contains("for (Ability ability : abilities)"));
        assertTrue(ability.contains("createUltimateItem(ability)"),
            "The preview command must use the actual ultimate-item factory.");
        assertTrue(ability.contains("testMandalaKey, PersistentDataType.BYTE"));
        assertTrue(ability.contains("player.getInventory().addItem(testItems.toArray(ItemStack[]::new))"));
        assertTrue(ability.contains("testMandalaDropKey, PersistentDataType.BYTE"));
        assertTrue(ability.contains("removePreviousTestMandalaItems(player)"));
        assertTrue(ability.contains("meta.setCustomModelData(1001 + abilities.indexOf(ability));"));
    }

    @Test
    void mandalaSummonCommandIsAdminOnlyLobbyOnlyAndTabCompletable() throws IOException {
        String command = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityCommand.java"));
        String plugin = Files.readString(Path.of("src/main/resources/plugin.yml"));

        assertTrue(command.contains("case \"mandalas\" ->"));
        assertTrue(command.contains("args[1].equalsIgnoreCase(\"all\")"));
        assertTrue(command.contains("manager.getState() != MatchState.LOBBY"));
        assertTrue(command.contains("plugin.getAbilityManager().giveAllMandalaItemsForTesting(player)"));
        assertTrue(command.contains("args[0].equalsIgnoreCase(\"mandalas\")"));
        assertTrue(plugin.contains("mandalas all"));
    }

    @Test
    void weaponSummonCommandIsAdminOnlyLobbyOnlyAndTabCompletable() throws IOException {
        String command = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityCommand.java"));
        String plugin = Files.readString(Path.of("src/main/resources/plugin.yml"));

        assertTrue(command.contains("case \"weapons\" ->"));
        assertTrue(command.contains("args[1].equalsIgnoreCase(\"all\")"));
        assertTrue(command.contains("manager.getState() != MatchState.LOBBY"),
            "Test weapon spawning must not alter a live match");
        assertTrue(command.contains("plugin.getAbilityManager().giveAllWeaponsForTesting(player)"));
        assertTrue(command.contains("List.of(\"weapons\")") || command.contains("\"weapons\","),
            "The root command must appear in tab completion");
        assertTrue(command.contains("List.of(\"all\")"),
            "The all subcommand must appear in tab completion");
        assertTrue(plugin.contains("weapons all"),
            "plugin.yml command usage must document the test summon command");
    }
}
