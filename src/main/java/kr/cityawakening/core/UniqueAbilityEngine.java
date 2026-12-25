package kr.cityawakening.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

/**
 * Ability-specific layer. Every registered ability has a bespoke active and
 * ultimate signature in addition to its base archetype and passive.
 */
public final class UniqueAbilityEngine {
    private static final Set<String> SUPPORTED_IDS = Set.of(
        "aether","atlas","helios","selene","nyx","zephyr","gaia","poseidon","ares","athena",
        "hermes","artemis","hephaestus","demeter","dionysus","hades","persephone","thor","freya","odin",
        "loki","fenrir","jormungandr","valkyrie","ra","anubis","isis","horus","set","osiris",
        "amaterasu","susanoo","tsukuyomi","izanagi","izanami","indra","agni","varuna","vayu","kali",
        "shiva","ganesha","fenice","griffin","kraken","chimera","cerberus","pegasus","titan","oracle"
    );
    private static final Set<String> SUPPORT_OFFENSE_IDS = Set.of(
        "atlas", "selene", "ares", "athena", "hermes", "artemis", "demeter", "zephyr",
        "persephone", "freya", "odin", "nyx", "loki", "tsukuyomi", "anubis", "isis",
        "horus", "osiris", "izanagi", "vayu", "ganesha", "pegasus", "titan", "oracle", "fenice"
    );

    private record TechniqueText(String active, String ultimate) { }

