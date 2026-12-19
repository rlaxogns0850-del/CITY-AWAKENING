package kr.cityawakening.core;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Complete coordinate blueprint for the v0.11.0 city rebuild.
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
        POLICE, MANSION, CIVIC, SPORTS, RESTAURANT
    }

    private record Palette(Material wall, Material glass, Material trim,
                           Material accent, Material floor, Material sign) { }

    static List<CityMapBuilder.Cuboid> create() {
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

        // Primary avenues are 11 blocks wide, with a dark asphalt carriageway,
        // curbs and separated pedestrian edges.
        box(-5, 0, -224, 5, 0, 223, Material.BLACK_CONCRETE);
        box(-224, 0, -5, 223, 0, 5, Material.BLACK_CONCRETE);
        box(-7, 0, -224, -6, 0, 223, Material.SMOOTH_STONE);
        box(6, 0, -224, 7, 0, 223, Material.SMOOTH_STONE);
        box(-224, 0, -7, 223, 0, -6, Material.SMOOTH_STONE);
        box(-224, 0, 6, 223, 0, 7, Material.SMOOTH_STONE);
        box(-9, 0, -224, -8, 0, 223, Material.LIGHT_GRAY_CONCRETE);
        box(8, 0, -224, 9, 0, 223, Material.LIGHT_GRAY_CONCRETE);
        box(-224, 0, -9, 223, 0, -8, Material.LIGHT_GRAY_CONCRETE);
        box(-224, 0, 8, 223, 0, 9, Material.LIGHT_GRAY_CONCRETE);

        // District avenues separate the four quadrants without swallowing the lots.
        for (int axis : new int[]{-98, 98}) {
            box(axis - 2, 0, -190, axis + 2, 0, 189, Material.GRAY_CONCRETE);
            box(-190, 0, axis - 2, 189, 0, axis + 2, Material.GRAY_CONCRETE);
            box(axis - 4, 0, -190, axis - 3, 0, 189, Material.SMOOTH_STONE);
            box(axis + 3, 0, -190, axis + 4, 0, 189, Material.SMOOTH_STONE);
            box(-190, 0, axis - 4, 189, 0, axis - 3, Material.SMOOTH_STONE);
            box(-190, 0, axis + 3, 189, 0, axis + 4, Material.SMOOTH_STONE);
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
        // FINANCIAL / HERITAGE NORTH-WEST: sharply different towers, museum and street shops.
        building("nw_finance_spire", -178, -178, -150, -150, 9, Style.OFFICE, Front.SOUTH, 0);
        building("nw_city_museum", -144, -178, -112, -150, 3, Style.MUSEUM, Front.EAST, 2);
        building("nw_roof_garden_flats", -178, -144, -150, -112, 5, Style.RESIDENTIAL, Front.NORTH, 1);
        building("nw_arcade_market", -144, -144, -112, -112, 2, Style.MARKET, Front.WEST, 3);

        // UNIVERSITY AND TRANSIT NORTH-CENTRE.
        building("north_university", -88, -178, -54, -148, 4, Style.SCHOOL, Front.SOUTH, 2);
        building("north_library", -50, -178, -16, -148, 5, Style.LIBRARY, Front.EAST, 1);
        building("north_transit_exchange", 16, -178, 50, -148, 3, Style.TRANSIT, Front.WEST, 0);
        building("north_research_lab", 54, -178, 88, -148, 4, Style.LAB, Front.SOUTH, 3);

        // HEALTH AND BUSINESS NORTH-EAST.
        building("ne_medical_tower", 110, -178, 144, -148, 7, Style.HOSPITAL, Front.WEST, 2);
        building("ne_hotel_tower", 148, -178, 180, -148, 9, Style.HOTEL, Front.SOUTH, 1);
        building("ne_fire_station", 110, -144, 144, -112, 3, Style.FIRE_STATION, Front.EAST, 0);
        building("ne_residential", 148, -144, 180, -112, 6, Style.RESIDENTIAL, Front.WEST, 3);

        // WEST MIDTOWN: cinema, food market, parking and police control.
        building("west_cinema", -178, -88, -150, -56, 4, Style.CINEMA, Front.SOUTH, 3);
        building("west_food_hall", -144, -88, -112, -56, 2, Style.MARKET, Front.EAST, 1);
        building("west_parking_deck", -178, -50, -150, -16, 3, Style.PARKING, Front.NORTH, 2);
        building("west_apartment", -144, -50, -112, -16, 5, Style.RESIDENTIAL, Front.WEST, 0);

        // EAST MIDTOWN: glass offices, civic security and a layered shopping block.
        building("east_office_tower", 110, -88, 144, -56, 8, Style.OFFICE, Front.WEST, 1);
        building("east_hotel", 148, -88, 180, -56, 6, Style.HOTEL, Front.SOUTH, 0);
        building("east_market_gallery", 110, -50, 144, -16, 3, Style.MARKET, Front.EAST, 2);
        building("east_police_hq", 148, -50, 180, -16, 4, Style.POLICE, Front.NORTH, 3);

        // SOUTH-WEST RESIDENTIAL QUARTER: a mansion, family flats and an arts venue.
        building("sw_mansion", -178, 16, -150, 50, 3, Style.MANSION, Front.SOUTH, 0);
        building("sw_residential_court", -144, 16, -112, 50, 4, Style.RESIDENTIAL, Front.EAST, 2);
        building("sw_arts_house", -178, 54, -150, 88, 3, Style.CIVIC, Front.NORTH, 1);
        building("sw_townhouse", -144, 54, -112, 88, 3, Style.RESIDENTIAL, Front.WEST, 3);

        // SOUTH-CENTRE CULTURAL AND COMMERCIAL QUARTER.
        building("south_civic_hall", -88, 16, -54, 50, 5, Style.CIVIC, Front.SOUTH, 1);
        building("south_convention_hotel", -50, 16, -16, 50, 6, Style.HOTEL, Front.EAST, 2);
        building("south_shopping_arcade", 16, 16, 50, 50, 3, Style.ARCADE, Front.WEST, 0);
        building("south_residence", 54, 16, 88, 50, 6, Style.RESIDENTIAL, Front.NORTH, 3);
        building("south_fire_station", -88, 54, -54, 88, 3, Style.FIRE_STATION, Front.EAST, 2);
        building("south_restaurant", -50, 54, -16, 88, 2, Style.RESTAURANT, Front.SOUTH, 0);
        building("south_tech_office", 16, 54, 50, 88, 7, Style.OFFICE, Front.WEST, 1);
        building("south_apartment", 54, 54, 88, 88, 5, Style.RESIDENTIAL, Front.NORTH, 2);

        // SOUTHERN EDGE DISTRICTS: varied lower-rise blocks facing the park/stadium.
        building("southwest_clinic", -178, 110, -150, 144, 4, Style.HOSPITAL, Front.EAST, 1);
        building("southwest_shops", -144, 110, -112, 144, 2, Style.MARKET, Front.SOUTH, 2);
        building("south_campus_annex", -88, 110, -54, 144, 4, Style.SCHOOL, Front.NORTH, 0);
        building("south_library_annex", -50, 110, -16, 144, 4, Style.LIBRARY, Front.WEST, 3);
        building("southeast_research", 16, 110, 50, 144, 5, Style.LAB, Front.EAST, 2);
        building("southeast_hotel", 54, 110, 88, 144, 6, Style.HOTEL, Front.SOUTH, 0);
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
            case CINEMA, SPORTS, MANSION -> 7;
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

            interiorFurniture(x1, z1, x2, z2, fy, style, floor, variant);
            if (style == Style.RESIDENTIAL && floor > 0 && floor % 2 == 1) {
                balcony(x1 + 3, fy + 1, z1 - 1, x1 + 8, p.trim());
                balcony(x2 - 9, fy + 1, z1 - 1, x2 - 4, p.trim());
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
                box(x1 + 5, roof + 1, z1 + 5, x1 + 11, roof + 3, z1 + 10, Material.IRON_BLOCK);
                box(x2 - 11, roof + 1, z2 - 10, x2 - 5, roof + 3, z2 - 5, Material.IRON_BLOCK);
                box(x1 + 6, roof + 4, z1 + 6, x1 + 10, roof + 4, z1 + 9, Material.COPPER_BLOCK);
                box(x2 - 10, roof + 4, z2 - 9, x2 - 6, roof + 4, z2 - 6, Material.COPPER_BLOCK);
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
                for (int bay = 0; bay < 2; bay++) {
                    int bx = x1 + 5 + bay * 12;
                    box(bx, 1, z1, bx + 8, 4, z1, Material.TINTED_GLASS);
                    box(bx + 1, 5, z1, bx + 7, 5, z1, Material.RED_CONCRETE);
                }
                box((x1 + x2) / 2 - 2, roof + 2, (z1 + z2) / 2 - 2,
                    (x1 + x2) / 2 + 2, roof + 5, (z1 + z2) / 2 + 2, Material.RED_CONCRETE);
            }
            case CINEMA, ARCADE -> {
                int mid = (x1 + x2) / 2;
                box(mid - 8, 3, z1, mid + 8, 5, z1, Material.BLACK_CONCRETE);
                box(mid - 7, 4, z1, mid + 7, 4, z1, p.sign());
                for (int bulb = -6; bulb <= 6; bulb += 3)
                    box(mid + bulb, 6, z1, mid + bulb, 6, z1, Material.SEA_LANTERN);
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
            case SPORTS -> new Palette(Material.SMOOTH_QUARTZ, Material.BLUE_STAINED_GLASS, Material.POLISHED_ANDESITE, Material.BLUE_CONCRETE, Material.SMOOTH_STONE, Material.LIGHT_BLUE_CONCRETE);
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
            box(midX - 6, 5, z1, midX + 6, 5, z1, Material.BLACK_CONCRETE);
            box(midX - 5, 6, z1, midX + 5, 6, z1, p.sign());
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

    private void interiorFurniture(int x1, int z1, int x2, int z2, int y, Style style, int floor, int variant) {
        int midX = (x1 + x2) / 2;
        int midZ = (z1 + z2) / 2;
        Material table = (style == Style.MANSION || style == Style.HOTEL || style == Style.RESTAURANT)
            ? Material.DARK_OAK_PLANKS : Material.SMOOTH_STONE;

        if (floor == 0 && style == Style.TRANSIT) {
            // A proper station ticket counter, ticket terminals and separate waiting benches.
            box(x1 + 5, y + 1, z1 + 7, x2 - 5, y + 1, z1 + 8, Material.DARK_OAK_PLANKS);
            box(x1 + 5, y + 2, z1 + 7, x2 - 5, y + 2, z1 + 8, Material.SMOOTH_QUARTZ);
            for (int terminal = x1 + 8; terminal < x2 - 5; terminal += 8) {
                box(terminal, y + 3, z1 + 7, terminal + 1, y + 3, z1 + 7, Material.BLACK_CONCRETE);
                box(terminal, y + 3, z1 + 8, terminal + 1, y + 3, z1 + 8, Material.CYAN_STAINED_GLASS);
            }
            box(x1 + 5, y + 1, z2 - 8, x1 + 12, y + 1, z2 - 7, Material.SPRUCE_PLANKS);
            box(x2 - 12, y + 1, z2 - 8, x2 - 5, y + 1, z2 - 7, Material.SPRUCE_PLANKS);
            box(x1 + 5, y + 2, z2 - 8, x1 + 12, y + 2, z2 - 8, Material.GRAY_CARPET);
            box(x2 - 12, y + 2, z2 - 8, x2 - 5, y + 2, z2 - 8, Material.GRAY_CARPET);
            return;
        }

        switch (style) {
            case SCHOOL -> {
                // Classroom rows, teacher's desk and a full-width chalkboard.
                for (int row = 0; row < 3; row++) {
                    int rz = z1 + 8 + row * 5;
                    box(x1 + 9, y + 1, rz, x1 + 13, y + 1, rz + 1, Material.OAK_PLANKS);
                    box(x1 + 10, y + 2, rz, x1 + 12, y + 2, rz, Material.BOOKSHELF);
                    box(x1 + 17, y + 1, rz, x1 + 21, y + 1, rz + 1, Material.OAK_PLANKS);
                    box(x1 + 18, y + 2, rz, x1 + 20, y + 2, rz, Material.BOOKSHELF);
                }
                box(x1 + 9, y + 1, z2 - 4, x2 - 4, y + 1, z2 - 3, Material.SPRUCE_PLANKS);
                box(x1 + 9, y + 2, z2 - 3, x2 - 4, y + 3, z2 - 3, Material.BLACK_CONCRETE);
                box(midX - 2, y + 1, z1 + 4, midX + 2, y + 1, z1 + 6, Material.DARK_OAK_PLANKS);
            }
            case LIBRARY -> {
                // Tall book stacks leave a clear central reading aisle.
                box(x1 + 8, y + 1, z1 + 7, x1 + 10, y + 3, z2 - 9, Material.BOOKSHELF);
                box(x2 - 10, y + 1, z1 + 7, x2 - 8, y + 3, z2 - 9, Material.BOOKSHELF);
                for (int z = z1 + 10; z < z2 - 10; z += 8) {
                    box(x1 + 13, y + 1, z, x1 + 19, y + 1, z + 1, Material.DARK_OAK_PLANKS);
                    box(x1 + 15, y + 2, z, x1 + 17, y + 2, z, Material.SEA_LANTERN);
                }
                box(midX - 3, y + 1, z1 + 4, midX + 3, y + 1, z1 + 5, Material.SPRUCE_PLANKS);
            }
            case HOSPITAL -> {
                // Nurse station and separated patient beds.
                box(x1 + 9, y + 1, z1 + 6, x2 - 4, y + 1, z1 + 8, Material.SMOOTH_QUARTZ);
                box(x1 + 12, y + 2, z1 + 6, x1 + 14, y + 3, z1 + 6, Material.CYAN_STAINED_GLASS);
                for (int bay = 0; bay < 2; bay++) {
                    int bx = x1 + 10 + bay * 10;
                    box(bx, y + 1, z2 - 10, bx + 4, y + 1, z2 - 7, Material.WHITE_WOOL);
                    box(bx, y + 2, z2 - 10, bx + 4, y + 2, z2 - 10, Material.LIGHT_BLUE_WOOL);
                    box(bx + 1, y + 3, z2 - 9, bx + 3, y + 3, z2 - 8, Material.WHITE_CARPET);
                }
            }
            case CINEMA -> {
                // Projection screen and multiple rows of red theatre seats.
                box(x1 + 9, y + 2, z2 - 3, x2 - 4, y + 4, z2 - 3, Material.WHITE_CONCRETE);
                for (int row = 0; row < 3; row++) {
                    int rz = z1 + 8 + row * 5;
                    for (int seat = x1 + 10; seat < x2 - 5; seat += 5) {
                        box(seat, y + 1, rz, seat + 2, y + 1, rz + 1, Material.RED_WOOL);
                        box(seat, y + 2, rz, seat + 2, y + 2, rz, Material.RED_CONCRETE);
                    }
                }
                box(midX - 2, y + 1, z1 + 4, midX + 2, y + 1, z1 + 5, Material.POLISHED_BASALT);
            }
            case RESTAURANT, MARKET -> {
                // Counter, food display cases and small dining tables.
                box(x1 + 9, y + 1, z1 + 6, x2 - 4, y + 1, z1 + 8, Material.DARK_OAK_PLANKS);
                box(x1 + 9, y + 2, z1 + 6, x2 - 4, y + 2, z1 + 8, Material.SMOOTH_QUARTZ);
                box(x1 + 11, y + 3, z1 + 6, x2 - 6, y + 3, z1 + 6, Material.ORANGE_STAINED_GLASS);
                for (int row = 0; row < 2; row++) {
                    int rz = z1 + 13 + row * 7;
                    for (int tx = x1 + 10; tx < x2 - 7; tx += 9) {
                        box(tx, y + 1, rz, tx + 4, y + 1, rz + 2, table);
                        box(tx + 1, y + 2, rz + 1, tx + 3, y + 2, rz + 1, Material.SEA_LANTERN);
                    }
                }
            }
            case ARCADE -> {
                // Arcade cabinets with alternating bright screens.
                for (int cabinet = 0; cabinet < 3; cabinet++) {
                    int cx = x1 + 9 + cabinet * 7;
                    box(cx, y + 1, z1 + 7, cx + 3, y + 3, z1 + 9, Material.BLACK_CONCRETE);
                    box(cx + 1, y + 2, z1 + 7, cx + 2, y + 2, z1 + 7,
                        cabinet % 2 == 0 ? Material.MAGENTA_CONCRETE : Material.CYAN_CONCRETE);
                    box(cx + 1, y + 1, z1 + 10, cx + 2, y + 1, z1 + 10, Material.YELLOW_CONCRETE);
                }
                box(x1 + 10, y + 1, z2 - 9, x2 - 5, y + 1, z2 - 7, Material.PURPLE_CARPET);
            }
            case POLICE -> {
                // Dispatch desk, evidence shelves and a guarded holding bay.
                box(x1 + 9, y + 1, z1 + 7, x2 - 5, y + 1, z1 + 8, Material.POLISHED_DEEPSLATE);
                box(x1 + 9, y + 2, z1 + 7, x2 - 5, y + 2, z1 + 8, Material.SMOOTH_QUARTZ);
                box(x1 + 10, y + 1, z2 - 10, x1 + 16, y + 2, z2 - 10, Material.IRON_BARS);
                box(x1 + 16, y + 1, z2 - 10, x1 + 16, y + 2, z2 - 6, Material.IRON_BARS);
                box(x1 + 10, y + 1, z2 - 6, x1 + 16, y + 2, z2 - 6, Material.IRON_BARS);
                box(x2 - 9, y + 1, z2 - 10, x2 - 5, y + 3, z2 - 9, Material.BOOKSHELF);
            }
            case FIRE_STATION -> {
                // Equipment lockers and a wide apparatus bay.
                box(x1 + 9, y + 1, z1 + 6, x2 - 4, y + 1, z1 + 10, Material.RED_CONCRETE);
                box(x1 + 9, y + 2, z1 + 6, x2 - 4, y + 2, z1 + 10, Material.TINTED_GLASS);
                for (int locker = x1 + 10; locker < x2 - 6; locker += 5)
                    box(locker, y + 1, z2 - 9, locker + 2, y + 3, z2 - 8, Material.IRON_BLOCK);
            }
            case LAB -> {
                // Lab benches with copper equipment and glass sample cabinets.
                for (int bench = 0; bench < 3; bench++) {
                    int bz = z1 + 8 + bench * 6;
                    box(x1 + 9, y + 1, bz, x2 - 5, y + 1, bz + 2, Material.IRON_BLOCK);
                    box(x1 + 12, y + 2, bz, x1 + 15, y + 2, bz + 2, Material.COPPER_BLOCK);
                    box(x2 - 10, y + 2, bz, x2 - 7, y + 3, bz + 2, Material.LIGHT_BLUE_STAINED_GLASS);
                }
            }
            case MUSEUM, CIVIC -> {
                // Display pedestals, sculpture plinths and a central information desk.
                for (int display = 0; display < 3; display++) {
                    int dx = x1 + 10 + display * 7;
                    box(dx, y + 1, z1 + 9, dx + 3, y + 1, z1 + 12, Material.POLISHED_ANDESITE);
                    box(dx + 1, y + 2, z1 + 10, dx + 2, y + 3, z1 + 11,
                        display % 2 == 0 ? Material.AMETHYST_BLOCK : Material.GOLD_BLOCK);
                }
                box(midX - 5, y + 1, z2 - 8, midX + 5, y + 1, z2 - 6, Material.SPRUCE_PLANKS);
            }
            case HOTEL, MANSION -> {
                // Guest suites and lounge seating.
                for (int suite = 0; suite < 2; suite++) {
                    int sx = x1 + 10 + suite * 9;
                    box(sx, y + 1, z1 + 8, sx + 5, y + 1, z1 + 12, Material.DARK_OAK_PLANKS);
                    box(sx + 1, y + 2, z1 + 9, sx + 4, y + 2, z1 + 11, Material.WHITE_WOOL);
                    box(sx + 1, y + 3, z1 + 9, sx + 4, y + 3, z1 + 9, Material.LIGHT_BLUE_WOOL);
                }
                box(midX - 5, y + 1, z2 - 8, midX + 5, y + 1, z2 - 7, Material.DARK_OAK_PLANKS);
                box(midX - 4, y + 2, z2 - 8, midX + 4, y + 2, z2 - 8, Material.RED_WOOL);
            }
            default -> {
                // Office and residential floors use desks, bookcases and lounge areas.
                if (floor == 0) {
                    box(midX - 5, y + 1, midZ - 5, midX + 5, y + 1, midZ - 4, table);
                    box(midX - 4, y + 2, midZ - 5, midX + 4, y + 2, midZ - 5, Material.SEA_LANTERN);
                    box(midX - 8, y + 1, midZ + 5, midX + 8, y + 1, midZ + 6, Material.SPRUCE_PLANKS);
                } else if (floor % 2 == 1) {
                    for (int lane = x1 + 10; lane < x2 - 7; lane += 9) {
                        box(lane, y + 1, z1 + 7, lane + 3, y + 1, z1 + 9, table);
                        box(lane + 1, y + 2, z1 + 7, lane + 2, y + 2, z1 + 8, Material.BOOKSHELF);
                    }
                } else {
                    box(x1 + 8, y + 1, z2 - 10, x1 + 13, y + 1, z2 - 8, Material.DARK_OAK_PLANKS);
                    box(x2 - 13, y + 1, z1 + 8, x2 - 8, y + 1, z1 + 10, Material.SMOOTH_STONE_SLAB);
                    box(midX - 1, y + 1, midZ - 1, midX + 1, y + 1, midZ + 1,
                        variant % 2 == 0 ? Material.CYAN_CONCRETE : Material.LIME_CONCRETE);
                }
            }
        }
    }

    private void balcony(int x1, int y, int z, int x2, Material trim) {
        box(x1, y, z, x2, y, z + 2, Material.SMOOTH_STONE_SLAB);
        box(x1, y + 1, z, x2, y + 1, z, Material.IRON_BARS);
        box(x1, y + 1, z + 2, x1, y + 1, z + 2, Material.IRON_BARS);
        box(x2, y + 1, z + 2, x2, y + 1, z + 2, Material.IRON_BARS);
        box(x1, y + 2, z, x1, y + 2, z, trim);
        box(x2, y + 2, z, x2, y + 2, z, trim);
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
        busStop(-105, -34);
        busStop(105, -34);
        busStop(-34, 105);
        busStop(34, -105);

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
        box(x - 5, 0, z - 4, x + 5, 0, z + 4, Material.DEEPSLATE_TILES);
        box(x - 5, 1, z - 4, x + 5, 4, z - 4, Material.GRAY_CONCRETE);
        box(x - 5, 1, z + 4, x + 5, 4, z + 4, Material.GRAY_CONCRETE);
        box(x - 5, 1, z - 4, x - 5, 4, z + 4, Material.GRAY_CONCRETE);
        box(x + 5, 1, z - 4, x + 5, 4, z + 4, Material.GRAY_CONCRETE);
        box(x - 4, 2, z - 4, x + 4, 3, z - 4, Material.CYAN_STAINED_GLASS);
        box(x - 6, 5, z - 5, x + 6, 5, z + 5, accent);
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
