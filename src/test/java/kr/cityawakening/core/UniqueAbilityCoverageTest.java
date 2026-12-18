package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class UniqueAbilityCoverageTest {
    private static Set<String> findIds(String source, Pattern pattern) {
        Matcher matcher = pattern.matcher(source);
        Set<String> ids = new LinkedHashSet<>();
        while (matcher.find()) ids.add(matcher.group(1));
        return ids;
    }

    @Test
    void everyRegisteredAbilityHasUniqueActiveUltimateAndPassiveCases() throws IOException {
        String registry = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));
        String engine = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));

        Pattern registryPattern = Pattern.compile(
            "\\{\"([a-z0-9_]+)\",\"[^\"]+\",\"[^\"]+\",\\s*\"[A-Z0-9_]+\",\"[A-Z]+\",\"[0-9]+\"\\}");
        Pattern casePattern = Pattern.compile("case \"([a-z0-9_]+)\" ->");

        int activeStart = engine.indexOf("public void cast(");
        int passiveStart = engine.indexOf("public void tickPassive(");
        int helpersStart = engine.indexOf("private PotionEffect effect(");
        assertTrue(activeStart >= 0 && passiveStart > activeStart && helpersStart > passiveStart,
            "Unique ability engine sections must remain present");

        Set<String> registered = findIds(registry, registryPattern);
        Set<String> activeAndUltimate = findIds(engine.substring(activeStart, passiveStart), casePattern);
        Set<String> passives = findIds(engine.substring(passiveStart, helpersStart), casePattern);

        assertEquals(50, registered.size(), "The ability registry must contain exactly 50 entries");
        assertEquals(50, activeAndUltimate.size(), "All 50 abilities need independent active/ultimate logic");
        assertEquals(50, passives.size(), "All 50 abilities need an individual passive case");
        assertEquals(registered, activeAndUltimate,
            "Every registered ability must have an active and ultimate behavior");
        assertEquals(registered, passives,
            "Every registered ability must have a passive behavior");
    }
}
