package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProtocolSmokeDraftTitleTest {
    @Test
    void protocolSmokeClientIgnoresClassSelectionAndOnlyClicksAbilityDraft() throws IOException {
        String source = Files.readString(Path.of("tools/protocol-smoke.js"));
        assertTrue(source.contains("packet.windowTitle ?? packet.title ?? packet.window_title"));
        assertTrue(source.contains("windowTitle.includes('CITY 능력 드래프트')"));
        assertTrue(source.contains("draftWindowId = packet.windowId"));
    }
}
