package kr.cityawakening.core;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinate construction layer driven by the separately validated v0.13.0 human-scale site plan.
 * The plan is intentionally independent from the old block layout: roads,
 * parcels, landmark masses, interiors, street furniture and perimeter are
 * all emitted as fresh deterministic cuboids.
 */
final class CityBlueprint {
    private static final int HALF_MAP = 224;
    private static final int HEIGHT_LIMIT = 80;
    private final List<CityMapBuilder.Cuboid> jobs = new ArrayList<>();

    private enum Front { NORTH, SOUTH, EAST, WEST }
    private enum Style {
        OFFICE, MUSEUM, SCHOOL, LIBRARY, TRANSIT, HOSPITAL, LAB, HOTEL,
        RESIDENTIAL, FIRE_STATION, ARCADE, CINEMA, MARKET, PARKING,
        POLICE, MANSION, CIVIC, RESTAURANT
    }

    private record Palette(Material wall, Material glass, Material trim,
                           Material accent, Material floor, Material sign) { }

    static List<CityMapBuilder.Cuboid> create() {
        CitySitePlan.validate(); // Stage 1: validate parcel map, street reservations and building masses.
        CityBlueprint city = new CityBlueprint();
        city.foundationAndRoadGrid();
        city.centralCivicSquare();
        city.constructDistricts();
        city.constructSpecialLandmarks();
        city.addPublicRealm();
        city.addNaturalEdge();
        return List.copyOf(city.jobs);
    }

    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Material material) {
        if (x1 > x2 || y1 > y2 || z1 > z2) throw new IllegalArgumentException("Invalid city cuboid");
        if (x1 < -HALF_MAP || x2 >= HALF_MAP || z1 < -HALF_MAP || z2 >= HALF_MAP)
            throw new IllegalArgumentException("City feature outside 448x448 boundary: " + x1 + "," + z1);
        if (y1 < 0 || y2 >= HEIGHT_LIMIT)
            throw new IllegalArgumentException("City feature outside the 80-block build volume: " + y1 + ".." + y2);
        jobs.add(new CityMapBuilder.Cuboid(x1, y1, z1, x2, y2, z2, material));
    }

    private void foundationAndRoadGrid() {
        box(-224, 0, -224, 223, 0, 223, Material.STONE);

        // Primary avenues use a 7-block two-lane carriageway sized for player-scale combat,
        // with compact one-block curbs and one-block pedestrian edges on each side.
        box(-3, 0, -224, 3, 0, 223, Material.BLACK_CONCRETE);
        box(-224, 0, -3, 223, 0, 3, Material.BLACK_CONCRETE);
        box(-4, 0, -224, -4, 0, 223, Material.SMOOTH_STONE);
        box(4, 0, -224, 4, 0, 223, Material.SMOOTH_STONE);
        box(-224, 0, -4, 223, 0, -4, Material.SMOOTH_STONE);
        box(-224, 0, 4, 223, 0, 4, Material.SMOOTH_STONE);
        box(-5, 0, -224, -5, 0, 223, Material.LIGHT_GRAY_CONCRETE);
        box(5, 0, -224, 5, 0, 223, Material.LIGHT_GRAY_CONCRETE);
        box(-224, 0, -5, 223, 0, -5, Material.LIGHT_GRAY_CONCRETE);
        box(-224, 0, 5, 223, 0, 5, Material.LIGHT_GRAY_CONCRETE);

        // District avenues are narrowed to three carriageway blocks with compact two-block sidewalks.
        for (int axis : new int[]{-98, 98}) {
            box(axis - 1, 0, -190, axis + 1, 0, 189, Material.GRAY_CONCRETE);
            box(-190, 0, axis - 1, 189, 0, axis + 1, Material.GRAY_CONCRETE);
            box(axis - 3, 0, -190, axis - 2, 0, 189, Material.SMOOTH_STONE);
            box(axis + 2, 0, -190, axis + 3, 0, 189, Material.SMOOTH_STONE);
            box(-190, 0, axis - 3, 189, 0, axis - 2, Material.SMOOTH_STONE);
            box(-190, 0, axis + 2, 189, 0, axis + 3, Material.SMOOTH_STONE);
        }

        // Three-block local streets form a finer street mesh within each district.
        for (int axis : new int[]{-146, -52, 52}) {
            if (axis == -52) {
                // The western neighbourhood park reserves this block and terminates the local street.
                box(axis - 1, 0, -184, axis + 1, 0, 145, Material.GRAY_CONCRETE);
                box(axis - 1, 0, 181, axis + 1, 0, 183, Material.GRAY_CONCRETE);
            } else {
                box(axis - 1, 0, -184, axis + 1, 0, 183, Material.GRAY_CONCRETE);
            }
            box(-184, 0, axis - 1, 183, 0, axis + 1, Material.GRAY_CONCRETE);
        }

        // A four-sided 5-block ring road links the districts to the edge of the arena.
        box(-190, 0, -190, -186, 0, 189, Material.GRAY_CONCRETE);
        box(186, 0, -190, 190, 0, 189, Material.GRAY_CONCRETE);
        box(-190, 0, -190, 189, 0, -186, Material.GRAY_CONCRETE);
        box(-190, 0, 186, 189, 0, 190, Material.GRAY_CONCRETE);

        // Dashed lane markers, turning pockets and zebra crossings.
        for (int p = -218; p <= 214; p += 14) {
            box(-1, 0, p, -1, 0, p + 4, Material.WHITE_CONCRETE);
            box(1, 0, p + 7, 1, 0, p + 11, Material.WHITE_CONCRETE);
            box(p, 0, -1, p + 4, 0, -1, Material.WHITE_CONCRETE);
            box(p + 7, 0, 1, p + 11, 0, 1, Material.WHITE_CONCRETE);
        }
        for (int axis : new int[]{-98, 98}) {
            for (int p = -184; p <= 176; p += 12) {
                box(axis - 1, 0, p, axis + 1, 0, p + 3, Material.WHITE_CONCRETE);
                box(p, 0, axis - 1, p + 3, 0, axis + 1, Material.WHITE_CONCRETE);
            }
            crosswalk(axis, -98);
            crosswalk(axis, 98);
        }
        for (int p : new int[]{-146, -52, 52}) {
            crosswalk(p, -146);
            crosswalk(p, -52);
            crosswalk(p, 52);
            crosswalk(p, 146);
        }

        // Curb ramps and tactile paving at the main civic intersections.
        for (int sign : new int[]{-1, 1}) {
            int inner = Math.min(sign * 10, sign * 12);
            int outer = Math.max(sign * 10, sign * 12);
            box(inner, 0, -12, outer, 0, -10, Material.YELLOW_CONCRETE);
            box(inner, 0, 10, outer, 0, 12, Material.YELLOW_CONCRETE);
            box(-12, 0, inner, -10, 0, outer, Material.YELLOW_CONCRETE);
            box(10, 0, inner, 12, 0, outer, Material.YELLOW_CONCRETE);
        }
    }

    private void crosswalk(int x, int z) {
        for (int stripe = -5; stripe <= 5; stripe += 2) {
            box(x + stripe, 0, z - 7, x + stripe, 0, z - 3, Material.WHITE_CONCRETE);
            box(x + stripe, 0, z + 3, x + stripe, 0, z + 7, Material.WHITE_CONCRETE);
            box(x - 7, 0, z + stripe, x - 3, 0, z + stripe, Material.WHITE_CONCRETE);
            box(x + 3, 0, z + stripe, x + 7, 0, z + stripe, Material.WHITE_CONCRETE);
        }
    }

    private void centralCivicSquare() {
        // The old flat central slab is replaced by a layered pedestrian square.
        box(-38, 0, -38, 38, 0, 38, Material.SMOOTH_STONE);
        box(-35, 0, -35, 35, 0, 35, Material.POLISHED_ANDESITE);
        for (int x = -32; x <= 32; x += 8) {
            box(x, 0, -32, x + 3, 0, 32, ((x / 8) & 1) == 0 ? Material.QUARTZ_BLOCK : Material.SMOOTH_STONE);
        }
        for (int z = -32; z <= 32; z += 8) {
            box(-32, 0, z, 32, 0, z + 3, ((z / 8) & 1) == 0 ? Material.LIGHT_GRAY_CONCRETE : Material.POLISHED_ANDESITE);
        }

        // Raised fountain with four spill channels and a lit centre.
        box(-9, 0, -9, 9, 0, 9, Material.QUARTZ_BLOCK);
        box(-7, 1, -7, 7, 1, 7, Material.SMOOTH_QUARTZ);
        // Raised prismarine basin walls keep flowing water inside the fountain.
        box(-6, 1, -6, 6, 2, -6, Material.PRISMARINE_BRICKS);
        box(-6, 1, 6, 6, 2, 6, Material.PRISMARINE_BRICKS);
        box(-6, 1, -5, -6, 2, 5, Material.PRISMARINE_BRICKS);
        box(6, 1, -5, 6, 2, 5, Material.PRISMARINE_BRICKS);
        box(-5, 1, -5, 5, 1, 5, Material.PRISMARINE);
        box(-5, 2, -5, 5, 2, 5, Material.WATER);
        box(-2, 3, -2, 2, 4, 2, Material.SEA_LANTERN);
        box(-1, 5, -1, 1, 5, 1, Material.PRISMARINE);
        for (int axis : new int[]{-1, 1}) {
            box(axis * 12, 1, -2, axis * 12, 2, 2, Material.QUARTZ_PILLAR);
            box(-2, 1, axis * 12, 2, 2, axis * 12, Material.QUARTZ_PILLAR);
            box(axis * 12 - 1, 3, -1, axis * 12 + 1, 3, 1, Material.SEA_LANTERN);
            box(-1, 3, axis * 12 - 1, 1, 3, axis * 12 + 1, Material.SEA_LANTERN);
        }

        // Seating, low planters and four civic information pylons.
        for (int p : new int[]{-25, 25}) {
            bench(p, -20, Material.DARK_OAK_PLANKS);
            bench(p, 20, Material.DARK_OAK_PLANKS);
            planter(p, -29);
            planter(p, 29);
        }
        informationPylon(-30, -30, Material.CYAN_CONCRETE);
        informationPylon(30, -30, Material.LIGHT_BLUE_CONCRETE);
        informationPylon(-30, 30, Material.LIME_CONCRETE);
        informationPylon(30, 30, Material.ORANGE_CONCRETE);
        streetTree(-18, -18, 7);
        streetTree(18, -18, 7);
        streetTree(-18, 18, 7);
        streetTree(18, 18, 7);
    }

    private void constructDistricts() {
        // Stage 2: construct each facade/interior from the validated parcel dimensions.
        for (CitySitePlan.Parcel parcel : CitySitePlan.parcels()) {
            building(parcel);
        }
    }

    private void building(CitySitePlan.Parcel parcel) {
        int x1 = parcel.massX1();
        int z1 = parcel.massZ1();
        int x2 = parcel.massX2();
        int z2 = parcel.massZ2();
        Style style = Style.valueOf(parcel.style());
        Front front = Front.valueOf(parcel.front());
        building(parcel.id(), x1, z1, x2, z2, parcel.floors(), style, front, parcel.variant());
        parcelLandscape(parcel, x1, z1, x2, z2, front, parcel.variant());
    }

    private void constructSpecialLandmarks() {
        // A multi-tier stadium replaces four repetitive lots with a recognizable arena.
        stadium(110, 110, 180, 180);

        // A neighbourhood park with a pond, winding paths, pavilion and play court.
        park(-88, 148, -16, 180);

        // Small residential streets: six distinct homes, each with a different roof/material.
        smallHome(-184, 150, -172, 164, Material.WHITE_CONCRETE, Material.BRICKS, Material.DARK_OAK_PLANKS, 0);
        smallHome(-170, 150, -158, 164, Material.LIGHT_BLUE_CONCRETE, Material.SPRUCE_PLANKS, Material.SMOOTH_STONE, 1);
        smallHome(-184, 166, -172, 180, Material.YELLOW_CONCRETE, Material.DARK_OAK_PLANKS, Material.OAK_PLANKS, 2);
        smallHome(-170, 166, -158, 180, Material.PINK_CONCRETE, Material.BRICKS, Material.DARK_OAK_PLANKS, 3);
        smallHome(16, 166, 28, 180, Material.LIGHT_GRAY_CONCRETE, Material.SPRUCE_PLANKS, Material.QUARTZ_BLOCK, 1);
        smallHome(34, 166, 46, 180, Material.WHITE_CONCRETE, Material.RED_TERRACOTTA, Material.DARK_OAK_PLANKS, 2);
    }

    private void building(String id, int x1, int z1, int x2, int z2,
                          int floors, Style style, Front front, int variant) {
        Palette p = palette(style);
        int width = x2 - x1;
        int depth = z2 - z1;
        int windowStep = switch (style) {
            case OFFICE, LIBRARY, LAB -> 5;
            case RESIDENTIAL, HOTEL, HOSPITAL -> 6;
            case SCHOOL, CIVIC, MUSEUM -> 7;
            case MARKET, RESTAURANT, ARCADE -> 8;
            case TRANSIT, FIRE_STATION, PARKING, POLICE -> 6;
            case CINEMA, MANSION -> 7;
        };
        int windowWidth = (variant % 2 == 0) ? 2 : 3;

        // Main plinth, then each floor is individually framed and furnished.
        box(x1, 0, z1, x2, 0, z2, Material.DEEPSLATE_TILES);
        for (int floor = 0; floor < floors; floor++) {
            int fy = 1 + floor * 6;
            box(x1 + 1, fy, z1 + 1, x2 - 1, fy, z2 - 1, p.floor());

            // Four continuous exterior walls with repeatable but non-identical window bays.
            box(x1, fy + 1, z1, x2, fy + 4, z1, p.wall());
            box(x1, fy + 1, z2, x2, fy + 4, z2, p.wall());
            box(x1, fy + 1, z1, x1, fy + 4, z2, p.wall());
            box(x2, fy + 1, z1, x2, fy + 4, z2, p.wall());

            for (int wx = x1 + 3 + variant; wx + windowWidth < x2 - 2; wx += windowStep) {
                box(wx, fy + 2, z1, wx + windowWidth, fy + 4, z1, p.glass());
                box(wx, fy + 2, z2, wx + windowWidth, fy + 4, z2, p.glass());
            }
            for (int wz = z1 + 3 + (variant % 2); wz + windowWidth < z2 - 2; wz += windowStep) {
                box(x1, fy + 2, wz, x1, fy + 4, wz + windowWidth, p.glass());
                box(x2, fy + 2, wz, x2, fy + 4, wz + windowWidth, p.glass());
            }

            // Corner columns, floor bands and inset fins give every facade a real 3D rhythm.
            for (int[] corner : new int[][]{{x1 + 1, z1 + 1}, {x2 - 1, z1 + 1},
                    {x1 + 1, z2 - 1}, {x2 - 1, z2 - 1}}) {
                box(corner[0], fy + 1, corner[1], corner[0], fy + 4, corner[1], p.accent());
            }
            box(x1 + 1, fy + 5, z1, x2 - 1, fy + 5, z1, p.trim());
            box(x1 + 1, fy + 5, z2, x2 - 1, fy + 5, z2, p.trim());
            box(x1, fy + 5, z1 + 1, x1, fy + 5, z2 - 1, p.trim());
            box(x2, fy + 5, z1 + 1, x2, fy + 5, z2 - 1, p.trim());

            int finStep = Math.max(5, windowStep + (variant % 3) - 1);
            for (int fx = x1 + 5; fx < x2 - 3; fx += finStep) {
                box(fx, fy + 1, z1, fx, fy + 4, z1, p.accent());
                box(fx, fy + 1, z2, fx, fy + 4, z2, p.accent());
            }
            for (int fz = z1 + 5; fz < z2 - 3; fz += finStep) {
                box(x1, fy + 1, fz, x1, fy + 4, fz, p.accent());
                box(x2, fy + 1, fz, x2, fy + 4, fz, p.accent());
            }

            // Bright interior ceiling and recessed light strips; the centre remains navigable.
            box(x1 + 1, fy + 5, z1 + 1, x2 - 1, fy + 5, z2 - 1, Material.SMOOTH_QUARTZ);
            for (int lx = x1 + 4; lx < x2 - 3; lx += 8) {
                for (int lz = z1 + 4; lz < z2 - 3; lz += 8)
                    box(lx, fy + 5, lz, lx + 1, fy + 5, lz + 1, Material.SEA_LANTERN);
            }

            interiorFurniture(x1, z1, x2, z2, fy, style, floor, variant, front);
            if (style == Style.RESIDENTIAL && floor > 0 && floor % 2 == 1) {
                boolean horizontal = front == Front.NORTH || front == Front.SOUTH;
                int startA = horizontal ? x1 + 3 : z1 + 3;
                int endA = horizontal ? x1 + 7 : z1 + 7;
                int startB = horizontal ? x2 - 7 : z2 - 7;
                int endB = horizontal ? x2 - 3 : z2 - 3;
                int wall = switch (front) {
                    case NORTH -> z1;
                    case SOUTH -> z2;
                    case WEST -> x1;
                    case EAST -> x2;
                };
                balcony(startA, fy + 1, wall, endA, front, p.trim());
                balcony(startB, fy + 1, wall, endB, front, p.trim());
            }
        }

        int roof = 1 + floors * 6;
        box(x1, roof, z1, x2, roof, z2, p.trim());
        box(x1, roof + 1, z1, x2, roof + 1, z1, p.accent());
        box(x1, roof + 1, z2, x2, roof + 1, z2, p.accent());
        box(x1, roof + 1, z1, x1, roof + 1, z2, p.accent());
        box(x2, roof + 1, z1, x2, roof + 1, z2, p.accent());

        // A stepped or planted rooftop, chosen independently for each plot.
        switch (variant % 5) {
            case 0 -> {
                for (int offset = 5; offset < width - 6; offset += 8) {
                    box(x1 + offset, roof + 1, z1 + 5, x1 + offset + 2, roof + 1, z2 - 5, Material.BLACK_CONCRETE);
                    box(x1 + offset, roof + 2, z1 + 5, x1 + offset + 2, roof + 2, z2 - 5, Material.LIGHT_BLUE_STAINED_GLASS);
                }
                box((x1 + x2) / 2 - 2, roof + 2, (z1 + z2) / 2 - 2,
                    (x1 + x2) / 2 + 2, roof + 5, (z1 + z2) / 2 + 2, p.accent());
            }
            case 1 -> {
                box(x1 + 4, roof + 1, z1 + 4, x2 - 4, roof + 1, z2 - 4, Material.GRASS_BLOCK);
                rooftopPlanters(x1 + 6, z1 + 6, x2 - 6, z2 - 6, roof + 2);
                box((x1 + x2) / 2 - 2, roof + 2, (z1 + z2) / 2 - 2,
                    (x1 + x2) / 2 + 2, roof + 4, (z1 + z2) / 2 + 2, Material.GLASS);
            }
            case 2 -> {
                box(x1 + 5, roof + 1, z1 + 5, x2 - 5, roof + 2, z2 - 5, Material.IRON_BLOCK);
                box(x1 + 7, roof + 3, z1 + 7, x2 - 7, roof + 3, z2 - 7, Material.COPPER_BLOCK);
                box((x1 + x2) / 2 - 2, roof + 4, (z1 + z2) / 2 - 2,
                    (x1 + x2) / 2 + 2, roof + 4, (z1 + z2) / 2 + 2, Material.SEA_LANTERN);
            }
            case 3 -> {
                int midX = (x1 + x2) / 2;
                int midZ = (z1 + z2) / 2;
                // Two compact rooftop service units with a visible maintenance lane between them.
                box(midX - 6, roof + 1, midZ - 3, midX - 3, roof + 3, midZ + 3, Material.IRON_BLOCK);
                box(midX + 3, roof + 1, midZ - 3, midX + 6, roof + 3, midZ + 3, Material.IRON_BLOCK);
                box(midX - 5, roof + 4, midZ - 2, midX - 4, roof + 4, midZ + 2, Material.COPPER_BLOCK);
                box(midX + 4, roof + 4, midZ - 2, midX + 5, roof + 4, midZ + 2, Material.COPPER_BLOCK);
            }
            default -> {
                box(x1 + 4, roof + 1, z1 + 4, x2 - 4, roof + 1, z2 - 4, Material.POLISHED_DEEPSLATE);
                box((x1 + x2) / 2 - 4, roof + 2, (z1 + z2) / 2 - 4,
                    (x1 + x2) / 2 + 4, roof + 5, (z1 + z2) / 2 + 4, p.glass());
                box((x1 + x2) / 2 - 2, roof + 6, (z1 + z2) / 2 - 2,
                    (x1 + x2) / 2 + 2, roof + 6, (z1 + z2) / 2 + 2, p.accent());
            }
        }

        // Purpose-specific silhouette features.
        switch (style) {
            case HOSPITAL -> {
                int mid = (x1 + x2) / 2;
                box(mid - 5, roof + 2, (z1 + z2) / 2 - 5, mid + 5, roof + 2, (z1 + z2) / 2 + 5, Material.WHITE_CONCRETE);
                box(mid - 1, roof + 3, (z1 + z2) / 2 - 4, mid + 1, roof + 3, (z1 + z2) / 2 + 4, Material.RED_CONCRETE);
                box(mid - 4, roof + 3, (z1 + z2) / 2 - 1, mid + 4, roof + 3, (z1 + z2) / 2 + 1, Material.RED_CONCRETE);
                box(mid - 2, roof + 3, (z1 + z2) / 2 - 2, mid + 2, roof + 6, (z1 + z2) / 2 + 2, Material.SEA_LANTERN);
            }
            case SCHOOL -> {
                int mid = (x1 + x2) / 2;
                box(mid - 4, roof + 1, (z1 + z2) / 2 - 4, mid + 4, roof + 7, (z1 + z2) / 2 + 4, Material.SMOOTH_QUARTZ);
                box(mid - 3, roof + 3, (z1 + z2) / 2 - 5, mid + 3, roof + 5, (z1 + z2) / 2 - 5, Material.GREEN_CONCRETE);
                box(mid, roof + 8, (z1 + z2) / 2, mid, roof + 8, (z1 + z2) / 2, Material.GOLD_BLOCK);
            }
            case FIRE_STATION -> {
                // One human-scale apparatus bay follows the parcel's actual street-facing side.
                int midX = (x1 + x2) / 2;
                int midZ = (z1 + z2) / 2;
                switch (front) {
                    case NORTH -> {
                        box(midX - 4, 1, z1, midX + 4, 4, z1, Material.TINTED_GLASS);
                        box(midX - 4, 5, z1, midX + 4, 5, z1, Material.RED_CONCRETE);
                    }
                    case SOUTH -> {
                        box(midX - 4, 1, z2, midX + 4, 4, z2, Material.TINTED_GLASS);
                        box(midX - 4, 5, z2, midX + 4, 5, z2, Material.RED_CONCRETE);
                    }
                    case WEST -> {
                        box(x1, 1, midZ - 4, x1, 4, midZ + 4, Material.TINTED_GLASS);
                        box(x1, 5, midZ - 4, x1, 5, midZ + 4, Material.RED_CONCRETE);
                    }
                    case EAST -> {
                        box(x2, 1, midZ - 4, x2, 4, midZ + 4, Material.TINTED_GLASS);
                        box(x2, 5, midZ - 4, x2, 5, midZ + 4, Material.RED_CONCRETE);
                    }
                }
                box(midX - 2, roof + 2, midZ - 2, midX + 2, roof + 5, midZ + 2, Material.RED_CONCRETE);
            }
            case CINEMA, ARCADE -> {
                int midX = (x1 + x2) / 2;
                int midZ = (z1 + z2) / 2;
                // Large marquee is mounted on the actual street-facing elevation.
                switch (front) {
                    case NORTH -> {
                        box(midX - 8, 3, z1, midX + 8, 5, z1, Material.BLACK_CONCRETE);
                        box(midX - 7, 4, z1, midX + 7, 4, z1, p.sign());
                        for (int bulb = -6; bulb <= 6; bulb += 3)
                            box(midX + bulb, 6, z1, midX + bulb, 6, z1, Material.SEA_LANTERN);
                    }
                    case SOUTH -> {
                        box(midX - 8, 3, z2, midX + 8, 5, z2, Material.BLACK_CONCRETE);
                        box(midX - 7, 4, z2, midX + 7, 4, z2, p.sign());
                        for (int bulb = -6; bulb <= 6; bulb += 3)
                            box(midX + bulb, 6, z2, midX + bulb, 6, z2, Material.SEA_LANTERN);
                    }
                    case WEST -> {
                        box(x1, 3, midZ - 8, x1, 5, midZ + 8, Material.BLACK_CONCRETE);
                        box(x1, 4, midZ - 7, x1, 4, midZ + 7, p.sign());
                        for (int bulb = -6; bulb <= 6; bulb += 3)
                            box(x1, 6, midZ + bulb, x1, 6, midZ + bulb, Material.SEA_LANTERN);
                    }
                    case EAST -> {
                        box(x2, 3, midZ - 8, x2, 5, midZ + 8, Material.BLACK_CONCRETE);
                        box(x2, 4, midZ - 7, x2, 4, midZ + 7, p.sign());
                        for (int bulb = -6; bulb <= 6; bulb += 3)
                            box(x2, 6, midZ + bulb, x2, 6, midZ + bulb, Material.SEA_LANTERN);
                    }
                }
            }
            case TRANSIT -> {
                box(x1 + 4, roof + 1, z1 + 4, x2 - 4, roof + 4, z2 - 4, Material.LIGHT_BLUE_STAINED_GLASS);
                box(x1 + 3, roof + 5, z1 + 3, x2 - 3, roof + 5, z2 - 3, Material.CYAN_CONCRETE);
            }
            case MANSION -> {
                for (int inset = 0; inset <= 3; inset++)
                    box(x1 + inset, roof + 1 + inset, z1 + inset, x2 - inset, roof + 1 + inset, z2 - inset, Material.DARK_OAK_PLANKS);
                box(x2 - 5, roof + 4, z2 - 6, x2 - 3, roof + 7, z2 - 4, Material.BRICKS);
            }
            case LIBRARY -> {
                box(x1 + 4, roof + 1, z1 + 4, x2 - 4, roof + 1, z2 - 4, Material.COPPER_BLOCK);
                box(x1 + 7, roof + 2, z1 + 7, x2 - 7, roof + 4, z2 - 7, Material.GLASS);
            }
            case PARKING -> {
                for (int lane = x1 + 5; lane < x2 - 3; lane += 5)
                    box(lane, roof + 1, z1 + 4, lane, roof + 1, z2 - 4, Material.YELLOW_CONCRETE);
            }
            default -> { }
        }

        entrance(x1, z1, x2, z2, front, p, style);
        stairwell(x1, z1, x2, z2, floors);
        facadeSign(x1, z1, x2, z2, front, p.sign(), variant);
    }

    private void parcelLandscape(CitySitePlan.Parcel parcel,
                                 int x1, int z1, int x2, int z2, Front front, int variant) {
        // Stage 3: give each compact building a readable entrance court and planted side margins.
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        switch (front) {
            case NORTH -> box(midX - 1, 0, parcel.lotZ1() + 1, midX + 1, 0, z1 - 1, Material.POLISHED_ANDESITE);
            case SOUTH -> box(midX - 1, 0, z2 + 1, midX + 1, 0, parcel.lotZ2() - 1, Material.POLISHED_ANDESITE);
            case WEST -> box(parcel.lotX1() + 1, 0, midZ - 1, x1 - 1, 0, midZ + 1, Material.POLISHED_ANDESITE);
            case EAST -> box(x2 + 1, 0, midZ - 1, parcel.lotX2() - 1, 0, midZ + 1, Material.POLISHED_ANDESITE);
        }
        gardenPocket(parcel.lotX1() + 1, parcel.lotZ1() + 1, variant);
        gardenPocket(parcel.lotX2() - 3, parcel.lotZ1() + 1, variant + 1);
        gardenPocket(parcel.lotX1() + 1, parcel.lotZ2() - 3, variant + 2);
        gardenPocket(parcel.lotX2() - 3, parcel.lotZ2() - 3, variant + 3);
    }

    private void gardenPocket(int x, int z, int variant) {
        box(x, 0, z, x + 2, 0, z + 2, Material.MOSS_BLOCK);
        box(x + 1, 1, z + 1, x + 1, 2, z + 1, variant % 2 == 0
            ? Material.AZALEA_LEAVES : Material.FLOWERING_AZALEA_LEAVES);
        box(x, 1, z + 1, x, 1, z + 1, Material.SEA_LANTERN);
    }

    private Palette palette(Style style) {
        return switch (style) {
            case OFFICE -> new Palette(Material.GRAY_CONCRETE, Material.LIGHT_BLUE_STAINED_GLASS, Material.POLISHED_DEEPSLATE, Material.COPPER_BLOCK, Material.SMOOTH_STONE, Material.ORANGE_TERRACOTTA);
            case MUSEUM -> new Palette(Material.SMOOTH_QUARTZ, Material.TINTED_GLASS, Material.POLISHED_ANDESITE, Material.PURPLE_CONCRETE, Material.QUARTZ_BLOCK, Material.GOLD_BLOCK);
            case SCHOOL -> new Palette(Material.WHITE_CONCRETE, Material.WHITE_STAINED_GLASS, Material.SMOOTH_QUARTZ, Material.GREEN_CONCRETE, Material.POLISHED_ANDESITE, Material.LIME_CONCRETE);
            case LIBRARY -> new Palette(Material.COPPER_BLOCK, Material.CYAN_STAINED_GLASS, Material.SMOOTH_QUARTZ, Material.OXIDIZED_COPPER, Material.SMOOTH_STONE, Material.GREEN_CONCRETE);
            case TRANSIT -> new Palette(Material.GRAY_CONCRETE, Material.LIGHT_BLUE_STAINED_GLASS, Material.IRON_BLOCK, Material.CYAN_CONCRETE, Material.POLISHED_ANDESITE, Material.YELLOW_CONCRETE);
            case HOSPITAL -> new Palette(Material.QUARTZ_BLOCK, Material.CYAN_STAINED_GLASS, Material.WHITE_CONCRETE, Material.RED_CONCRETE, Material.SMOOTH_QUARTZ, Material.RED_CONCRETE);
            case LAB -> new Palette(Material.WHITE_CONCRETE, Material.TINTED_GLASS, Material.IRON_BLOCK, Material.COPPER_BLOCK, Material.SMOOTH_STONE, Material.CYAN_CONCRETE);
            case HOTEL -> new Palette(Material.SMOOTH_QUARTZ, Material.CYAN_STAINED_GLASS, Material.GOLD_BLOCK, Material.LIGHT_BLUE_CONCRETE, Material.SMOOTH_STONE, Material.GOLD_BLOCK);
            case RESIDENTIAL -> new Palette(Material.LIGHT_GRAY_CONCRETE, Material.LIGHT_BLUE_STAINED_GLASS, Material.SMOOTH_QUARTZ, Material.SPRUCE_PLANKS, Material.SPRUCE_PLANKS, Material.CYAN_CONCRETE);
            case FIRE_STATION -> new Palette(Material.RED_CONCRETE, Material.TINTED_GLASS, Material.WHITE_CONCRETE, Material.RED_NETHER_BRICKS, Material.POLISHED_ANDESITE, Material.WHITE_CONCRETE);
            case ARCADE -> new Palette(Material.PURPLE_CONCRETE, Material.MAGENTA_STAINED_GLASS, Material.BLACK_CONCRETE, Material.CYAN_CONCRETE, Material.POLISHED_DEEPSLATE, Material.MAGENTA_CONCRETE);
            case CINEMA -> new Palette(Material.BLACK_CONCRETE, Material.BLACK_STAINED_GLASS, Material.RED_CONCRETE, Material.WHITE_CONCRETE, Material.POLISHED_BASALT, Material.RED_CONCRETE);
            case MARKET -> new Palette(Material.BRICKS, Material.WHITE_STAINED_GLASS, Material.SMOOTH_STONE, Material.YELLOW_CONCRETE, Material.SPRUCE_PLANKS, Material.ORANGE_CONCRETE);
            case PARKING -> new Palette(Material.GRAY_CONCRETE, Material.BLACK_STAINED_GLASS, Material.IRON_BLOCK, Material.YELLOW_CONCRETE, Material.SMOOTH_STONE, Material.YELLOW_CONCRETE);
            case POLICE -> new Palette(Material.DEEPSLATE_TILES, Material.CYAN_STAINED_GLASS, Material.BLACK_CONCRETE, Material.WHITE_CONCRETE, Material.POLISHED_DEEPSLATE, Material.BLUE_CONCRETE);
            case MANSION -> new Palette(Material.SANDSTONE, Material.WHITE_STAINED_GLASS, Material.SMOOTH_SANDSTONE, Material.DARK_OAK_PLANKS, Material.SPRUCE_PLANKS, Material.GOLD_BLOCK);
            case CIVIC -> new Palette(Material.LIGHT_GRAY_CONCRETE, Material.LIGHT_BLUE_STAINED_GLASS, Material.SMOOTH_QUARTZ, Material.BLUE_CONCRETE, Material.SMOOTH_STONE, Material.GOLD_BLOCK);
            case RESTAURANT -> new Palette(Material.BRICKS, Material.ORANGE_STAINED_GLASS, Material.DARK_OAK_PLANKS, Material.YELLOW_CONCRETE, Material.SPRUCE_PLANKS, Material.RED_CONCRETE);
        };
    }

    private void entrance(int x1, int z1, int x2, int z2, Front front, Palette p, Style style) {
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        switch (front) {
            case NORTH -> {
                box(midX - 1, 1, z1, midX + 1, 3, z1, Material.AIR);
                box(midX - 4, 4, z1, midX + 4, 4, z1 + 2, p.accent());
                box(midX - 5, 0, z1 + 1, midX + 5, 0, z1 + 1, Material.SMOOTH_STONE);
            }
            case SOUTH -> {
                box(midX - 1, 1, z2, midX + 1, 3, z2, Material.AIR);
                box(midX - 4, 4, z2 - 2, midX + 4, 4, z2, p.accent());
                box(midX - 5, 0, z2 - 1, midX + 5, 0, z2 - 1, Material.SMOOTH_STONE);
            }
            case WEST -> {
                box(x1, 1, midZ - 1, x1, 3, midZ + 1, Material.AIR);
                box(x1, 4, midZ - 4, x1 + 2, 4, midZ + 4, p.accent());
                box(x1 + 1, 0, midZ - 5, x1 + 1, 0, midZ + 5, Material.SMOOTH_STONE);
            }
            case EAST -> {
                box(x2, 1, midZ - 1, x2, 3, midZ + 1, Material.AIR);
                box(x2 - 2, 4, midZ - 4, x2, 4, midZ + 4, p.accent());
                box(x2 - 1, 0, midZ - 5, x2 - 1, 0, midZ + 5, Material.SMOOTH_STONE);
            }
        }
        if (style == Style.MARKET || style == Style.RESTAURANT || style == Style.ARCADE) {
            // Storefront canopy and sign use the same compass side as the main entrance.
            switch (front) {
                case NORTH -> {
                    box(midX - 6, 5, z1, midX + 6, 5, z1 + 1, Material.BLACK_CONCRETE);
                    box(midX - 5, 6, z1, midX + 5, 6, z1, p.sign());
                }
                case SOUTH -> {
                    box(midX - 6, 5, z2 - 1, midX + 6, 5, z2, Material.BLACK_CONCRETE);
                    box(midX - 5, 6, z2, midX + 5, 6, z2, p.sign());
                }
                case WEST -> {
                    box(x1, 5, midZ - 6, x1 + 1, 5, midZ + 6, Material.BLACK_CONCRETE);
                    box(x1, 6, midZ - 5, x1, 6, midZ + 5, p.sign());
                }
                case EAST -> {
                    box(x2 - 1, 5, midZ - 6, x2, 5, midZ + 6, Material.BLACK_CONCRETE);
                    box(x2, 6, midZ - 5, x2, 6, midZ + 5, p.sign());
                }
            }
        }
    }

    private void facadeSign(int x1, int z1, int x2, int z2, Front front, Material sign, int variant) {
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        int width = 6 + (variant % 3) * 2;
        switch (front) {
            case NORTH -> {
                box(midX - width / 2, 6, z1, midX + width / 2, 7, z1, Material.BLACK_CONCRETE);
                box(midX - width / 2 + 1, 6, z1, midX + width / 2 - 1, 6, z1, sign);
            }
            case SOUTH -> {
                box(midX - width / 2, 6, z2, midX + width / 2, 7, z2, Material.BLACK_CONCRETE);
                box(midX - width / 2 + 1, 6, z2, midX + width / 2 - 1, 6, z2, sign);
            }
            case WEST -> {
                box(x1, 6, midZ - width / 2, x1, 7, midZ + width / 2, Material.BLACK_CONCRETE);
                box(x1, 6, midZ - width / 2 + 1, x1, 6, midZ + width / 2 - 1, sign);
            }
            case EAST -> {
                box(x2, 6, midZ - width / 2, x2, 7, midZ + width / 2, Material.BLACK_CONCRETE);
                box(x2, 6, midZ - width / 2 + 1, x2, 6, midZ + width / 2 - 1, sign);
            }
        }
    }

    private void stairwell(int x1, int z1, int x2, int z2, int floors) {
        int sx = x1 + 5;
        int sz = z2 - 5;
        box(sx - 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.AIR);
        box(sx - 1, 1 + floors * 6, sz - 1, sx + 1, 1 + floors * 6, sz + 1, Material.AIR);
        for (int floor = 0; floor < floors - 1; floor++) {
            int base = 2 + floor * 6;
            for (int step = 0; step < 5; step++) {
                int zz = sz - 2 + step;
                box(sx - 1, base + step, zz, sx + 1, base + step, zz, Material.STONE_BRICK_STAIRS);
            }
        }
        box(sx + 1, 1, sz - 1, sx + 1, floors * 6 - 1, sz + 1, Material.IRON_BARS);
    }

    /**
     * Places furniture in a local room coordinate system where v=1 is always
     * the street-facing entrance wall. This prevents rotated parcels from
     * receiving desks, screens and beds on the wrong side of the room.
     */
    private void roomBox(int x1, int z1, int x2, int z2, Front front,
                         int u1, int v1, int u2, int v2, int y1, int y2, Material material) {
        int[][] points = {
            roomPoint(x1, z1, x2, z2, front, u1, v1),
            roomPoint(x1, z1, x2, z2, front, u2, v1),
            roomPoint(x1, z1, x2, z2, front, u1, v2),
            roomPoint(x1, z1, x2, z2, front, u2, v2)
        };
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int[] point : points) {
            minX = Math.min(minX, point[0]); maxX = Math.max(maxX, point[0]);
            minZ = Math.min(minZ, point[1]); maxZ = Math.max(maxZ, point[1]);
        }
        box(minX, y1, minZ, maxX, y2, maxZ, material);
    }

    private int[] roomPoint(int x1, int z1, int x2, int z2, Front front, int u, int v) {
        return switch (front) {
            case NORTH -> new int[]{x1 + u, z1 + v};
            case SOUTH -> new int[]{x2 - u, z2 - v};
            case WEST -> new int[]{x1 + v, z2 - u};
            case EAST -> new int[]{x2 - v, z1 + u};
        };
    }

    /**
     * Rebuilds the room dressing around a consistent entrance-to-back axis.
     * Furniture stays against room edges and preserves a clear central route.
     */
    private void interiorFurniture(int x1, int z1, int x2, int z2,
                                   int y, Style style, int floor, int variant, Front front) {
        int width = (front == Front.NORTH || front == Front.SOUTH ? x2 - x1 : z2 - z1) - 2;
        int depth = (front == Front.NORTH || front == Front.SOUTH ? z2 - z1 : x2 - x1) - 2;
        int mid = width / 2;
        Material wood = (style == Style.HOTEL || style == Style.MANSION || style == Style.RESTAURANT)
            ? Material.DARK_OAK_PLANKS : Material.SPRUCE_PLANKS;

        // First-floor public rooms receive a visible threshold, reception point and seating.
        if (floor == 0 && (style == Style.TRANSIT || style == Style.HOSPITAL || style == Style.CIVIC
                || style == Style.MUSEUM || style == Style.POLICE)) {
            roomBox(x1,z1,x2,z2,front, mid-4,3, mid+4,4, y+1,y+1, Material.DARK_OAK_PLANKS);
            roomBox(x1,z1,x2,z2,front, mid-3,3, mid+3,3, y+2,y+3, Material.SMOOTH_QUARTZ);
            roomBox(x1,z1,x2,z2,front, 2,depth-5, 5,depth-4, y+1,y+1, wood);
            roomBox(x1,z1,x2,z2,front, width-5,depth-5, width-2,depth-4, y+1,y+1, wood);
            roomBox(x1,z1,x2,z2,front, 2,depth-6, 5,depth-6, y+2,y+2, Material.GRAY_CARPET);
            roomBox(x1,z1,x2,z2,front, width-5,depth-6, width-2,depth-6, y+2,y+2, Material.GRAY_CARPET);
        }

        switch (style) {
            case SCHOOL -> {
                // Two desk banks face a board at the rear; a broad centre aisle remains open.
                for (int row=0; row<2; row++) {
                    int v=7+row*5;
                    roomBox(x1,z1,x2,z2,front,2,v,5,v+1,y+1,y+1,Material.OAK_PLANKS);
                    roomBox(x1,z1,x2,z2,front,width-5,v,width-2,v+1,y+1,y+1,Material.OAK_PLANKS);
                    roomBox(x1,z1,x2,z2,front,3,v,4,v,y+2,y+2,Material.BOOKSHELF);
                    roomBox(x1,z1,x2,z2,front,width-4,v,width-3,v,y+2,y+2,Material.BOOKSHELF);
                }
                roomBox(x1,z1,x2,z2,front,mid-4,depth-5,mid+4,depth-5,y+1,y+3,Material.BLACK_CONCRETE);
                roomBox(x1,z1,x2,z2,front,mid-2,3,mid+2,4,y+1,y+1,wood);
            }
            case LIBRARY -> {
                roomBox(x1,z1,x2,z2,front,2,6,3,depth-5,y+1,y+3,Material.BOOKSHELF);
                roomBox(x1,z1,x2,z2,front,width-3,6,width-2,depth-5,y+1,y+3,Material.BOOKSHELF);
                roomBox(x1,z1,x2,z2,front,mid-3,mid-1,mid+3,mid+1,y+1,y+1,wood);
                roomBox(x1,z1,x2,z2,front,mid-1,mid,mid+1,mid,y+2,y+2,Material.LANTERN);
            }
            case HOSPITAL -> {
                roomBox(x1,z1,x2,z2,front,mid-4,3,mid+4,4,y+1,y+2,Material.WHITE_CONCRETE);
                for (int side : new int[]{2,width-5}) {
                    roomBox(x1,z1,x2,z2,front,side,depth-8,side+3,depth-5,y+1,y+1,Material.WHITE_WOOL);
                    roomBox(x1,z1,x2,z2,front,side,depth-8,side+3,depth-8,y+2,y+2,Material.LIGHT_BLUE_WOOL);
                    roomBox(x1,z1,x2,z2,front,side+1,depth-4,side+2,depth-4,y+1,y+2,Material.IRON_BLOCK);
                }
            }
            case CINEMA -> {
                roomBox(x1,z1,x2,z2,front,3,depth-4,width-3,depth-4,y+2,y+4,Material.WHITE_CONCRETE);
                for(int row=0;row<3;row++) {
                    int v=7+row*3;
                    roomBox(x1,z1,x2,z2,front,mid-5,v,mid-3,v+1,y+1,y+2,Material.RED_WOOL);
                    roomBox(x1,z1,x2,z2,front,mid+3,v,mid+5,v+1,y+1,y+2,Material.RED_WOOL);
                }
            }
            case MARKET, RESTAURANT -> {
                roomBox(x1,z1,x2,z2,front,3,4,width-3,5,y+1,y+2,Material.DARK_OAK_PLANKS);
                roomBox(x1,z1,x2,z2,front,4,5,width-4,5,y+3,y+3,Material.ORANGE_STAINED_GLASS);
                for(int u : new int[]{4,width-4}) {
                    roomBox(x1,z1,x2,z2,front,u,depth-7,u+2,depth-5,y+1,y+1,wood);
                    roomBox(x1,z1,x2,z2,front,u,depth-8,u,depth-8,y+2,y+2,Material.LANTERN);
                }
            }
            case ARCADE -> {
                for(int v : new int[]{6,depth-8}) {
                    roomBox(x1,z1,x2,z2,front,2,v,3,v+1,y+1,y+3,Material.BLACK_CONCRETE);
                    roomBox(x1,z1,x2,z2,front,2,v,2,v,y+2,y+2,Material.MAGENTA_CONCRETE);
                    roomBox(x1,z1,x2,z2,front,width-3,v,width-2,v+1,y+1,y+3,Material.BLACK_CONCRETE);
                    roomBox(x1,z1,x2,z2,front,width-2,v,width-2,v,y+2,y+2,Material.CYAN_CONCRETE);
                }
                roomBox(x1,z1,x2,z2,front,mid-3,mid-1,mid+3,mid+1,y+1,y+1,Material.PURPLE_CARPET);
            }
            case POLICE -> {
                roomBox(x1,z1,x2,z2,front,3,4,width-3,5,y+1,y+2,Material.POLISHED_DEEPSLATE);
                roomBox(x1,z1,x2,z2,front,3,depth-7,5,depth-7,y+1,y+3,Material.BOOKSHELF);
                roomBox(x1,z1,x2,z2,front,width-6,depth-8,width-3,depth-8,y+1,y+2,Material.IRON_BARS);
                roomBox(x1,z1,x2,z2,front,width-6,depth-8,width-6,depth-5,y+1,y+2,Material.IRON_BARS);
            }
            case FIRE_STATION -> {
                roomBox(x1,z1,x2,z2,front,mid-3,4,mid+3,7,y+1,y+2,Material.RED_CONCRETE);
                for(int i=0;i<3;i++) roomBox(x1,z1,x2,z2,front,2+i*2,depth-7,3+i*2,depth-7,y+1,y+3,Material.IRON_BLOCK);
            }
            case LAB -> {
                roomBox(x1,z1,x2,z2,front,3,6,width-3,7,y+1,y+1,Material.IRON_BLOCK);
                roomBox(x1,z1,x2,z2,front,mid-2,6,mid+2,7,y+2,y+3,Material.COPPER_BLOCK);
                roomBox(x1,z1,x2,z2,front,3,depth-8,width-3,depth-7,y+1,y+1,Material.IRON_BLOCK);
                roomBox(x1,z1,x2,z2,front,width-5,depth-8,width-3,depth-7,y+2,y+3,Material.LIGHT_BLUE_STAINED_GLASS);
            }
            case MUSEUM, CIVIC -> {
                roomBox(x1,z1,x2,z2,front,3,mid-1,5,mid+1,y+1,y+2,Material.GOLD_BLOCK);
                roomBox(x1,z1,x2,z2,front,mid-1,mid-1,mid+1,mid+1,y+1,y+2,Material.AMETHYST_BLOCK);
                roomBox(x1,z1,x2,z2,front,width-5,mid-1,width-3,mid+1,y+1,y+2,Material.QUARTZ_PILLAR);
                roomBox(x1,z1,x2,z2,front,mid-3,3,mid+3,4,y+1,y+1,wood);
            }
            case HOTEL, MANSION -> {
                for(int side : new int[]{3,width-6}) {
                    roomBox(x1,z1,x2,z2,front,side,depth-8,side+3,depth-5,y+1,y+1,Material.WHITE_WOOL);
                    roomBox(x1,z1,x2,z2,front,side,depth-8,side+3,depth-8,y+2,y+2,Material.RED_CARPET);
                    roomBox(x1,z1,x2,z2,front,side+1,depth-4,side+2,depth-4,y+1,y+2,Material.SPRUCE_PLANKS);
                }
                roomBox(x1,z1,x2,z2,front,mid-2,mid-1,mid+2,mid+1,y+1,y+1,wood);
            }
            case OFFICE, PARKING -> {
                roomBox(x1,z1,x2,z2,front,3,6,6,8,y+1,y+1,Material.DARK_OAK_PLANKS);
                roomBox(x1,z1,x2,z2,front,width-6,6,width-3,8,y+1,y+1,Material.DARK_OAK_PLANKS);
                roomBox(x1,z1,x2,z2,front,4,7,5,7,y+2,y+2,Material.BLACK_CONCRETE);
                roomBox(x1,z1,x2,z2,front,width-5,7,width-4,7,y+2,y+2,Material.BLACK_CONCRETE);
                if(style==Style.PARKING) roomBox(x1,z1,x2,z2,front,mid,4,mid,depth-4,y+1,y+1,Material.YELLOW_CONCRETE);
            }
            case TRANSIT -> roomBox(x1,z1,x2,z2,front,mid-2,depth-6,mid+2,depth-5,y+1,y+1,Material.CYAN_CONCRETE);
            default -> { }
        }
    }

    private void interiorFurnitureLegacy(int x1, int z1, int x2, int z2,
                                   int y, Style style, int floor, int variant, Front front) {
        // Rooms are deliberately furnished from their usable interior dimensions,
        // not from the old oversized 30-block floor assumptions.
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        Material table = (style == Style.MANSION || style == Style.HOTEL || style == Style.RESTAURANT)
            ? Material.DARK_OAK_PLANKS : Material.SMOOTH_STONE;

        if (floor == 0 && style == Style.TRANSIT) {
            // A proper station ticket counter, ticket terminals and separate waiting seats.
            box(x1 + 4, y + 1, z1 + 5, x2 - 4, y + 1, z1 + 6, Material.DARK_OAK_PLANKS);
            box(x1 + 4, y + 2, z1 + 5, x2 - 4, y + 2, z1 + 6, Material.SMOOTH_QUARTZ);
            for (int terminal = x1 + 6; terminal < x2 - 4; terminal += 5) {
                box(terminal, y + 3, z1 + 5, terminal + 1, y + 3, z1 + 5, Material.BLACK_CONCRETE);
                box(terminal, y + 3, z1 + 6, terminal + 1, y + 3, z1 + 6, Material.CYAN_STAINED_GLASS);
            }
            box(x1 + 3, y + 1, z2 - 7, x1 + 6, y + 1, z2 - 6, Material.SPRUCE_PLANKS);
            box(x2 - 6, y + 1, z2 - 7, x2 - 3, y + 1, z2 - 6, Material.SPRUCE_PLANKS);
            box(x1 + 3, y + 2, z2 - 7, x1 + 6, y + 2, z2 - 7, Material.GRAY_CARPET);
            box(x2 - 6, y + 2, z2 - 7, x2 - 3, y + 2, z2 - 7, Material.GRAY_CARPET);
            return;
        }

        switch (style) {
            case SCHOOL -> {
                // Two compact classroom rows face a full-width chalkboard.
                for (int row = 0; row < 2; row++) {
                    int rz = z1 + 7 + row * 5;
                    box(x1 + 3, y + 1, rz, x1 + 5, y + 1, rz + 1, Material.OAK_PLANKS);
                    box(x1 + 4, y + 2, rz, x1 + 4, y + 2, rz, Material.BOOKSHELF);
                    box(x2 - 5, y + 1, rz, x2 - 3, y + 1, rz + 1, Material.OAK_PLANKS);
                    box(x2 - 4, y + 2, rz, x2 - 4, y + 2, rz, Material.BOOKSHELF);
                }
                box(midX - 4, y + 1, z2 - 5, midX + 4, y + 1, z2 - 4, Material.SPRUCE_PLANKS);
                box(midX - 4, y + 2, z2 - 4, midX + 4, y + 3, z2 - 4, Material.BLACK_CONCRETE);
                box(midX - 2, y + 1, z1 + 4, midX + 2, y + 1, z1 + 5, Material.DARK_OAK_PLANKS);
            }
            case LIBRARY -> {
                // Slim book stacks leave a continuous central reading aisle.
                box(x1 + 2, y + 1, z1 + 7, x1 + 3, y + 3, z2 - 7, Material.BOOKSHELF);
                box(x2 - 3, y + 1, z1 + 7, x2 - 2, y + 3, z2 - 7, Material.BOOKSHELF);
                box(midX - 3, y + 1, midZ - 1, midX + 3, y + 1, midZ + 1, Material.DARK_OAK_PLANKS);
                box(midX - 1, y + 2, midZ, midX + 1, y + 2, midZ, Material.SEA_LANTERN);
            }
            case HOSPITAL -> {
                // A compact nurse station serves two separated patient beds.
                box(x1 + 4, y + 1, z1 + 5, x2 - 4, y + 1, z1 + 6, Material.SMOOTH_QUARTZ);
                box(midX - 1, y + 2, z1 + 5, midX + 1, y + 3, z1 + 5, Material.CYAN_STAINED_GLASS);
                box(x1 + 3, y + 1, z2 - 8, x1 + 6, y + 1, z2 - 6, Material.WHITE_WOOL);
                box(x1 + 3, y + 2, z2 - 8, x1 + 6, y + 2, z2 - 8, Material.LIGHT_BLUE_WOOL);
                box(x2 - 6, y + 1, z2 - 8, x2 - 3, y + 1, z2 - 6, Material.WHITE_WOOL);
                box(x2 - 6, y + 2, z2 - 8, x2 - 3, y + 2, z2 - 8, Material.LIGHT_BLUE_WOOL);
            }
            case CINEMA -> {
                // A rear projection screen and three short, readable rows of seats.
                box(x1 + 3, y + 2, z2 - 3, x2 - 3, y + 4, z2 - 3, Material.WHITE_CONCRETE);
                for (int row = 0; row < 3; row++) {
                    int rz = z1 + 6 + row * 3;
                    box(midX - 5, y + 1, rz, midX - 3, y + 1, rz + 1, Material.RED_WOOL);
                    box(midX - 5, y + 2, rz, midX - 3, y + 2, rz, Material.RED_CONCRETE);
                    box(midX + 3, y + 1, rz, midX + 5, y + 1, rz + 1, Material.RED_WOOL);
                    box(midX + 3, y + 2, rz, midX + 5, y + 2, rz, Material.RED_CONCRETE);
                }
                box(midX - 2, y + 1, z1 + 4, midX + 2, y + 1, z1 + 5, Material.POLISHED_BASALT);
            }
            case RESTAURANT, MARKET -> {
                // A front counter, display case and two small dining/shop islands.
                box(x1 + 3, y + 1, z1 + 5, x2 - 3, y + 1, z1 + 6, Material.DARK_OAK_PLANKS);
                box(x1 + 3, y + 2, z1 + 5, x2 - 3, y + 2, z1 + 6, Material.SMOOTH_QUARTZ);
                box(x1 + 5, y + 3, z1 + 5, x2 - 5, y + 3, z1 + 5, Material.ORANGE_STAINED_GLASS);
                box(x1 + 3, y + 1, z2 - 7, x1 + 6, y + 1, z2 - 5, table);
                box(x2 - 6, y + 1, z2 - 7, x2 - 3, y + 1, z2 - 5, table);
                box(x1 + 4, y + 2, z2 - 6, x1 + 5, y + 2, z2 - 6, Material.SEA_LANTERN);
                box(x2 - 5, y + 2, z2 - 6, x2 - 4, y + 2, z2 - 6, Material.SEA_LANTERN);
            }
            case ARCADE -> {
                // Four slim arcade cabinets use wall bays and leave the centre aisle open.
                int[] cabinetZ = {z1 + 6, z2 - 8};
                for (int i = 0; i < cabinetZ.length; i++) {
                    int cz = cabinetZ[i];
                    box(x1 + 3, y + 1, cz, x1 + 4, y + 3, cz + 1, Material.BLACK_CONCRETE);
                    box(x1 + 3, y + 2, cz, x1 + 3, y + 2, cz, i == 0 ? Material.MAGENTA_CONCRETE : Material.CYAN_CONCRETE);
                    box(x2 - 4, y + 1, cz, x2 - 3, y + 3, cz + 1, Material.BLACK_CONCRETE);
                    box(x2 - 3, y + 2, cz, x2 - 3, y + 2, cz, i == 0 ? Material.CYAN_CONCRETE : Material.MAGENTA_CONCRETE);
                }
                box(midX - 3, y + 1, midZ - 1, midX + 3, y + 1, midZ + 1, Material.PURPLE_CARPET);
            }
            case POLICE -> {
                // Dispatch desk, evidence shelf and a small secured holding cell.
                box(x1 + 3, y + 1, z1 + 6, x2 - 3, y + 1, z1 + 7, Material.POLISHED_DEEPSLATE);
                box(x1 + 3, y + 2, z1 + 6, x2 - 3, y + 2, z1 + 6, Material.SMOOTH_QUARTZ);
                box(x1 + 3, y + 1, z2 - 7, x1 + 5, y + 3, z2 - 7, Material.BOOKSHELF);
                box(x2 - 6, y + 1, z2 - 8, x2 - 3, y + 2, z2 - 8, Material.IRON_BARS);
                box(x2 - 6, y + 1, z2 - 5, x2 - 3, y + 2, z2 - 5, Material.IRON_BARS);
                box(x2 - 6, y + 1, z2 - 8, x2 - 6, y + 2, z2 - 5, Material.IRON_BARS);
            }
            case FIRE_STATION -> {
                // One compact apparatus bay plus a side wall of equipment lockers.
                switch (front) {
                    case NORTH -> box(midX - 3, y + 1, z1 + 3, midX + 3, y + 2, z1 + 5, Material.RED_CONCRETE);
                    case SOUTH -> box(midX - 3, y + 1, z2 - 5, midX + 3, y + 2, z2 - 3, Material.RED_CONCRETE);
                    case WEST -> box(x1 + 3, y + 1, midZ - 3, x1 + 5, y + 2, midZ + 3, Material.RED_CONCRETE);
                    case EAST -> box(x2 - 5, y + 1, midZ - 3, x2 - 3, y + 2, midZ + 3, Material.RED_CONCRETE);
                }
                for (int locker = 0; locker < 3; locker++) {
                    int lz = z2 - 8 + locker;
                    box(x1 + 3, y + 1, lz, x1 + 4, y + 3, lz, Material.IRON_BLOCK);
                }
            }
            case LAB -> {
                // Two compact copper-and-glass research benches.
                box(x1 + 3, y + 1, z1 + 7, x2 - 3, y + 1, z1 + 8, Material.IRON_BLOCK);
                box(midX - 2, y + 2, z1 + 7, midX + 2, y + 2, z1 + 8, Material.COPPER_BLOCK);
                box(x1 + 3, y + 1, z2 - 8, x2 - 3, y + 1, z2 - 7, Material.IRON_BLOCK);
                box(x2 - 5, y + 2, z2 - 8, x2 - 3, y + 3, z2 - 7, Material.LIGHT_BLUE_STAINED_GLASS);
            }
            case MUSEUM, CIVIC -> {
                // Three independent exhibits and a front-facing information desk.
                box(x1 + 3, y + 1, midZ - 1, x1 + 5, y + 2, midZ + 1, Material.GOLD_BLOCK);
                box(midX - 1, y + 1, midZ - 1, midX + 1, y + 2, midZ + 1, Material.QUARTZ_PILLAR);
                box(x2 - 5, y + 1, midZ - 1, x2 - 3, y + 2, midZ + 1, Material.AMETHYST_BLOCK);
                box(midX - 3, y + 1, z1 + 4, midX + 3, y + 1, z1 + 5, Material.DARK_OAK_PLANKS);
            }
            case HOTEL, MANSION -> {
                // Guest suite beds and a shared lounge table.
                box(x1 + 3, y + 1, z2 - 8, x1 + 6, y + 1, z2 - 6, Material.WHITE_WOOL);
                box(x1 + 3, y + 2, z2 - 8, x1 + 6, y + 2, z2 - 8, Material.RED_CARPET);
                box(x2 - 6, y + 1, z2 - 8, x2 - 3, y + 1, z2 - 6, Material.WHITE_WOOL);
                box(x2 - 6, y + 2, z2 - 8, x2 - 3, y + 2, z2 - 8, Material.RED_CARPET);
                box(midX - 2, y + 1, midZ - 1, midX + 2, y + 1, midZ + 1, table);
            }
            case OFFICE, PARKING -> {
                // Paired workstations; parking decks keep a narrow marked circulation lane.
                box(x1 + 3, y + 1, z1 + 7, x1 + 6, y + 1, z1 + 8, Material.DARK_OAK_PLANKS);
                box(x2 - 6, y + 1, z1 + 7, x2 - 3, y + 1, z1 + 8, Material.DARK_OAK_PLANKS);
                box(x1 + 4, y + 2, z1 + 7, x1 + 5, y + 2, z1 + 7, Material.BLACK_CONCRETE);
                box(x2 - 5, y + 2, z1 + 7, x2 - 4, y + 2, z1 + 7, Material.BLACK_CONCRETE);
                if (style == Style.PARKING)
                    box(midX, y + 1, z1 + 4, midX, y + 1, z2 - 4, Material.YELLOW_CONCRETE);
            }
            case TRANSIT -> {
                // Upper station concourse: seating stays beside a clear central walkway.
                box(x1 + 3, y + 1, z1 + 6, x1 + 6, y + 1, z1 + 7, Material.SPRUCE_PLANKS);
                box(x2 - 6, y + 1, z1 + 6, x2 - 3, y + 1, z1 + 7, Material.SPRUCE_PLANKS);
                box(midX - 2, y + 1, z2 - 6, midX + 2, y + 1, z2 - 5, Material.CYAN_CONCRETE);
            }
            default -> { }
        }
    }

    private void balcony(int start, int y, int wall, int end, Front front, Material trim) {
        switch (front) {
            case NORTH -> {
                box(start, y, wall - 2, end, y, wall - 1, Material.SMOOTH_STONE_SLAB);
                box(start, y + 1, wall - 2, end, y + 1, wall - 2, Material.IRON_BARS);
                box(start, y + 1, wall - 1, start, y + 1, wall - 1, Material.IRON_BARS);
                box(end, y + 1, wall - 1, end, y + 1, wall - 1, Material.IRON_BARS);
            }
            case SOUTH -> {
                box(start, y, wall + 1, end, y, wall + 2, Material.SMOOTH_STONE_SLAB);
                box(start, y + 1, wall + 2, end, y + 1, wall + 2, Material.IRON_BARS);
                box(start, y + 1, wall + 1, start, y + 1, wall + 1, Material.IRON_BARS);
                box(end, y + 1, wall + 1, end, y + 1, wall + 1, Material.IRON_BARS);
            }
            case WEST -> {
                box(wall - 2, y, start, wall - 1, y, end, Material.SMOOTH_STONE_SLAB);
                box(wall - 2, y + 1, start, wall - 2, y + 1, end, Material.IRON_BARS);
                box(wall - 1, y + 1, start, wall - 1, y + 1, start, Material.IRON_BARS);
                box(wall - 1, y + 1, end, wall - 1, y + 1, end, Material.IRON_BARS);
            }
            case EAST -> {
                box(wall + 1, y, start, wall + 2, y, end, Material.SMOOTH_STONE_SLAB);
                box(wall + 2, y + 1, start, wall + 2, y + 1, end, Material.IRON_BARS);
                box(wall + 1, y + 1, start, wall + 1, y + 1, start, Material.IRON_BARS);
                box(wall + 1, y + 1, end, wall + 1, y + 1, end, Material.IRON_BARS);
            }
        }
        int trimX = front == Front.NORTH || front == Front.SOUTH ? start : (front == Front.WEST ? wall - 2 : wall + 1);
        int trimZ = front == Front.NORTH ? wall - 2 : front == Front.SOUTH ? wall + 1 : start;
        box(trimX, y + 2, trimZ, trimX, y + 2, trimZ, trim);
        trimX = front == Front.NORTH || front == Front.SOUTH ? end : (front == Front.WEST ? wall - 2 : wall + 1);
        trimZ = front == Front.NORTH ? wall - 2 : front == Front.SOUTH ? wall + 1 : end;
        box(trimX, y + 2, trimZ, trimX, y + 2, trimZ, trim);
    }

    private void rooftopPlanters(int x1, int z1, int x2, int z2, int y) {
        for (int x = x1; x <= x2; x += 7) {
            box(x, y, z1, x + 2, y, z1 + 2, Material.MOSS_BLOCK);
            box(x, y + 1, z1, x + 2, y + 1, z1 + 2, Material.OAK_LEAVES);
            box(x, y, z2 - 2, x + 2, y, z2, Material.MOSS_BLOCK);
            box(x, y + 1, z2 - 2, x + 2, y + 1, z2, Material.OAK_LEAVES);
        }
    }

    private void stadium(int x1, int z1, int x2, int z2) {
        box(x1, 0, z1, x2, 0, z2, Material.POLISHED_ANDESITE);
        // Four layered seating decks around an open rectangular pitch.
        for (int ring = 0; ring < 6; ring++) {
            int inset = 5 + ring * 3;
            int y = 2 + ring * 2;
            Material seat = (ring % 2 == 0) ? Material.RED_CONCRETE : Material.BLUE_CONCRETE;
            box(x1 + inset, y, z1 + inset, x2 - inset, y, z1 + inset + 1, seat);
            box(x1 + inset, y, z2 - inset - 1, x2 - inset, y, z2 - inset, seat);
            box(x1 + inset, y, z1 + inset, x1 + inset + 1, y, z2 - inset, seat);
            box(x2 - inset - 1, y, z1 + inset, x2 - inset, y, z2 - inset, seat);
        }
        box(x1 + 19, 1, z1 + 19, x2 - 19, 1, z2 - 19, Material.GREEN_CONCRETE);
        box(x1 + 21, 1, z1 + 21, x1 + 21, 1, z2 - 21, Material.WHITE_CONCRETE);
        box(x2 - 21, 1, z1 + 21, x2 - 21, 1, z2 - 21, Material.WHITE_CONCRETE);
        box(x1 + 21, 1, z1 + 21, x2 - 21, 1, z1 + 21, Material.WHITE_CONCRETE);
        box(x1 + 21, 1, z2 - 21, x2 - 21, 1, z2 - 21, Material.WHITE_CONCRETE);
        // Roof ring and four cantilevered light towers.
        box(x1 + 3, 16, z1 + 3, x2 - 3, 16, z1 + 5, Material.SMOOTH_QUARTZ);
        box(x1 + 3, 16, z2 - 5, x2 - 3, 16, z2 - 3, Material.SMOOTH_QUARTZ);
        box(x1 + 3, 16, z1 + 3, x1 + 5, 16, z2 - 3, Material.SMOOTH_QUARTZ);
        box(x2 - 5, 16, z1 + 3, x2 - 3, 16, z2 - 3, Material.SMOOTH_QUARTZ);
        for (int[] corner : new int[][]{{x1 + 7, z1 + 7}, {x2 - 7, z1 + 7}, {x1 + 7, z2 - 7}, {x2 - 7, z2 - 7}}) {
            box(corner[0], 1, corner[1], corner[0] + 1, 18, corner[1] + 1, Material.IRON_BLOCK);
            box(corner[0] - 1, 19, corner[1] - 1, corner[0] + 2, 20, corner[1] + 2, Material.SEA_LANTERN);
        }
        box((x1 + x2) / 2 - 8, 17, z1 + 1, (x1 + x2) / 2 + 8, 21, z1 + 1, Material.BLACK_CONCRETE);
        box((x1 + x2) / 2 - 7, 18, z1 + 1, (x1 + x2) / 2 + 7, 20, z1 + 1, Material.RED_CONCRETE);
        // Access tunnels and concourse stair entries.
        box((x1 + x2) / 2 - 3, 1, z1, (x1 + x2) / 2 + 3, 4, z1 + 7, Material.AIR);
        box((x1 + x2) / 2 - 3, 1, z2 - 7, (x1 + x2) / 2 + 3, 4, z2, Material.AIR);
        box(x1 + 5, 0, (z1 + z2) / 2 - 4, x1 + 5, 0, (z1 + z2) / 2 + 4, Material.YELLOW_CONCRETE);
        box(x2 - 5, 0, (z1 + z2) / 2 - 4, x2 - 5, 0, (z1 + z2) / 2 + 4, Material.YELLOW_CONCRETE);
    }

    private void park(int x1, int z1, int x2, int z2) {
        box(x1, 0, z1, x2, 0, z2, Material.GRASS_BLOCK);
        // Cross-shaped paved walkways with a stepped pond at the centre.
        box((x1 + x2) / 2 - 2, 0, z1 + 4, (x1 + x2) / 2 + 2, 0, z2 - 4, Material.SMOOTH_STONE);
        box(x1 + 4, 0, (z1 + z2) / 2 - 2, x2 - 4, 0, (z1 + z2) / 2 + 2, Material.SMOOTH_STONE);
        int pondX = (x1 + x2) / 2;
        int pondZ = (z1 + z2) / 2;
        // Build the solid rim first, then fill only the enclosed basin with water.
        box(pondX - 10, 0, pondZ - 9, pondX + 10, 0, pondZ + 9, Material.STONE_BRICKS);
        box(pondX - 8, 0, pondZ - 7, pondX + 8, 0, pondZ + 7, Material.WATER);
        // Two low footbridges keep routes open across the pond.
        box(pondX - 2, 1, pondZ - 7, pondX + 2, 1, pondZ + 7, Material.SMOOTH_STONE);
        box(pondX - 8, 1, pondZ - 2, pondX + 8, 1, pondZ + 2, Material.SMOOTH_STONE);
        // Pavilion and observation deck.
        box(x1 + 8, 1, z1 + 8, x1 + 24, 1, z1 + 22, Material.SPRUCE_PLANKS);
        for (int x : new int[]{x1 + 8, x1 + 24}) for (int z : new int[]{z1 + 8, z1 + 22})
            box(x, 2, z, x, 6, z, Material.DARK_OAK_LOG);
        box(x1 + 7, 7, z1 + 7, x1 + 25, 7, z1 + 23, Material.DARK_OAK_PLANKS);
        box(x1 + 12, 8, z1 + 12, x1 + 20, 8, z1 + 18, Material.SEA_LANTERN);
        // Keep the eastern side open for the half-court; trees frame the west and north/south edges.
        for (int x = x1 + 8; x <= x2 - 30; x += 13) {
            streetTree(x, z1 + 6, 7);
            streetTree(x, z2 - 6, 8);
        }
        for (int z = z1 + 8; z <= z2 - 8; z += 14) {
            streetTree(x1 + 6, z, 7);
        }
        bench(x1 + 31, z1 + 15, Material.SPRUCE_PLANKS);
        bench(x2 - 31, z2 - 15, Material.SPRUCE_PLANKS);
        // A compact court adds a playable open-air landmark beside the water.
        box(x2 - 25, 0, z1 + 6, x2 - 7, 0, z1 + 26, Material.BLUE_CONCRETE);
        box(x2 - 24, 0, z1 + 7, x2 - 8, 0, z1 + 25, Material.SMOOTH_STONE);
        box(x2 - 16, 0, z1 + 7, x2 - 16, 0, z1 + 25, Material.WHITE_CONCRETE);
        box(x2 - 24, 0, z1 + 16, x2 - 8, 0, z1 + 16, Material.WHITE_CONCRETE);
    }

    private void addPublicRealm() {
        // Bus shelters and taxi pull-ins along the main avenues.
        busStop(-160, -105);
        busStop(160, -105);
        busStop(-90, 105);
        busStop(90, 105);

        // Pocket plazas with covered kiosks create smaller meeting and loot hotspots.
        kiosk(-126, -106, Material.YELLOW_CONCRETE);
        kiosk(126, -106, Material.CYAN_CONCRETE);
        kiosk(-126, 105, Material.LIME_CONCRETE);
        kiosk(126, 105, Material.MAGENTA_CONCRETE);

        // Street trees, raised planters and benches are placed in road gaps, not in doorways.
        for (int p : new int[]{-184, -108, -48, 48, 108, 184}) {
            streetTree(p, -184, 7);
            streetTree(p, 184, 8);
            streetTree(-184, p, 8);
            streetTree(184, p, 7);
        }
        for (int p : new int[]{-184, -108, -48, 48, 108, 184}) {
            streetLamp(p, -184);
            streetLamp(p, 184);
            streetLamp(-184, p);
            streetLamp(184, p);
        }
        for (int q : new int[]{-20, 20}) {
            bench(-104, q, Material.DARK_OAK_PLANKS);
            bench(104, q, Material.SPRUCE_PLANKS);
            planter(q, -104);
            planter(q, 104);
        }
    }

    private void addNaturalEdge() {
        // A continuous green apron, layered ridgeline and two staggered spruce belts.
        box(-224, 0, -224, 223, 0, -200, Material.GRASS_BLOCK);
        box(-224, 0, 200, 223, 0, 223, Material.GRASS_BLOCK);
        box(-224, 0, -199, -200, 0, 199, Material.GRASS_BLOCK);
        box(200, 0, -199, 223, 0, 199, Material.GRASS_BLOCK);
        for (int along = -224; along <= 218; along += 5) {
            ridge(along, true, true);
            ridge(along, true, false);
            ridge(along, false, true);
            ridge(along, false, false);
        }
        // Tree belts sit in front of the rock face (between the ring road and ridge),
        // rather than being buried inside the tall mountain cuboids.
        for (int p = -184; p <= 184; p += 11) {
            tree(p, -196, 10 + Math.floorMod(p, 4));
            tree(p, 196, 11 + Math.floorMod(p * 3, 5));
            tree(-196, p, 12 + Math.floorMod(p * 5, 4));
            tree(196, p, 10 + Math.floorMod(p * 7, 5));
        }
        for (int p = -180; p <= 180; p += 19) {
            tree(p + 3, -198, 12 + Math.floorMod(p, 5));
            tree(p - 2, 198, 11 + Math.floorMod(p * 3, 4));
            tree(-198, p + 2, 13 + Math.floorMod(p * 5, 4));
            tree(198, p - 3, 11 + Math.floorMod(p * 7, 5));
        }
        // Low retaining wall and scenic lookout points close the distant edge.
        box(-194, 1, -194, 194, 2, -194, Material.STONE_BRICKS);
        box(-194, 1, 194, 194, 2, 194, Material.STONE_BRICKS);
        box(-194, 1, -194, -194, 2, 194, Material.STONE_BRICKS);
        box(194, 1, -194, 194, 2, 194, Material.STONE_BRICKS);
    }

    private void ridge(int along, boolean horizontal, boolean negative) {
        int end = Math.min(223, along + 4);
        for (int depth = 0; depth <= 17; depth++) {
            int height = 50 + depth + Math.floorMod(along * 7 + depth * 11 + (negative ? 3 : 9), 5);
            int x1, x2, z1, z2;
            if (horizontal) {
                x1 = along; x2 = end;
                z1 = z2 = negative ? -201 - depth : 201 + depth;
            } else {
                z1 = along; z2 = end;
                x1 = x2 = negative ? -201 - depth : 201 + depth;
            }
            Material rock = depth % 6 == 0 ? Material.ANDESITE : Material.STONE;
            box(x1, 1, z1, x2, height - 3, z2, rock);
            box(x1, height - 2, z1, x2, height - 1, z2, Material.DIRT);
            box(x1, height, z1, x2, height, z2, Material.GRASS_BLOCK);
        }
    }

    private void tree(int x, int z, int height) {
        box(x, 1, z, x, height, z, Material.SPRUCE_LOG);
        for (int layer = 0; layer < 5; layer++) {
            int y = height - 4 + layer;
            int radius = Math.max(1, 3 - layer / 2);
            box(x - radius, y, z - radius, x + radius, y + 1, z + radius, Material.SPRUCE_LEAVES);
        }
        box(x, height + 1, z, x, height + 2, z, Material.SPRUCE_LEAVES);
    }

    private void streetTree(int x, int z, int height) {
        box(x, 1, z, x, height, z, Material.DARK_OAK_LOG);
        box(x - 2, height - 1, z - 2, x + 2, height + 1, z + 2, Material.OAK_LEAVES);
        box(x - 1, height + 2, z - 1, x + 1, height + 2, z + 1, Material.OAK_LEAVES);
        box(x - 2, 0, z - 2, x + 2, 0, z + 2, Material.MOSS_BLOCK);
    }

    private void bench(int x, int z, Material wood) {
        box(x - 2, 1, z, x + 2, 1, z, wood);
        box(x - 2, 2, z, x + 2, 2, z, Material.SMOOTH_STONE_SLAB);
        box(x - 2, 1, z - 1, x - 2, 1, z + 1, Material.IRON_BLOCK);
        box(x + 2, 1, z - 1, x + 2, 1, z + 1, Material.IRON_BLOCK);
    }

    private void planter(int x, int z) {
        box(x - 2, 1, z - 2, x + 2, 1, z + 2, Material.STONE_BRICKS);
        box(x - 1, 2, z - 1, x + 1, 2, z + 1, Material.MOSS_BLOCK);
        box(x - 1, 3, z - 1, x + 1, 4, z + 1, Material.OAK_LEAVES);
    }

    private void informationPylon(int x, int z, Material accent) {
        box(x - 1, 1, z - 1, x + 1, 5, z + 1, Material.POLISHED_DEEPSLATE);
        box(x - 2, 6, z - 2, x + 2, 7, z + 2, accent);
        box(x - 1, 8, z - 1, x + 1, 9, z + 1, Material.SEA_LANTERN);
    }

    private void streetLamp(int x, int z) {
        box(x, 1, z, x, 6, z, Material.IRON_BARS);
        box(x - 1, 7, z - 1, x + 1, 7, z + 1, Material.SEA_LANTERN);
        box(x, 8, z, x, 8, z, Material.CYAN_STAINED_GLASS);
    }

    private void busStop(int x, int z) {
        box(x - 4, 0, z - 3, x + 4, 0, z + 3, Material.SMOOTH_STONE);
        for (int side : new int[]{-1, 1}) {
            box(x + side * 3, 1, z - 2, x + side * 3, 4, z + 2, Material.IRON_BARS);
        }
        box(x - 4, 5, z - 3, x + 4, 5, z + 3, Material.LIGHT_BLUE_CONCRETE);
        box(x - 3, 1, z - 1, x + 2, 1, z + 1, Material.DARK_OAK_PLANKS);
        box(x + 4, 2, z - 1, x + 4, 4, z + 1, Material.CYAN_STAINED_GLASS);
        box(x + 4, 5, z - 1, x + 4, 5, z + 1, Material.YELLOW_CONCRETE);
    }

    private void kiosk(int x, int z, Material accent) {
        // A shallow 13x7 footprint fits the pocket between the district sidewalk and nearby lots.
        box(x - 5, 0, z - 3, x + 5, 0, z + 3, Material.DEEPSLATE_TILES);
        box(x - 5, 1, z - 3, x + 5, 4, z - 3, Material.GRAY_CONCRETE);
        box(x - 5, 1, z + 3, x + 5, 4, z + 3, Material.GRAY_CONCRETE);
        box(x - 5, 1, z - 3, x - 5, 4, z + 3, Material.GRAY_CONCRETE);
        box(x + 5, 1, z - 3, x + 5, 4, z + 3, Material.GRAY_CONCRETE);
        box(x - 4, 2, z - 3, x + 4, 3, z - 3, Material.CYAN_STAINED_GLASS);
        box(x - 6, 5, z - 3, x + 6, 5, z + 3, accent);
        box(x - 2, 1, z - 1, x + 2, 1, z + 1, Material.SPRUCE_PLANKS);
        box(x - 1, 2, z - 1, x + 1, 3, z - 1, Material.SEA_LANTERN);
    }

    private void smallHome(int x1, int z1, int x2, int z2,
                           Material wall, Material roof, Material trim, int variant) {
        box(x1, 0, z1, x2, 0, z2, Material.SMOOTH_STONE);
        box(x1 + 1, 1, z1 + 1, x2 - 1, 1, z2 - 1, Material.SPRUCE_PLANKS);
        box(x1 + 1, 2, z1 + 1, x2 - 1, 5, z1 + 1, wall);
        box(x1 + 1, 2, z2 - 1, x2 - 1, 5, z2 - 1, wall);
        box(x1 + 1, 2, z1 + 1, x1 + 1, 5, z2 - 1, wall);
        box(x2 - 1, 2, z1 + 1, x2 - 1, 5, z2 - 1, wall);
        for (int wx : new int[]{x1 + 3, x2 - 4}) {
            box(wx, 3, z1 + 1, wx + 1, 4, z1 + 1, Material.GLASS);
            box(wx, 3, z2 - 1, wx + 1, 4, z2 - 1, Material.GLASS);
        }
        int mid = (x1 + x2) / 2;
        box(mid - 1, 2, z1 + 1, mid + 1, 4, z1 + 1, Material.AIR);
        box(x1 + 2, 1, z1 - 1, x2 - 2, 1, z1, trim);
        for (int inset = 0; inset <= 3; inset++)
            box(x1 + inset, 6 + inset, z1 + inset, x2 - inset, 6 + inset, z2 - inset, roof);
        box(x1 + 2, 2, z2 - 2, x1 + 2, 5, z2 - 2, trim);
        if (variant % 2 == 0) {
            box(x1 + 2, 1, z2 - 3, x1 + 4, 1, z2 - 2, Material.OAK_LEAVES);
            box(x2 - 4, 1, z1 + 3, x2 - 2, 1, z1 + 5, Material.MOSS_BLOCK);
        } else {
            box(x1 + 2, 6, z2 - 2, x1 + 4, 8, z2 - 2, Material.BRICKS);
            box(x2 - 4, 2, z1 + 2, x2 - 2, 2, z1 + 4, Material.FLOWER_POT);
        }
    }
}
