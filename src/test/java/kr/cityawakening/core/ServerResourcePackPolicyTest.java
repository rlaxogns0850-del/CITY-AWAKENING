package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ServerResourcePackPolicyTest {
    @Test
    void customWeaponArmorAndHudPackIsRequiredByDefault() throws IOException {
        String properties = Files.readString(Path.of("server/server.properties"));
        String guide = Files.readString(Path.of("server/README-FIRST.txt"));
        String packMeta = Files.readString(Path.of("resourcepack/pack.mcmeta"));
        assertTrue(properties.lines().anyMatch(line -> line.equals("require-resource-pack=true")));
        assertTrue(guide.contains("리소스팩을 필수로 사용"));
        assertTrue(packMeta.contains("CITY: AWAKENING v0.13.4"));
        assertTrue(packMeta.contains("\\\"pack_format\\\": 34"), "Resource pack format must match Minecraft 1.21.1.");
    }
}
