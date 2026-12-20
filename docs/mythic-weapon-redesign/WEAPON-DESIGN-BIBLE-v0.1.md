# CITY: AWAKENING — Mythic Weapon Redesign Specification v0.1

## Purpose
Replace generic tier-reskin weapons with 50 individually authored mythic artifacts. One weapon belongs to one mythic figure/being and expresses that figure's mythic identity AND the in-game ability. Do not group the 50 weapons into ten base meshes with five rarity overlays.

## Non-negotiable art rules
- No full-weapon 2D artwork planes on 3D models. Texture may carry small engravings, material grain and emissive runes only.
- Every weapon gets a unique silhouette, grip/shaft/head proportions, guard geometry and construction logic.
- Model front, side and rear views must all read as a 3D object. Side thickness must be deliberate, not a near-zero image plane.
- A deity's culture and iconography must be respected. Do not put generic Greek filigree on Norse, Egyptian, Japanese, Hindu or other traditions.
- Do not invent a canonical mythic weapon where none exists. Clearly label designs as inspired artifacts, not historical/canonical objects.
- 2D icon is a designed game icon, not a flattened render pasted onto the model.
- Design sequence: research/ability mapping -> 2D silhouette & color key -> approval -> square 3D orthographic concept (front/side/back) -> Blockbench model -> resource-pack integration -> in-game QA.

## Verified plugin mapping
The plugin's AbilityManager registers these names, item concepts and generic active-skill families. The skill family is a code-level mapping; it is NOT by itself a complete description of each mythic character's unique active/ultimate/passive. Those details must be read from UniqueAbilityEngine before final art lock.

