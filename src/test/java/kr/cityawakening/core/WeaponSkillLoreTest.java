package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class WeaponSkillLoreTest {
    @Test
    void allFiftyWeaponsHaveIndividualActiveAndUltimateDescriptions() {
        assertEquals(50, UniqueAbilityEngine.descriptionIds().size());
        assertEquals(UniqueAbilityEngine.supportedIds(), UniqueAbilityEngine.descriptionIds());
        for (String id : UniqueAbilityEngine.supportedIds()) {
            assertFalse(UniqueAbilityEngine.activeDescription(id).isBlank(), id);
            assertFalse(UniqueAbilityEngine.ultimateDescription(id).isBlank(), id);
        }
    }

    @Test
    void weaponAndUltimateItemsShowTheirSkillDescriptions() throws IOException {
        String source = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));
        assertTrue(source.contains("UniqueAbilityEngine.activeDescription(ability.id)"));
        assertTrue(source.contains("UniqueAbilityEngine.ultimateDescription(ability.id)"));
        assertTrue(source.contains("액티브 (우클릭)"));
        assertTrue(source.contains("궁극기 효과"));
    }
}