    private static final Map<String, TechniqueText> TECHNIQUE_TEXT = Map.ofEntries(
        Map.entry("aether", new TechniqueText("전방 창격으로 적을 밀쳐냅니다.", "강화 창격과 충격파로 적을 공중에 띄웁니다.")),
        Map.entry("atlas", new TechniqueText("거신의 진동파를 지면에 내려 주변 적을 밀쳐내며 피해를 줍니다.", "대지의 방벽을 폭발시켜 넓은 충격파와 큰 피해를 줍니다.")),
        Map.entry("helios", new TechniqueText("주변 적을 불태우고 실명시킵니다.", "더 넓은 화염으로 큰 피해와 실명을 줍니다.")),
        Map.entry("selene", new TechniqueText("달빛 파편을 관통 사격하고 적의 위치를 드러내 둔화합니다.", "월식의 관통 화살을 발사해 더 강한 피해와 추적 표식을 남깁니다.")),
        Map.entry("nyx", new TechniqueText("암야의 단검 파편을 쏘고 투명화해 그림자 속으로 후퇴합니다.", "그림자 단검을 연속 발사한 뒤 기습과 암흑 연막을 펼칩니다.")),
        Map.entry("zephyr", new TechniqueText("질풍의 이중 검기가 전방을 가르며 적을 밀쳐냅니다.", "폭풍처럼 돌진해 교차하는 검기를 날리고 강화된 속도를 얻습니다.")),
        Map.entry("gaia", new TechniqueText("대지 충격파로 적을 밀치고 둔화합니다.", "넓은 대지 충격파로 강한 피해를 줍니다.")),
        Map.entry("poseidon", new TechniqueText("주변 적을 끌어당기고 둔화합니다.", "더 넓은 해일로 먼 적까지 끌어당깁니다.")),
        Map.entry("ares", new TechniqueText("전방에 전쟁의 검기를 날려 적을 베고 전투 능력을 끌어올립니다.", "연속 검기와 전투 강화를 함께 일으켜 전방의 적을 제압합니다.")),
        Map.entry("athena", new TechniqueText("현자의 방패를 투척해 적을 타격하고 자신과 아군을 보호합니다.", "방패의 귀환 충격파로 적을 공격하며 광역 보호막과 치유를 펼칩니다.")),
        Map.entry("hermes", new TechniqueText("초고속 돌진과 함께 전방을 가르는 연속 검격을 가합니다.", "빛처럼 돌진하며 긴 검격을 날려 전방의 적을 관통합니다.")),
        Map.entry("artemis", new TechniqueText("달빛 화살을 발사해 적을 관통하고 약화 표식을 남깁니다.", "강화된 사냥 화살로 먼 적을 관통하고 추적·약화합니다.")),
        Map.entry("hephaestus", new TechniqueText("주변을 불태우고 화염 저항을 얻습니다.", "강한 화염과 약화 효과를 넓게 퍼뜨립니다.")),
        Map.entry("demeter", new TechniqueText("생명의 씨앗을 발사해 적을 공격하고 자신과 아군을 회복합니다.", "거대한 가시 씨앗을 쏘아 피해를 주고 아군을 크게 회복합니다.")),
        Map.entry("dionysus", new TechniqueText("혼란의 파동으로 주변 적을 약화합니다.", "넓은 파동으로 적을 더 오래 약화합니다.")),
        Map.entry("hades", new TechniqueText("주변 적의 생명력을 흡수하고 위더를 겁니다.", "더 넓은 범위에서 생명력을 강하게 흡수합니다.")),
        Map.entry("persephone", new TechniqueText("장미 가시를 발사해 적을 중독시키고 아군을 치유합니다.", "지하의 장미 폭발로 적을 공격하고 강화 치유와 재생을 부여합니다.")),
        Map.entry("thor", new TechniqueText("번개로 적을 타격하고 약화합니다.", "더 넓은 범위에 강력한 번개를 내립니다.")),
        Map.entry("freya", new TechniqueText("마력 깃털을 쏘아 적을 꿰뚫고 공중 기동과 재생을 얻습니다.", "여신의 깃털 폭풍을 날려 적을 공격하고 강화 회복을 얻습니다.")),
        Map.entry("odin", new TechniqueText("룬 창을 투척해 적을 공격하고 주변의 적을 드러냅니다.", "현자의 룬 창을 강화해 관통 피해와 광역 약화 표식을 남깁니다.")),
        Map.entry("loki", new TechniqueText("환영 단검을 던진 뒤 투명화하고 기습적으로 돌진합니다.", "기만의 환영탄을 발사하고 투명 기습 후 실명 연막을 퍼뜨립니다.")),
        Map.entry("fenrir", new TechniqueText("도약하며 전방을 할퀴고 독을 겁니다.", "강화 도약과 긴 직선 공격으로 적을 중독시킵니다.")),
        Map.entry("jormungandr", new TechniqueText("적을 끌어당기고 독을 겁니다.", "더 넓은 범위의 적을 끌어당기고 중독시킵니다.")),
        Map.entry("valkyrie", new TechniqueText("보호막을 두르고 돌진하며 전방을 공격합니다.", "강화 방어와 강력한 돌격 공격을 연계합니다.")),
        Map.entry("ra", new TechniqueText("태양 화염으로 적을 태우고 실명시킵니다.", "더 넓은 태양 화염으로 강하게 제압합니다.")),
        Map.entry("anubis", new TechniqueText("영혼의 심판탄을 발사해 적에게 위더 표식을 남깁니다.", "명계의 심판탄이 폭발해 광역 피해와 강한 위더를 남깁니다.")),
        Map.entry("isis", new TechniqueText("태양의 앙크 광탄으로 적을 타격하고 주변 아군을 회복합니다.", "부활의 빛을 폭발시켜 적을 공격하고 아군을 크게 치유합니다.")),
        Map.entry("horus", new TechniqueText("매의 급강하 검격으로 전방을 공격하고 적의 위치를 드러냅니다.", "하늘에서 급강하해 긴 전방을 베고 넓은 범위의 적을 탐지합니다.")),
        Map.entry("set", new TechniqueText("적을 끌어올려 공중에 띄웁니다.", "더 넓은 범위의 적을 끌어당겨 공중 제어합니다.")),
        Map.entry("osiris", new TechniqueText("미라의 모래 충격파로 적을 공격하며 방어와 재생을 얻습니다.", "왕좌의 모래 폭풍이 광역 피해를 주고 강화 방어·재생을 부여합니다.")),
        Map.entry("amaterasu", new TechniqueText("전방에 화염 검격을 날리고 불태웁니다.", "더 긴 화염 검격으로 넓은 전방을 공격합니다.")),
        Map.entry("susanoo", new TechniqueText("폭풍 충격파로 적을 밀치고 둔화합니다.", "더 넓고 강한 폭풍 충격파를 일으킵니다.")),
        Map.entry("tsukuyomi", new TechniqueText("월영의 초승달 참격으로 전방을 베고 적에게 둔화를 겁니다.", "월식의 달빛 칼날이 넓은 전방을 베고 암흑 파동을 일으킵니다.")),
        Map.entry("izanagi", new TechniqueText("창세의 창격으로 전방을 베고 아군을 치유하며 보호막을 얻습니다.", "창세의 연속 참격과 강화 치유·흡수 보호막을 함께 펼칩니다.")),
        Map.entry("izanami", new TechniqueText("위더 파동으로 주변 적을 약화합니다.", "더 넓고 강한 위더 파동을 방출합니다.")),
        Map.entry("indra", new TechniqueText("번개로 주변 적을 공격합니다.", "더 넓은 범위에 강력한 번개를 내립니다.")),
        Map.entry("agni", new TechniqueText("화염으로 적을 태우고 둔화합니다.", "더 넓은 화염으로 적을 태우고 둔화합니다.")),
        Map.entry("varuna", new TechniqueText("적을 끌어당기고 둔화합니다.", "더 넓은 범위의 적을 강하게 끌어당깁니다.")),
        Map.entry("vayu", new TechniqueText("질풍 돌진과 함께 바람의 칼날을 전방으로 날립니다.", "초고속 돌진 후 넓은 바람 검기를 날리고 공중 기동을 얻습니다.")),
        Map.entry("kali", new TechniqueText("충격파로 적을 약화하고 힘을 얻습니다.", "더 강한 충격파와 강화된 힘을 얻습니다.")),
        Map.entry("shiva", new TechniqueText("보호막과 둔화 충격파를 함께 사용합니다.", "더 강한 보호막과 넓은 충격파를 펼칩니다.")),
        Map.entry("ganesha", new TechniqueText("수호의 상아 충격탄으로 적을 타격하고 아군을 치유합니다.", "장애를 부수는 거대한 상아 파동으로 적을 공격하고 광역 보호합니다.")),
        Map.entry("fenice", new TechniqueText("불사조의 깃불을 발사해 적을 태우고 재생 비행을 시작합니다.", "불사조의 화염 깃털을 날려 적을 공격하고 강화 재생과 비행을 얻습니다.")),
        Map.entry("griffin", new TechniqueText("도약한 뒤 전방을 강하게 공격합니다.", "더 높이 도약하고 긴 전방 공격을 가합니다.")),
        Map.entry("kraken", new TechniqueText("촉수의 힘으로 적을 끌어당기고 둔화합니다.", "더 넓은 범위의 적을 강하게 끌어당깁니다.")),
        Map.entry("chimera", new TechniqueText("화염과 독을 퍼뜨리고 적을 약화합니다.", "넓은 화염·독 공격과 약화 파동을 연계합니다.")),
        Map.entry("cerberus", new TechniqueText("강력한 위더 충격파와 힘 증가를 얻습니다.", "더 큰 피해를 주는 위더 충격파를 펼칩니다.")),
        Map.entry("pegasus", new TechniqueText("비상의 창격으로 전방을 꿰뚫고 공중 기동과 속도를 얻습니다.", "천공 강하로 넓은 전방을 공격하고 강화된 비행 속도를 얻습니다.")),
        Map.entry("titan", new TechniqueText("거신의 발구름으로 주변 적에게 피해와 둔화를 주며 방어합니다.", "대지 분쇄 충격파로 광역 피해를 주고 초강화 방어를 얻습니다.")),
        Map.entry("oracle", new TechniqueText("예지의 별빛 광탄을 발사해 적을 공격하고 위치를 탐지합니다.", "예언의 별 폭우로 적을 연속 타격하고 넓은 약화 표식을 남깁니다."))
    );

    static Set<String> descriptionIds() {
        return TECHNIQUE_TEXT.keySet();
    }

    public static String activeDescription(String id) {
        TechniqueText text = TECHNIQUE_TEXT.get(id);
        return text == null ? "고유 전투 기술을 발동합니다." : text.active();
    }

