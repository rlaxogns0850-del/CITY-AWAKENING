package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UniqueAbilityOffenseCoverageTest {
    private static final Set<String> EXPECTED = Set.of(
        "atlas", "selene", "ares", "athena", "hermes", "artemis", "demeter", "zephyr",
        "persephone", "freya", "odin", "nyx", "loki", "tsukuyomi", "anubis", "isis",
        "horus", "osiris", "izanagi", "vayu", "ganesha", "pegasus", "titan", "oracle", "fenice"
    );

    @Test
    void everySupportOrMobilityAbilityHasAnOffensiveActiveTechnique() throws IOException {
        assertEquals(EXPECTED, UniqueAbilityEngine.supportOffenseIds());
        String engine = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));
        int castStart = engine.indexOf("public void cast(");
        int passiveStart = engine.indexOf("public void tickPassive(");
        assertTrue(castStart >= 0 && passiveStart > castStart);
        String active = engine.substring(castStart, passiveStart);
        for (String id : EXPECTED) {
            int start = active.indexOf("case \"" + id + "\" ->");
            assertTrue(start >= 0, "Missing offensive ability case: " + id);
            int end = active.indexOf("\n            case \"", start + 1);
            if (end < 0) end = active.indexOf("\n            default ->", start);
            String body = active.substring(start, end < 0 ? active.length() : end);
            assertTrue(body.contains("projectile(") || body.contains("line(") || body.contains("pulse("),
                id + " must deal damage with a real projectile, directional strike or area impact.");
            assertFalse(UniqueAbilityEngine.activeDescription(id).isBlank());
            assertFalse(UniqueAbilityEngine.ultimateDescription(id).isBlank());
        }
    }

    @Test
    void projectileHasBlockCollisionEnemyFilteringDamageAndImpactVisuals() throws IOException {
        String engine = Files.readString(Path.of(
            "src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));
        assertTrue(engine.contains("private void projectile("));
        assertTrue(engine.contains("position.getBlock().isPassable()"));
        assertTrue(engine.contains("List<LivingEntity> candidates = enemies(source"));
        assertTrue(engine.contains("plugin.getPveExpeditionManager().isOwnedMob(target)"));
        assertTrue(engine.contains("target.damage(scaledDamage, source);"));
        assertTrue(engine.contains("impactVisual(position.clone(), impact, trail);"));
    }
}
