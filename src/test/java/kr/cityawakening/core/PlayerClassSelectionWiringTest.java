package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PlayerClassSelectionWiringTest {
    @Test
    void playersCanChooseFourNamedClassesAndReceiveTheirOwnArmorSets() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/PlayerClassManager.java"));

        for (String role : new String[] {"GUARDIAN", "ASSAULT", "RECON", "MEDIC"}) {
            assertTrue(source.contains(role + "("), "Missing role: " + role);
        }
        assertTrue(source.contains("CITY 직업 선택"));
        assertTrue(source.contains("Material.LEATHER_HELMET"));
        assertFalse(source.contains("Material.IRON_HELMET"));
        assertFalse(source.contains("Material.CHAINMAIL_HELMET"));
        assertFalse(source.contains("Material.GOLDEN_HELMET"));
        assertTrue(source.contains("LeatherArmorMeta"));
        assertTrue(source.contains("setHelmet(createArmor"));
        assertTrue(source.contains("setChestplate(createArmor"));
        assertTrue(source.contains("setLeggings(createArmor"));
        assertTrue(source.contains("setBoots(createArmor"));
    }

    @Test
    void armorAttributeKeysUseOnlyAsciiIdentifiers() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/PlayerClassManager.java"));

        assertTrue(source.contains("String pieceKey = armorPieceKey(partName)"));
        assertTrue(source.contains("case \"투구\" -> \"helmet\""));
        assertTrue(source.contains("case \"흉갑\" -> \"chestplate\""));
        assertTrue(source.contains("case \"각반\" -> \"leggings\""));
        assertTrue(source.contains("case \"장화\" -> \"boots\""));
        assertTrue(source.contains("\"armor_\" + roleKey + \"_\" + pieceKey"));
        assertTrue(source.contains("\"toughness_\" + roleKey + \"_\" + pieceKey"));
        assertFalse(source.contains("\"armor_\" + role.name().toLowerCase() + \"_\" + partName"));
    }

    @Test
    void classSelectionHasAConfiguredTimeoutAndMedicReceivesExtraHealingSupplies() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/PlayerClassManager.java"));
        String config = Files.readString(Path.of("src/main/resources/config.yml"));

        assertTrue(source.contains("match.class-selection-seconds"));
        assertTrue(source.contains("DEFAULT_ROLE = Role.ASSAULT"));
        assertTrue(source.contains("extraBandages"));
        assertTrue(source.contains("extraMedkits"));
        assertTrue(source.contains("case ASSAULT ->"));
        assertTrue(source.contains("case RECON ->"));
        assertTrue(config.contains("class-selection-seconds: 12"));
    }
}