| ID | Figure | In-game weapon name | Base skill family | Design direction / mythic anchor |
|---|---|---|---|---|
| aether | 아이테르 | 성운의 창 | DASH | Primordial upper-air/light: long, weightless spear with translucent sky-crystal fins; avoid generic trident. |
| atlas | 아틀라스 | 천축 건틀릿 | SHIELD | Titan bearing the heavens: massive articulated gauntlet with load-bearing celestial rings and compressed star-map plates. |
| helios | 헬리오스 | 태양광 검 | FLAME | Greek sun god: radiant disc / chariot-wheel geometry integrated into a real blade, gold-bronze and solar white. |
| selene | 셀레네 | 월광 활 | SCAN | Moon goddess: crescent-limbed bow with lunar phase inlays and silver-blue string channel. |
| nyx | 닉스 | 암야 단검 | SMOKE | Primordial night: light-absorbing dark blade, starless void edge and restrained night-sky pinpoints. |
| zephyr | 제피로스 | 질풍 쌍검 | DASH | West wind: paired asymmetric aerodynamic blades with feather-like swept profiles; light, fast silhouette. |
| gaia | 가이아 | 대지 분쇄기 | BLAST | Earth primordial: geological hammer/maul with stratified stone, root-like braces and mineral seams. |
| poseidon | 포세이돈 | 해일 삼지창 | PULL | Trident is appropriate here: three distinct tines shaped by wave/sea-current forms, salt-weathered bronze and deep-sea blue. |
| ares | 아레스 | 전쟁 도끼 | BLAST | Greek war god: brutal practical double-edge/cleaver axe, disciplined martial construction, blood-red accent kept restrained. |
| athena | 아테나 | 현자의 방패 | SHIELD | Aegis inspiration: shield is the actual weapon silhouette; owl/olive and Gorgon motif as relief, not random ornament. |
| hermes | 헤르메스 | 전령의 단검 | DASH | Caduceus/wings and messenger speed: narrow balanced blade, winged guard, paired-serpent grip detail; avoid confusing it with medical staff. |
| artemis | 아르테미스 | 월식 장궁 | SCAN | Hunt/moon: recurved hunting longbow with crescent limb tips, taut technical string geometry and lunar eclipse palette. |
| hephaestus | 헤파이스토스 | 용광로 망치 | FLAME | Divine smith: functional smithing hammer with heat-treated layered head, vent channels and forge-orange core. |
| demeter | 데메테르 | 생명의 낫 | HEAL | Grain/harvest: true curved harvesting sickle, wheat-beard grip and living-wood haft; healing shown as germination. |
| dionysus | 디오니소스 | 환희의 지팡이 | SMOKE | Thyrsus staff: ivy/vine-wrapped staff, pinecone finial and grape/vine motifs; ecstatic mist, not generic wizard wand. |
| hades | 하데스 | 명계의 낫 | PULL | Underworld ruler: heavy underworld pole-sickle with obsidian/iron, pomegranate-dark accents and Cerberus/key motifs used sparingly. |
| persephone | 페르세포네 | 회생의 꽃검 | HEAL | Spring/underworld duality: blade transitions from dark pomegranate iron to living blossom edge; seasonal split is structural. |
| thor | 토르 | 천둥 망치 | BLAST | Mjölnir-inspired compact block hammer with short grip, forged metal, storm channels and a weighty unmistakable head. |
| freya | 프레이야 | 여신의 깃털 | LEAP | Falcon-feather cloak association: feather-shaped relic/short aerial blade, falcon-feather layering and amber-gold/brísingamen-like accents. |
| odin | 오딘 | 현자의 창 | SCAN | Gungnir inspiration: single precise spearhead, rune-engraved socket, balanced ash shaft; wisdom, sight and unfailing aim. |
| loki | 로키 | 변화의 단검 | SMOKE | Shape-shifter: asymmetrical deceptive dagger with sliding/interlocking silhouette, restrained serpent/fire motifs; avoid clown/jester clichés. |
| fenrir | 펜리르 | 늑대 송곳니 | DASH | Bound monstrous wolf: oversized fang-like short blade with broken binding rings and brutal jaw/ivory geometry. |
| jormungandr | 요르문간드 | 세계뱀의 사슬 | PULL | World serpent: linked segmented chain with scale-shaped links and terminal serpent head; flexible length is essential. |
| valkyrie | 발키리 | 선봉의 창 | LEAP | Chooser of the slain: cavalry spear with winged socket and disciplined Norse metalwork; distinct from Odin's rune-spear. |
| ra | 라 | 새벽의 홀 | FLAME | Egyptian solar deity: was-sceptre silhouette with solar disk and falcon/uraeus references, Egyptian proportions and motifs. |
| anubis | 아누비스 | 심판의 낫 | SCAN | Funerary/judgment: black-gold khopesh/sickle hybrid, feather-of-Ma'at balance detail; avoid generic scythe. |
| isis | 이시스 | 부활의 지팡이 | HEAL | Isis knot / throne and protective wings: ceremonial staff with winged collar and ankh-like life motif, not a copied generic wand. |
| horus | 호루스 | 매의 발톱 | DASH | Falcon deity: paired talon blades with hooked cutting tips and eye-of-Horus geometry integrated as a guard. |
| set | 세트 | 폭풍의 철퇴 | BLAST | Desert storm/chaos: heavy mace with angular desert-storm head and Set-animal-inspired profile; avoid claiming exact zoological form. |
| osiris | 오시리스 | 재생의 검 | SHIELD | Resurrection/afterlife and kingship: ceremonial straight blade with crook/flail-inspired crossguard and green-black regrowth inlay. |
| amaterasu | 아마테라스 | 천조의 칼날 | FLAME | Japanese sun kami: refined straight/curved Japanese sword language, mirror-disc and sun-ray geometry; no European crossguard. |
| susanoo | 스사노오 | 폭풍검 | PULL | Storm kami and Yamata-no-Orochi tradition: Japanese blade with wave-cut hamon and eightfold serpent scale detail; do not copy a generic katana. |
| tsukuyomi | 츠쿠요미 | 월영의 부채 | SMOKE | Moon kami: rigid war fan/tessen with crescent ribs, moon-phase metalwork and folding structure. |
| izanagi | 이자나기 | 창세의 창 | HEAL | Creation myth / Ame-no-nuboko: long ritual spear with jeweled drop-shaped head and brine/creation spiral motifs. |
| izanami | 이자나미 | 황천의 낫 | BLAST | Yomi and death: dark ritual sickle with withered organic curves and underworld ash; distinct from Hades' heavier pole-scythe. |
| indra | 인드라 | 바즈라 | BLAST | Hindu/Vedic thunderbolt: symmetrical vajra with pronged ends and central grip; preserve recognizable vajra construction, not a lightning rod. |
| agni | 아그니 | 화염의 창 | FLAME | Vedic fire deity: spearhead with controlled flame tongues and ritual ladle/fire-altar geometry; distinct from Helios solar blade. |
| varuna | 바루나 | 심해의 사슬 | PULL | Vedic cosmic waters/order: weighted ritual noose/chain with makara-like terminal and deep-water blue-green metal. |
| vayu | 바유 | 질풍의 활 | HASTE | Wind deity: light recurved bow with flowing wind channels and minimal feather/streamer details; distinct from Selene's lunar bow. |
| kali | 칼리 | 종말의 칼날 | BLAST | Fierce transformative goddess: broad curved sacrificial sword, dark steel, red edge and restrained garland/skull symbolism; respectful, not gore-heavy. |
| shiva | 시바 | 윤회의 삼지창 | SHIELD | Trishula is canonical: three-pronged trident with central dominant tine, damaru attachment and tripundra marks. |
| ganesha | 가네샤 | 수호의 방패 | HEAL | Remover of obstacles: broad protective shield with elephant/trunk silhouette, modak/lotus and auspicious geometry; not a generic Greek shield. |
| fenice | 피닉스 | 불사조의 깃 | LEAP | Phoenix rebirth: a single articulated feather relic/blade with layered feather vanes and ember-to-gold gradient; not an ordinary feather icon. |
| griffin | 그리핀 | 천공의 발톱 | SCAN | Mythic guardian beast: paired raptor talon gauntlet/claw with eagle and lion construction cues. |
| kraken | 크라켄 | 심연의 촉수 | PULL | Sea monster: articulated tentacle weapon with suction-cup segments and barbed terminal; model as linked 3D segments, not a flat fishing rod. |
| chimera | 키메라 | 삼중의 송곳니 | FLAME | Composite beast: triple-part fang weapon whose three tips express lion/goat/serpent; balanced, readable construction. |
| cerberus | 케르베로스 | 삼두의 파쇄기 | BLAST | Three-headed underworld hound: heavy breaker/maul with three distinct head motifs and infernal chain fittings. |
| pegasus | 페가수스 | 비상의 창 | LEAP | Winged horse: aerodynamic lance with feathered wing socket and equine mane flow; clearly distinct from Valkyrie spear. |
| titan | 티탄 | 거신의 주먹 | SHIELD | Primordial giant power: enormous articulated fist/gauntlet with tectonic plates and load-bearing knuckle armor. |
| oracle | 오라클 | 예지의 수정 | SCAN | Prophecy: faceted crystal focus in a protective mechanical/ritual cage, with sight-lines and concentric prediction rings. |

## Current known implementation caveat
The code's generic skill family (DASH/BLAST/HEAL/SHIELD/HASTE/FLAME/PULL/SMOKE/SCAN/LEAP) is a broad interaction category. Final design must be cross-checked against each ID's unique active, ultimate and passive text in UniqueAbilityEngine. Do not finalize a weapon based only on the generic skill enum.

## Acceptance gates
1. 50/50 IDs and names match AbilityManager.
2. Every design cites a mythic anchor and an ability-to-form explanation.
3. No two models share identical core geometry; compare normalized cuboid/mesh signatures.
4. No full-artwork planes used as weapon bodies.
5. Front/side/back views are legible and weapon thickness is visible.
6. 2D icon is independently composed and readable at inventory size.
7. Blockbench files open without missing textures.
8. Resource pack model references and item overrides resolve for all 50 IDs.
9. Paper 1.21.1 build and startup tests pass.
10. In-game first-person, third-person, inventory and dropped-item views are visually inspected before calling the pack complete.
