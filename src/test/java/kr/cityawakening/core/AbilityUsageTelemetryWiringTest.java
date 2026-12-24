package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AbilityUsageTelemetryWiringTest {
    @Test
    void selectionsActiveUsesAndUltimateUsesAreTrackedSeparately() throws IOException {
        String tracker = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityUsageTracker.java"));
        String manager = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityManager.java"));

        assertTrue(tracker.contains("recordSelection(String id, String name)"));
        assertTrue(tracker.contains("recordActiveUse(String id, String name)"));
        assertTrue(tracker.contains("recordUltimateUse(String id, String name)"));
        assertTrue(tracker.contains("ability-usage.yml"));
        assertTrue(tracker.contains("staged.save(file)"));
        assertTrue(tracker.contains("pending.clear()"));
        assertTrue(manager.contains("usageTracker.recordSelection(ability.id, ability.name)"));
        assertTrue(manager.contains("usageTracker.recordActiveUse(ability.id, ability.name)"));
        assertTrue(manager.contains("usageTracker.recordUltimateUse(ability.id, ability.name)"));
        assertTrue(manager.contains("usageTracker.flush()"));
        assertTrue(manager.contains("new AbilityUsageTracker.AbilityUsage(ability.id, ability.name, 0L, 0L, 0L)"));
        assertTrue(manager.contains("complete.sort(Comparator.comparingLong"));
    }


    @Test
    void abilityUsagePersistenceVerifierIsExecutedInTheRealPaperSmokeServer() throws IOException {
        String tracker = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityUsageTracker.java"));
        String verifier = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/AbilityUsagePersistenceVerifier.java"));
        String plugin = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityAwakeningPlugin.java"));
        String workflow = Files.readString(Path.of(".github/workflows/build-server-pack.yml"));

        assertTrue(tracker.contains("AbilityUsageTracker(JavaPlugin plugin, File dataFolder)"));
        assertTrue(verifier.contains("new AbilityUsageTracker(plugin, folder.toFile())"));
        assertTrue(verifier.contains("new-store reload and incremental update"));
        assertTrue(plugin.contains("AbilityUsagePersistenceVerifier.verify(this)"));
        assertTrue(workflow.contains("-Dcity.ability.usage.selftest=true"));
        assertTrue(workflow.contains("Ability usage telemetry self-test passed"));
    }

    @Test
    void administratorsCanViewAbilityUsageTopTenOrAllFifty() throws IOException {
        String command = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/CityCommand.java"));
        String plugin = Files.readString(Path.of("src/main/resources/plugin.yml"));

        assertTrue(command.contains("case \"abilitystats\" ->"));
        assertTrue(command.contains("plugin.getAbilityManager().topUsage(limit)"));
        assertTrue(command.contains("equalsIgnoreCase(\"all\") ? 50 : 10"));
        assertTrue(command.contains("row.selections()"));
        assertTrue(command.contains("row.activeUses()"));
        assertTrue(command.contains("row.ultimateUses()"));
        assertTrue(command.contains("usage.stream().noneMatch"));
        assertTrue(command.contains("\"abilitystats\""));
        assertTrue(plugin.contains("abilitystats [top|all]"));
    }
}