    public static String ultimateDescription(String id) {
        TechniqueText text = TECHNIQUE_TEXT.get(id);
        return text == null ? "고유 기술의 범위와 위력을 강화합니다." : text.ultimate();
    }

    private final TimedMarkerTracker markerTracker = new TimedMarkerTracker();
    private final Map<java.util.UUID, Boolean> previousGlow = new HashMap<>();
    private final CityAwakeningPlugin plugin;
    private double castScale = 1.0;
    private double passiveScale = 1.0;

    public static Set<String> supportedIds() {
        return SUPPORTED_IDS;
    }

    static Set<String> supportOffenseIds() {
        return SUPPORT_OFFENSE_IDS;
    }

    public void clearPlayer(java.util.UUID id) {
        markerTracker.clear(id);
        Player player = Bukkit.getPlayer(id);
        Boolean wasGlowing = previousGlow.remove(id);
        if (player != null && wasGlowing != null)
            player.setGlowing(wasGlowing || plugin.getDownedManager().isDowned(id));
    }

    public void clearAll() {
        for (Map.Entry<java.util.UUID, Boolean> entry : previousGlow.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) player.setGlowing(Boolean.TRUE.equals(entry.getValue())
                || plugin.getDownedManager().isDowned(entry.getKey()));
        }
        previousGlow.clear();
        markerTracker.clearAll();
    }

    public UniqueAbilityEngine(CityAwakeningPlugin plugin) {
        this.plugin = plugin;
    }

    public void cast(Player player, String id, boolean ultimate) {
        cast(player, id, ultimate, 1.0);
    }

    public void cast(Player player, String id, boolean ultimate, double awakeningScale) {
        castScale = Math.max(1.0, Math.min(1.35, awakeningScale));
        double m = (ultimate ? 1.7 : 1.0) * castScale;
        int ticks = ultimate ? 180 : 80;
        visualizeCast(player, id, ultimate);
        switch (id) {
            case "aether" -> { line(player, ultimate ? 16 : 9, 2.2, 3.0*m, 0.5); if (ultimate) pulse(player, 5, 2*m, 0.3, PotionEffectType.LEVITATION, 30); }
            case "atlas" -> { guard(player, ticks, ultimate ? 3 : 1); pulse(player, ultimate ? 13 : 8, ultimate ? 6.0 : 3.2, ultimate ? 1.3 : 0.8, PotionEffectType.SLOWNESS, ultimate ? 90 : 50); }
            case "helios" -> fire(player, ultimate ? 13 : 7, 2.5*m, ultimate ? 110 : 55, PotionEffectType.BLINDNESS);
            case "selene" -> { projectile(player, ultimate ? 27 : 20, ultimate ? 7.2 : 4.2, 1.35, Particle.END_ROD, Particle.CRIT, PotionEffectType.SLOWNESS, ticks); reveal(player, ultimate ? 48 : 26, ticks + 50, castScale); mark(player, ultimate ? 18 : 10, ticks, PotionEffectType.SLOWNESS); }
            case "nyx" -> { projectile(player, ultimate ? 20 : 15, ultimate ? 6.8 : 3.6, 1.45, Particle.SOUL, Particle.CRIT, PotionEffectType.BLINDNESS, 35); player.addPotionEffect(effect(PotionEffectType.INVISIBILITY, ticks + 30, 0)); player.setVelocity(player.getLocation().getDirection().multiply(ultimate ? 1.8 : -0.8)); if (ultimate) pulse(player, 6, 2*m, 0.15, PotionEffectType.BLINDNESS, 45); }
            case "zephyr" -> { dash(player, ultimate ? 2.8 : 1.7, 0.35); line(player, ultimate ? 16 : 9, 2.4, ultimate ? 6.4 : 3.6, 0.6); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 2 : 1)); }
            case "gaia" -> pulse(player, ultimate ? 12 : 7, 3*m, 0.8, PotionEffectType.SLOWNESS, ultimate ? 100 : 55);
            case "poseidon" -> pull(player, ultimate ? 15 : 9, 2*m, PotionEffectType.SLOWNESS, ultimate ? 110 : 55);
            case "ares" -> { line(player, ultimate ? 15 : 9, 2.6, ultimate ? 6.4 : 3.8, ultimate ? 0.65 : 0.35); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, 0)); if (ultimate) pulse(player, 7, 3*m, 0.7, PotionEffectType.WEAKNESS, 55); }
            case "athena" -> { projectile(player, ultimate ? 22 : 16, ultimate ? 7.0 : 4.0, 1.15, Particle.END_ROD, Particle.CRIT, PotionEffectType.WEAKNESS, 50); guard(player, ticks, ultimate ? 2 : 1); healAllies(player, ultimate ? 12 : 7, ultimate ? 5 : 2); }
            case "hermes" -> { dash(player, ultimate ? 3.2 : 2.0, 0.25); line(player, ultimate ? 14 : 8, 2.0, ultimate ? 6.0 : 3.4, 0.45); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 3 : 1)); }
            case "artemis" -> { projectile(player, ultimate ? 30 : 23, ultimate ? 8.0 : 4.6, 1.5, Particle.CRIT, Particle.END_ROD, PotionEffectType.WEAKNESS, ticks); mark(player, ultimate ? 24 : 14, ticks, PotionEffectType.WEAKNESS); reveal(player, ultimate ? 40 : 22, ticks, castScale); }
            case "hephaestus" -> { fire(player, ultimate ? 13 : 8, 3*m, ticks + 30, PotionEffectType.WEAKNESS); player.addPotionEffect(effect(PotionEffectType.FIRE_RESISTANCE, ticks, 0)); }
            case "demeter" -> { projectile(player, ultimate ? 22 : 16, ultimate ? 6.5 : 3.6, 1.0, Particle.HAPPY_VILLAGER, Particle.CRIT, PotionEffectType.POISON, 50); healAllies(player, ultimate ? 16 : 9, ultimate ? 8 : 4); }
            case "dionysus" -> pulse(player, ultimate ? 11 : 6, 1.2*m, 0.15, PotionEffectType.WEAKNESS, ultimate ? 100 : 50);
            case "hades" -> drain(player, ultimate ? 13 : 7, 2.5*m);
            case "persephone" -> { projectile(player, ultimate ? 22 : 17, ultimate ? 7.0 : 3.8, 1.0, Particle.HAPPY_VILLAGER, Particle.SOUL, PotionEffectType.POISON, ticks); healAllies(player, ultimate ? 14 : 8, ultimate ? 9 : 4); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks + 30, ultimate ? 1 : 0)); }
            case "thor" -> lightning(player, ultimate ? 18 : 10, 3.5*m);
            case "freya" -> { projectile(player, ultimate ? 24 : 18, ultimate ? 6.8 : 3.8, 1.2, Particle.END_ROD, Particle.CRIT, PotionEffectType.SLOWNESS, 45); leap(player, ultimate ? 1.6 : 0.9); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 30, 0)); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); }
            case "odin" -> { projectile(player, ultimate ? 29 : 22, ultimate ? 7.4 : 4.1, 1.25, Particle.ENCHANT, Particle.ELECTRIC_SPARK, PotionEffectType.WEAKNESS, ticks); reveal(player, ultimate ? 55 : 30, ticks + 60, castScale); player.addPotionEffect(effect(PotionEffectType.RESISTANCE, ticks, ultimate ? 1 : 0)); if (ultimate) mark(player, 28, ticks, PotionEffectType.WEAKNESS); }
            case "loki" -> { projectile(player, ultimate ? 22 : 16, ultimate ? 6.8 : 3.6, 1.55, Particle.PORTAL, Particle.CRIT, PotionEffectType.BLINDNESS, 40); player.addPotionEffect(effect(PotionEffectType.INVISIBILITY, ticks + 30, 0)); dash(player, ultimate ? 2.0 : 1.0, 0.2); if (ultimate) pulse(player, 7, 2*m, 0.1, PotionEffectType.BLINDNESS, 60); }
            case "fenrir" -> { leap(player, ultimate ? 1.0 : 0.5); line(player, ultimate ? 13 : 7, 2, 3*m, 0.6); pulse(player, 5, 0, 0, PotionEffectType.POISON, ticks); }
            case "jormungandr" -> pull(player, ultimate ? 18 : 11, 2.3*m, PotionEffectType.POISON, ticks + 50);
            case "valkyrie" -> { guard(player, ticks, ultimate ? 2 : 0); dash(player, ultimate ? 2.9 : 1.7, 0.65); line(player, ultimate ? 15 : 8, 2.5, 3*m, 0.8); }
            case "ra" -> fire(player, ultimate ? 17 : 9, 3*m, ticks + 40, PotionEffectType.BLINDNESS);
            case "anubis" -> { projectile(player, ultimate ? 24 : 18, ultimate ? 7.0 : 3.8, 1.1, Particle.SOUL, Particle.CRIT, PotionEffectType.WITHER, ticks); mark(player, ultimate ? 20 : 11, ticks + 30, PotionEffectType.WITHER); }
            case "isis" -> { projectile(player, ultimate ? 23 : 17, ultimate ? 6.6 : 3.7, 1.2, Particle.HAPPY_VILLAGER, Particle.END_ROD, PotionEffectType.WEAKNESS, 45); healAllies(player, ultimate ? 18 : 10, ultimate ? 10 : 5); }
            case "horus" -> { leap(player, ultimate ? 1.5 : 0.85); line(player, ultimate ? 16 : 9, 2.5, ultimate ? 6.5 : 3.8, 0.7); reveal(player, ultimate ? 38 : 20, ticks + 40, castScale); }
            case "set" -> pull(player, ultimate ? 16 : 8, 1.8*m, PotionEffectType.LEVITATION, 45);
            case "osiris" -> { guard(player, ticks, ultimate ? 3 : 1); pulse(player, ultimate ? 12 : 7, ultimate ? 6.2 : 3.4, ultimate ? 1.2 : 0.7, PotionEffectType.SLOWNESS, ticks); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); }
            case "amaterasu" -> { line(player, ultimate ? 22 : 13, ultimate ? 4 : 2.5, 4*m, 0.25); fire(player, ultimate ? 9 : 5, 0, ticks + 40, null); }
            case "susanoo" -> pulse(player, ultimate ? 15 : 8, 3*m, ultimate ? 1.3 : 0.7, PotionEffectType.SLOWNESS, ticks);
            case "tsukuyomi" -> { line(player, ultimate ? 18 : 11, ultimate ? 3.1 : 2.4, ultimate ? 7.0 : 3.8, 0.25); pulse(player, ultimate ? 13 : 7, ultimate ? 2.0 : 0.8, 0, PotionEffectType.BLINDNESS, ticks + 30); mark(player, 14, ticks, PotionEffectType.SLOWNESS); }
            case "izanagi" -> { line(player, ultimate ? 15 : 9, 2.6, ultimate ? 6.4 : 3.6, 0.5); healAllies(player, ultimate ? 16 : 9, ultimate ? 8 : 4); player.addPotionEffect(effect(PotionEffectType.ABSORPTION, ticks, ultimate ? 1 : 0)); }
            case "izanami" -> pulse(player, ultimate ? 13 : 7, 3*m, 0.2, PotionEffectType.WITHER, ticks + 40);
            case "indra" -> lightning(player, ultimate ? 21 : 12, 4*m);
            case "agni" -> fire(player, ultimate ? 18 : 9, 3*m, ticks + 60, PotionEffectType.SLOWNESS);
            case "varuna" -> pull(player, ultimate ? 19 : 10, 2.2*m, PotionEffectType.SLOWNESS, ticks + 50);
            case "vayu" -> { dash(player, ultimate ? 3.0 : 1.85, 0.4); line(player, ultimate ? 16 : 9, 2.2, ultimate ? 6.0 : 3.4, 0.35); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 3 : 1)); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, 80, 0)); }
            case "kali" -> { pulse(player, ultimate ? 12 : 6, 4*m, 0.9, PotionEffectType.WEAKNESS, ticks); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); }
            case "shiva" -> { guard(player, ticks, ultimate ? 3 : 1); pulse(player, ultimate ? 14 : 7, 3*m, 1.2, PotionEffectType.SLOWNESS, ticks); }
            case "ganesha" -> { projectile(player, ultimate ? 23 : 17, ultimate ? 7.0 : 3.8, 0.95, Particle.CLOUD, Particle.CRIT, PotionEffectType.SLOWNESS, 55); healAllies(player, ultimate ? 15 : 8, ultimate ? 8 : 4); player.addPotionEffect(effect(PotionEffectType.ABSORPTION, ticks, ultimate ? 2 : 0)); }
            case "fenice" -> { projectile(player, ultimate ? 26 : 19, ultimate ? 7.2 : 4.0, 1.25, Particle.FLAME, Particle.SOUL_FIRE_FLAME, PotionEffectType.WEAKNESS, 50); leap(player, ultimate ? 1.8 : 1.0); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 80, 0)); player.addPotionEffect(effect(PotionEffectType.REGENERATION, ticks, 0)); }
            case "griffin" -> { leap(player, ultimate ? 1.1 : 0.6); line(player, ultimate ? 15 : 8, 2.5, 3.2*m, 0.75); }
            case "kraken" -> pull(player, ultimate ? 17 : 9, 1.8*m, PotionEffectType.SLOWNESS, ticks + 70);
            case "chimera" -> { fire(player, ultimate ? 12 : 7, 2.4*m, ticks + 40, PotionEffectType.POISON); pulse(player, 8, ultimate ? 2*m : 0, 0.3, PotionEffectType.WEAKNESS, ticks); }
            case "cerberus" -> { pulse(player, ultimate ? 14 : 8, 4.5*m, 1.0, PotionEffectType.WITHER, ticks); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 0)); }
            case "pegasus" -> { leap(player, ultimate ? 1.9 : 1.1); line(player, ultimate ? 15 : 9, 2.2, ultimate ? 6.2 : 3.5, 0.65); player.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, ticks + 100, 0)); player.addPotionEffect(effect(PotionEffectType.SPEED, ticks, ultimate ? 2 : 0)); }
            case "titan" -> { guard(player, ticks, ultimate ? 3 : 2); pulse(player, ultimate ? 15 : 9, ultimate ? 8.0 : 4.4, ultimate ? 1.5 : 0.9, PotionEffectType.SLOWNESS, 80); player.addPotionEffect(effect(PotionEffectType.STRENGTH, ticks, ultimate ? 2 : 1)); }
            case "oracle" -> { projectile(player, ultimate ? 28 : 20, ultimate ? 7.4 : 4.0, 1.3, Particle.END_ROD, Particle.ELECTRIC_SPARK, PotionEffectType.WEAKNESS, ticks); reveal(player, ultimate ? 62 : 34, ticks + 80, castScale); player.addPotionEffect(effect(PotionEffectType.NIGHT_VISION, ticks, 0)); if (ultimate) mark(player, 28, ticks, PotionEffectType.WEAKNESS); }
            default -> throw new IllegalArgumentException("Unregistered unique ability: " + id);
        }
    }

    private void visualizeCast(Player source, String id, boolean ultimate) {
        Particle primary = switch (id) {
            case "helios", "hephaestus", "ra", "amaterasu", "agni", "chimera" -> Particle.FLAME;
            case "thor", "indra", "odin", "oracle" -> Particle.ELECTRIC_SPARK;
            case "poseidon", "varuna", "kraken", "jormungandr" -> Particle.SPLASH;
            case "nyx", "hades", "anubis", "izanami", "loki" -> Particle.SOUL;
            case "demeter", "persephone", "freya", "isis", "ganesha" -> Particle.HAPPY_VILLAGER;
            case "ares", "atlas", "gaia", "titan", "cerberus", "kali" -> Particle.CRIT;
            default -> Particle.END_ROD;
        };
        Particle accent = switch (id) {
            case "helios", "hephaestus", "ra", "amaterasu", "agni", "chimera" -> Particle.SOUL_FIRE_FLAME;
            case "thor", "indra", "odin", "oracle" -> Particle.END_ROD;
            case "poseidon", "varuna", "kraken", "jormungandr" -> Particle.BUBBLE;
            case "nyx", "hades", "anubis", "izanami", "loki" -> Particle.PORTAL;
            case "demeter", "persephone", "freya", "isis", "ganesha" -> Particle.HEART;
            case "ares", "atlas", "gaia", "titan", "cerberus", "kali" -> Particle.SWEEP_ATTACK;
            default -> Particle.CRIT;
        };
        double radius = ultimate ? 3.7 : 2.6;
        ringAt(source.getLocation().clone(), radius, primary, accent);
        if (ultimate) {
            Location origin = source.getLocation().clone().add(0, 0.15, 0);
            for (int y = 0; y <= 5; y++) {
                Location point = origin.clone().add(0, y * 0.45, 0);
                source.getWorld().spawnParticle(accent, point, 5, 0.18, 0.08, 0.18, 0.02);
            }
        }
    }

    private void ringAt(Location center, double radius, Particle primary, Particle accent) {
        int points = Math.max(24, (int) (radius * 12));
        for (int i = 0; i < points; i++) {
            double angle = (Math.PI * 2.0 * i) / points;
            Location point = center.clone().add(Math.cos(angle) * radius, 0.12, Math.sin(angle) * radius);
            center.getWorld().spawnParticle(primary, point, 2, 0.035, 0.04, 0.035, 0.005);
            if (i % 3 == 0)
                center.getWorld().spawnParticle(accent, point.clone().add(0, 0.28, 0), 2, 0.05, 0.08, 0.05, 0.01);
        }
    }

    private void impactVisual(Location point, Particle primary, Particle accent) {
        point.getWorld().spawnParticle(Particle.FLASH, point, 1);
        point.getWorld().spawnParticle(primary, point, 28, 0.28, 0.28, 0.28, 0.06);
        point.getWorld().spawnParticle(accent, point, 20, 0.42, 0.32, 0.42, 0.035);
        ringAt(point, 1.35, accent, primary);
    }

    private void projectile(Player source, double range, double damage, double speed,
                            Particle trail, Particle impact, PotionEffectType debuff, int debuffTicks) {
        final double scaledRange = range * castScale;
        final double scaledDamage = damage * castScale;
        final double scaledSpeed = speed * Math.min(1.18, castScale);
        final int scaledDebuffTicks = (int) Math.ceil(debuffTicks * castScale);
        if (!source.isOnline() || source.isDead()) return;
        org.bukkit.World world = source.getWorld();
        Vector direction = source.getEyeLocation().getDirection().normalize();
        Location position = source.getEyeLocation().clone().add(direction.clone().multiply(0.7));
        List<LivingEntity> candidates = enemies(source, scaledRange + 1.5, Math.max(4.0, scaledRange));
        new BukkitRunnable() {
            private double travelled;

            @Override public void run() {
                if (!source.isOnline() || source.isDead() || source.getWorld() != world) {
                    cancel();
                    return;
                }
                for (int substep = 0; substep < 2; substep++) {
                    position.add(direction.clone().multiply(scaledSpeed / 2.0));
                    travelled += scaledSpeed / 2.0;
                    if (!position.getBlock().isPassable()) {
                        impactVisual(position, impact, trail);
                        cancel();
                        return;
                    }
                    world.spawnParticle(trail, position, 5, 0.07, 0.07, 0.07, 0.012);
                    world.spawnParticle(Particle.END_ROD, position, 1, 0.025, 0.025, 0.025, 0.005);
                    for (LivingEntity target : candidates) {
                        if (!target.isValid() || target.isDead() || target.getWorld() != world) continue;
                        Location centre = target.getLocation().add(0, 0.9, 0);
                        if (centre.distanceSquared(position) > 1.35 * 1.35) continue;
                        target.damage(scaledDamage, source);
                        if (debuff != null) target.addPotionEffect(effect(debuff, scaledDebuffTicks, 0));
                        target.setVelocity(target.getVelocity().add(direction.clone().multiply(0.32).setY(0.12)));
                        impactVisual(position.clone(), impact, trail);
                        cancel();
                        return;
                    }
                    if (travelled >= scaledRange) {
                        impactVisual(position.clone(), impact, trail);
                        cancel();
                        return;
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void tickPassive(Player player, String id) {
        tickPassive(player, id, 1.0);
    }

    public void tickPassive(Player player, String id, double awakeningScale) {
        passiveScale = Math.max(1.0, Math.min(1.35, awakeningScale));
        switch (id) {
            case "aether" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 30, 0); }
            case "atlas" -> { if (player.getHealth() <= player.getMaxHealth() * 0.45) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "helios" -> buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0);
            case "selene" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "nyx" -> { if (player.getLocation().getBlock().getLightLevel() <= 7) buff(player, PotionEffectType.SPEED, 30, 0); }
            case "zephyr" -> buff(player, PotionEffectType.SPEED, 30, 0);
            case "gaia" -> { if (player.isOnGround()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "poseidon" -> { if (player.getLocation().getBlock().getType() == Material.WATER) buff(player, PotionEffectType.WATER_BREATHING, 35, 0); }
            case "ares" -> { if (player.getHealth() <= player.getMaxHealth() * 0.65) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "athena" -> { if (player.getHealth() >= player.getMaxHealth() * 0.8) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "hermes" -> { if (player.isSprinting()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "artemis" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "hephaestus" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.getFireTicks() > 0) player.setFireTicks(0); }
            case "demeter" -> { if (player.getHealth() < player.getMaxHealth()) buff(player, PotionEffectType.REGENERATION, 35, 0); }
            case "dionysus" -> { if (player.getFoodLevel() >= 16) buff(player, PotionEffectType.JUMP_BOOST, 25, 0); }
            case "hades" -> { if (player.getHealth() <= player.getMaxHealth() * 0.5) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "persephone" -> { if (player.getHealth() <= player.getMaxHealth() * 0.7) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "thor" -> { if (player.getWorld().isThundering()) buff(player, PotionEffectType.STRENGTH, 30, 0); }
            case "freya" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "odin" -> buff(player, PotionEffectType.NIGHT_VISION, 260, 0);
            case "loki" -> { if (player.getLocation().getBlock().getLightLevel() <= 6) buff(player, PotionEffectType.INVISIBILITY, 25, 0); }
            case "fenrir" -> { if (player.getHealth() <= player.getMaxHealth() * 0.55) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "jormungandr" -> { if (player.getLocation().getBlock().getType() == Material.WATER) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "valkyrie" -> { if (!player.isOnGround()) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "ra" -> buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0);
            case "anubis" -> { if (player.getLocation().getBlock().getLightLevel() <= 7) buff(player, PotionEffectType.NIGHT_VISION, 260, 0); }
            case "isis" -> { if (!allies(player, 10).isEmpty()) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "horus" -> { if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "set" -> { if (player.getLocation().getBlock().getLightLevel() <= 5) buff(player, PotionEffectType.SPEED, 25, 0); }
            case "osiris" -> { if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.REGENERATION, 30, 0); }
            case "amaterasu" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.isSprinting()) buff(player, PotionEffectType.STRENGTH, 25, 0); }
            case "susanoo" -> { if (player.isSprinting()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "tsukuyomi" -> { if (player.getWorld().getTime() >= 13000L) buff(player, PotionEffectType.SPEED, 30, 0); else buff(player, PotionEffectType.NIGHT_VISION, 260, 0); }
            case "izanagi" -> { if (player.getHealth() <= player.getMaxHealth() * 0.7) buff(player, PotionEffectType.ABSORPTION, 35, 0); }
            case "izanami" -> { if (player.getHealth() <= player.getMaxHealth() * 0.5) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "indra" -> { if (player.getWorld().isThundering()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "agni" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); if (player.getFireTicks() > 0) player.setFireTicks(0); }
            case "varuna" -> { if (player.getLocation().getBlock().getType() == Material.WATER) { buff(player, PotionEffectType.WATER_BREATHING, 35, 0); buff(player, PotionEffectType.SPEED, 30, 0); } }
            case "vayu" -> { if (player.isSprinting()) buff(player, PotionEffectType.SPEED, 30, 1); }
            case "kali" -> { if (player.getHealth() <= player.getMaxHealth() * 0.4) buff(player, PotionEffectType.STRENGTH, 25, 1); }
            case "shiva" -> { if (player.getHealth() <= player.getMaxHealth() * 0.65) buff(player, PotionEffectType.RESISTANCE, 30, 1); }
            case "ganesha" -> { if (!allies(player, 8).isEmpty()) buff(player, PotionEffectType.ABSORPTION, 30, 0); }
            case "fenice" -> { if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.REGENERATION, 30, 0); if (!player.isOnGround()) buff(player, PotionEffectType.SLOW_FALLING, 35, 0); }
            case "griffin" -> { if (player.isOnGround()) buff(player, PotionEffectType.JUMP_BOOST, 30, 0); }
            case "kraken" -> { if (player.getLocation().getBlock().getType() == Material.WATER) { buff(player, PotionEffectType.WATER_BREATHING, 35, 0); buff(player, PotionEffectType.RESISTANCE, 25, 0); } }
            case "chimera" -> { buff(player, PotionEffectType.FIRE_RESISTANCE, 30, 0); player.removePotionEffect(PotionEffectType.POISON); }
            case "cerberus" -> { if (player.getHealth() <= player.getMaxHealth() * 0.75) buff(player, PotionEffectType.RESISTANCE, 30, 0); }
            case "pegasus" -> { if (!player.isOnGround()) { buff(player, PotionEffectType.SLOW_FALLING, 35, 0); buff(player, PotionEffectType.SPEED, 30, 0); } }
            case "titan" -> { buff(player, PotionEffectType.HASTE, 30, 0); if (player.isOnGround()) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            case "oracle" -> { buff(player, PotionEffectType.NIGHT_VISION, 260, 0); if (player.getHealth() <= player.getMaxHealth() * 0.6) buff(player, PotionEffectType.RESISTANCE, 25, 0); }
            default -> throw new IllegalArgumentException("Missing passive for " + id);
        }
    }

    private void buff(Player player, PotionEffectType type, int duration, int amplifier) {
        player.addPotionEffect(effect(type, (int) Math.ceil(duration * passiveScale), amplifier));
    }

    private PotionEffect effect(PotionEffectType type, int duration, int amplifier) {
        return new PotionEffect(type, Math.max(1, duration), Math.max(0, amplifier));
    }

    private List<LivingEntity> enemies(Player source, double radius, double yRadius) {
        List<LivingEntity> result = new ArrayList<>();
        for (var entity : source.getNearbyEntities(radius, yRadius, radius)) {
            if (!(entity instanceof LivingEntity target) || target.equals(source)) continue;
            if (target instanceof Player player) {
                if (!plugin.getMatchManager().isParticipant(player.getUniqueId())) continue;
                if (plugin.getMatchManager().getMode() == GameModeType.PVE) continue;
                if (plugin.getMatchManager().getMode() == GameModeType.TEAM
                    && plugin.getTeamManager().isSameTeam(source.getUniqueId(), player.getUniqueId())) continue;
                result.add(target);
            } else if (plugin.getMatchManager().getMode() == GameModeType.PVE
                && plugin.getPveExpeditionManager().isOwnedMob(target)) {
                result.add(target);
            }
        }
        return result;
    }

    private List<Player> allies(Player source, double radius) {
        List<Player> result = new ArrayList<>();
        for (var entity : source.getNearbyEntities(radius, 5, radius)) {
            if (entity instanceof Player target && !target.equals(source)
                && plugin.getMatchManager().isParticipant(target.getUniqueId())
                && (plugin.getMatchManager().getMode() == GameModeType.PVE
                    || (plugin.getMatchManager().getMode() == GameModeType.TEAM
                        && plugin.getTeamManager().isSameTeam(source.getUniqueId(), target.getUniqueId()))))
                result.add(target);
        }
        return result;
    }

    private void line(Player source, double range, double width, double damage, double force) {
        range *= castScale; width *= castScale; damage *= castScale; force *= castScale;
        Vector direction = source.getLocation().getDirection().normalize();
        for (LivingEntity target : enemies(source, range, Math.max(3, range / 2))) {
            Vector offset = target.getLocation().toVector().subtract(source.getLocation().toVector());
            double forward = offset.dot(direction);
            if (forward < 0 || forward > range) continue;
            double side = Math.max(0, offset.lengthSquared() - forward * forward);
            if (side > width * width) continue;
            if (damage > 0) target.damage(damage, source);
            target.setVelocity(target.getVelocity().add(direction.clone().multiply(force).setY(0.12)));
        }
        for (int step = 1; step <= 7; step++) {
            Location slash = source.getLocation().clone().add(direction.clone().multiply(range * step / 8.0)).add(0, 1.0, 0);
            source.getWorld().spawnParticle(Particle.SWEEP_ATTACK, slash, 2, width / 3, 0.12, width / 3, 0.015);
            source.getWorld().spawnParticle(Particle.CRIT, slash, 5, width / 2, 0.22, width / 2, 0.035);
        }
        ringAt(source.getLocation().clone().add(direction.clone().multiply(Math.min(range, 5.0))),
            Math.max(1.0, width), Particle.END_ROD, Particle.SWEEP_ATTACK);
    }

    private void pulse(Player source, double radius, double damage, double force,
                       PotionEffectType debuff, int duration) {
        radius *= castScale; damage *= castScale; force *= castScale; duration = (int) Math.ceil(duration * castScale);
        for (LivingEntity target : enemies(source, radius, Math.max(3, radius/2))) {
            Vector away = target.getLocation().toVector().subtract(source.getLocation().toVector());
            if (away.lengthSquared() < 0.01) away = new Vector(0,0,1);
            if (force > 0) target.setVelocity(target.getVelocity().add(away.normalize().multiply(force).setY(0.2)));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
        }
        source.getWorld().spawnParticle(Particle.CLOUD, source.getLocation(), 65, radius/3, 0.5, radius/3, 0.05);
        ringAt(source.getLocation().clone(), Math.min(radius, 6.0), Particle.SWEEP_ATTACK, Particle.CRIT);
    }

    private void pull(Player source, double radius, double damage, PotionEffectType debuff, int duration) {
        radius *= castScale; damage *= castScale; duration = (int) Math.ceil(duration * castScale);
        for (LivingEntity target : enemies(source, radius, Math.max(4, radius/2))) {
            Vector direction = source.getLocation().toVector().subtract(target.getLocation().toVector());
            if (direction.lengthSquared() < 0.01) continue;
            target.setVelocity(target.getVelocity().add(direction.normalize().multiply(0.72).setY(0.2)));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
        }
        source.getWorld().spawnParticle(Particle.PORTAL, source.getLocation(), 75, radius/3, 1, radius/3, 0.12);
        ringAt(source.getLocation().clone(), Math.min(radius, 6.5), Particle.PORTAL, Particle.SOUL);
    }

    private void fire(Player source, double radius, double damage, int fireTicks, PotionEffectType debuff) {
        radius *= castScale; damage *= castScale; fireTicks = (int) Math.ceil(fireTicks * castScale);
        for (LivingEntity target : enemies(source, radius, Math.max(3, radius/2))) {
            target.setFireTicks(Math.max(target.getFireTicks(), fireTicks));
            if (damage > 0) target.damage(damage, source);
            if (debuff != null) target.addPotionEffect(effect(debuff, 45, 0));
        }
        source.getWorld().spawnParticle(Particle.FLAME, source.getLocation(), 85, radius/3, 0.7, radius/3, 0.04);
        source.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, source.getLocation(), 24, radius/4, 0.55, radius/4, 0.02);
        ringAt(source.getLocation().clone(), Math.min(radius, 6.0), Particle.FLAME, Particle.SOUL_FIRE_FLAME);
    }

    private void mark(Player source, double radius, int duration, PotionEffectType debuff) {
        radius *= castScale; duration = (int) Math.ceil(duration * castScale);
        for (LivingEntity target : enemies(source, radius, Math.max(4, radius/2))) {
            java.util.UUID id = target.getUniqueId();
            TimedMarkerTracker.Token token = markerTracker.begin(id);
            previousGlow.putIfAbsent(id, target.isGlowing() && !plugin.getDownedManager().isDowned(id));
            target.setGlowing(true);
            if (debuff != null) target.addPotionEffect(effect(debuff, duration, 0));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!markerTracker.expire(token)) return;
                Boolean wasGlowing = previousGlow.remove(id);
                if (target.isValid() && wasGlowing != null)
                    target.setGlowing(wasGlowing || plugin.getDownedManager().isDowned(id));
            }, duration);
        }
        source.getWorld().spawnParticle(Particle.END_ROD, source.getLocation(), 35, radius/3, 1, radius/3, 0.03);
        for (LivingEntity target : enemies(source, radius, Math.max(4, radius / 2)))
            ringAt(target.getLocation().clone(), 1.2, Particle.END_ROD, Particle.ELECTRIC_SPARK);
    }

    private void healAllies(Player source, double radius, double amount) {
        source.setHealth(Math.min(source.getMaxHealth(), source.getHealth() + amount));
        for (Player ally : allies(source, radius)) {
            ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + amount * 0.75));
            ally.setFireTicks(0);
            ally.removePotionEffect(PotionEffectType.POISON);
            ally.removePotionEffect(PotionEffectType.WITHER);
            ally.addPotionEffect(effect(PotionEffectType.REGENERATION, 100, 0));
        }
        source.getWorld().spawnParticle(Particle.HEART, source.getLocation(), 20, radius/4, 1, radius/4, 0.02);
        source.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, source.getLocation(), 30, radius/3, 0.7, radius/3, 0.025);
        ringAt(source.getLocation().clone(), Math.min(radius, 6.0), Particle.HEART, Particle.HAPPY_VILLAGER);
    }

    private void guard(Player source, int duration, int amplifier) {
        duration = (int) Math.ceil(duration * castScale);
        source.addPotionEffect(effect(PotionEffectType.RESISTANCE, duration, amplifier));
        source.addPotionEffect(effect(PotionEffectType.ABSORPTION, duration, amplifier));
    }

    private void dash(Player source, double speed, double y) {
        speed *= castScale; y *= castScale;
        source.setVelocity(source.getLocation().getDirection().multiply(speed).setY(y));
    }

    private void leap(Player source, double lift) {
        lift *= castScale;
        source.setVelocity(source.getLocation().getDirection().multiply(1.1).setY(lift));
        source.addPotionEffect(effect(PotionEffectType.SLOW_FALLING, 100, 0));
    }

    public void reveal(Player source, double radius, long durationTicks) {
        reveal(source, radius, durationTicks, 1.0);
    }

    public void reveal(Player source, double radius, long durationTicks, double awakeningScale) {
        double previousScale = castScale;
        castScale = Math.max(1.0, Math.min(1.35, awakeningScale));
        int duration = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, durationTicks));
        mark(source, radius, duration, null);
        castScale = previousScale;
    }

    private void drain(Player source, double radius, double damage) {
        radius *= castScale; damage *= castScale;
        double total = 0;
        for (LivingEntity target : enemies(source, radius, radius/2)) {
            target.damage(damage, source);
            total += damage;
            target.addPotionEffect(effect(PotionEffectType.WITHER, 45, 0));
        }
        source.setHealth(Math.min(source.getMaxHealth(), source.getHealth() + total * 0.4));
        source.getWorld().spawnParticle(Particle.SOUL, source.getLocation(), 45, radius/3, 1, radius/3, 0.06);
        ringAt(source.getLocation().clone(), Math.min(radius, 6.0), Particle.SOUL, Particle.PORTAL);
    }

    private void lightning(Player source, double radius, double damage) {
        radius *= castScale; damage *= castScale;
        for (LivingEntity target : enemies(source, radius, radius/2)) {
            source.getWorld().strikeLightningEffect(target.getLocation());
            target.damage(damage, source);
            target.addPotionEffect(effect(PotionEffectType.WEAKNESS, 55, 0));
            impactVisual(target.getLocation().clone().add(0, 1, 0), Particle.ELECTRIC_SPARK, Particle.END_ROD);
        }
    }
}
