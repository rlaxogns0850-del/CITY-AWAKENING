package kr.cityawakening.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Human-scale site plan for the 448x448 city.
 *
 * Lots are reserved first. Building masses are then centered inside each lot
 * at a deliberately smaller width/depth, leaving room for entrance courts,
 * planting, side access and service space. CityBlueprint only constructs
 * parcels after this plan passes its geometry checks.
 */
final class CitySitePlan {
    record Parcel(String id, String district,
                  int lotX1, int lotZ1, int lotX2, int lotZ2,
                  int massWidth, int massDepth, int floors,
                  String style, String front, int variant) {
        int lotWidth() { return lotX2 - lotX1 + 1; }
        int lotDepth() { return lotZ2 - lotZ1 + 1; }
        int massX1() { return lotX1 + (lotWidth() - massWidth) / 2; }
        int massZ1() { return lotZ1 + (lotDepth() - massDepth) / 2; }
        int massX2() { return massX1() + massWidth - 1; }
        int massZ2() { return massZ1() + massDepth - 1; }
    }

    private record Rect(int x1, int z1, int x2, int z2) {
        boolean overlaps(Rect other) {
            return x1 <= other.x2 && x2 >= other.x1
                && z1 <= other.z2 && z2 >= other.z1;
        }
    }

    private static final List<Rect> ROAD_CORRIDORS = List.of(
        new Rect(-5, -224, 5, 223), new Rect(-224, -5, 223, 5),
        new Rect(-101, -190, -95, 189), new Rect(95, -190, 101, 189),
        new Rect(-190, -101, 189, -95), new Rect(-190, 95, 189, 101),
        new Rect(-147, -184, -145, 183), new Rect(-53, -184, -51, 145),
        new Rect(-53, 181, -51, 183), new Rect(51, -184, 53, 183),
        new Rect(-184, -147, 183, -145), new Rect(-184, -53, 183, -51),
        new Rect(-184, 51, 183, 53), new Rect(-184, 145, 183, 147),
        new Rect(-190, -190, -186, 189), new Rect(186, -190, 190, 189),
        new Rect(-190, -190, 189, -186), new Rect(-190, 186, 189, 190)
    );

    private static final Set<String> STYLES = Set.of(
        "OFFICE", "MUSEUM", "SCHOOL", "LIBRARY", "TRANSIT", "HOSPITAL",
        "LAB", "HOTEL", "RESIDENTIAL", "FIRE_STATION", "ARCADE", "CINEMA",
        "MARKET", "PARKING", "POLICE", "MANSION", "CIVIC", "RESTAURANT"
    );

    private static final List<Parcel> PARCELS = List.of(
        // North-west: financial and heritage quarter.
        new Parcel("nw_finance_spire", "FINANCIAL", -178, -178, -150, -150, 18, 18, 9, "OFFICE", "SOUTH", 0),
        new Parcel("nw_city_museum", "FINANCIAL", -144, -178, -112, -150, 20, 18, 3, "MUSEUM", "EAST", 2),
        new Parcel("nw_roof_garden_flats", "FINANCIAL", -178, -144, -150, -112, 18, 20, 5, "RESIDENTIAL", "NORTH", 1),
        new Parcel("nw_arcade_market", "FINANCIAL", -144, -144, -112, -112, 20, 20, 2, "MARKET", "WEST", 3),

        // North centre: university and transit.
        new Parcel("north_university", "CAMPUS", -88, -178, -54, -148, 20, 19, 4, "SCHOOL", "SOUTH", 2),
        new Parcel("north_library", "CAMPUS", -50, -178, -16, -148, 19, 19, 5, "LIBRARY", "EAST", 1),
        new Parcel("north_transit_exchange", "CAMPUS", 16, -178, 50, -148, 21, 20, 3, "TRANSIT", "WEST", 0),
        new Parcel("north_research_lab", "CAMPUS", 54, -178, 88, -148, 19, 19, 4, "LAB", "SOUTH", 3),

        // North-east: healthcare and business.
        new Parcel("ne_medical_tower", "HEALTH_BUSINESS", 110, -178, 144, -148, 19, 22, 7, "HOSPITAL", "WEST", 2),
        new Parcel("ne_hotel_tower", "HEALTH_BUSINESS", 148, -178, 180, -148, 19, 20, 9, "HOTEL", "SOUTH", 1),
        new Parcel("ne_fire_station", "HEALTH_BUSINESS", 110, -144, 144, -112, 19, 18, 3, "FIRE_STATION", "EAST", 0),
        new Parcel("ne_residential", "HEALTH_BUSINESS", 148, -144, 180, -112, 18, 19, 6, "RESIDENTIAL", "WEST", 3),

        // West midtown: cinema, food and residential streets.
        new Parcel("west_cinema", "WEST_MIDTOWN", -178, -88, -150, -56, 19, 20, 4, "CINEMA", "SOUTH", 3),
        new Parcel("west_food_hall", "WEST_MIDTOWN", -144, -88, -112, -56, 18, 19, 2, "MARKET", "EAST", 1),
        new Parcel("west_parking_deck", "WEST_MIDTOWN", -178, -50, -150, -16, 18, 21, 3, "PARKING", "NORTH", 2),
        new Parcel("west_apartment", "WEST_MIDTOWN", -144, -50, -112, -16, 18, 20, 5, "RESIDENTIAL", "WEST", 0),

        // East midtown: office, hotel and civic security.
        new Parcel("east_office_tower", "EAST_MIDTOWN", 110, -88, 144, -56, 18, 20, 8, "OFFICE", "WEST", 1),
        new Parcel("east_hotel", "EAST_MIDTOWN", 148, -88, 180, -56, 18, 19, 6, "HOTEL", "SOUTH", 0),
        new Parcel("east_market_gallery", "EAST_MIDTOWN", 110, -50, 144, -16, 18, 19, 3, "MARKET", "EAST", 2),
        new Parcel("east_police_hq", "EAST_MIDTOWN", 148, -50, 180, -16, 19, 20, 4, "POLICE", "NORTH", 3),

        // South-west: residential quarter and arts.
        new Parcel("sw_mansion", "RESIDENTIAL", -178, 16, -150, 50, 20, 22, 3, "MANSION", "SOUTH", 0),
        new Parcel("sw_residential_court", "RESIDENTIAL", -144, 16, -112, 50, 18, 20, 4, "RESIDENTIAL", "EAST", 2),
        new Parcel("sw_arts_house", "RESIDENTIAL", -178, 54, -150, 88, 18, 19, 3, "CIVIC", "NORTH", 1),
        new Parcel("sw_townhouse", "RESIDENTIAL", -144, 54, -112, 88, 18, 20, 3, "RESIDENTIAL", "WEST", 3),

        // South centre: civic, culture and food.
        new Parcel("south_civic_hall", "CULTURE", -88, 16, -54, 50, 20, 20, 5, "CIVIC", "SOUTH", 1),
        new Parcel("south_convention_hotel", "CULTURE", -50, 16, -16, 50, 19, 21, 6, "HOTEL", "EAST", 2),
        new Parcel("south_shopping_arcade", "CULTURE", 16, 16, 50, 50, 20, 20, 3, "ARCADE", "WEST", 0),
        new Parcel("south_residence", "CULTURE", 54, 16, 88, 50, 18, 20, 6, "RESIDENTIAL", "NORTH", 3),
        new Parcel("south_fire_station", "CULTURE", -88, 54, -54, 88, 18, 19, 3, "FIRE_STATION", "EAST", 2),
        new Parcel("south_restaurant", "CULTURE", -50, 54, -16, 88, 18, 19, 2, "RESTAURANT", "SOUTH", 0),
        new Parcel("south_tech_office", "CULTURE", 16, 54, 50, 88, 19, 20, 7, "OFFICE", "WEST", 1),
        new Parcel("south_apartment", "CULTURE", 54, 54, 88, 88, 18, 20, 5, "RESIDENTIAL", "NORTH", 2),

        // Southern edge: lower-rise public and research buildings.
        new Parcel("southwest_clinic", "SOUTH_EDGE", -178, 110, -150, 144, 18, 20, 4, "HOSPITAL", "EAST", 1),
        new Parcel("southwest_shops", "SOUTH_EDGE", -144, 110, -112, 144, 18, 19, 2, "MARKET", "SOUTH", 2),
        new Parcel("south_campus_annex", "SOUTH_EDGE", -88, 110, -54, 144, 20, 21, 4, "SCHOOL", "NORTH", 0),
        new Parcel("south_library_annex", "SOUTH_EDGE", -50, 110, -16, 144, 19, 20, 4, "LIBRARY", "WEST", 3),
        new Parcel("southeast_research", "SOUTH_EDGE", 16, 110, 50, 144, 19, 20, 5, "LAB", "EAST", 2),
        new Parcel("southeast_hotel", "SOUTH_EDGE", 54, 110, 88, 144, 18, 21, 6, "HOTEL", "SOUTH", 0)
    );

    private CitySitePlan() { }

    static List<Parcel> parcels() { return PARCELS; }

    static void validate() {
        Set<String> ids = new HashSet<>();
        for (Parcel parcel : PARCELS) {
            if (!ids.add(parcel.id())) throw new IllegalStateException("Duplicate city parcel: " + parcel.id());
            if (parcel.lotX1() < -224 || parcel.lotZ1() < -224
                || parcel.lotX2() > 223 || parcel.lotZ2() > 223
                || parcel.lotX1() > parcel.lotX2() || parcel.lotZ1() > parcel.lotZ2())
                throw new IllegalStateException("City parcel outside 448x448 map: " + parcel.id());
            if (parcel.massWidth() < 16 || parcel.massWidth() > 22
                || parcel.massDepth() < 16 || parcel.massDepth() > 23
                || parcel.massWidth() > parcel.lotWidth() || parcel.massDepth() > parcel.lotDepth())
                throw new IllegalStateException("Invalid human-scale building footprint: " + parcel.id());
            if (parcel.floors() < 2 || parcel.floors() > 9)
                throw new IllegalStateException("Invalid building floor count: " + parcel.id());
            if (!STYLES.contains(parcel.style()) || !Set.of("NORTH", "SOUTH", "EAST", "WEST").contains(parcel.front()))
                throw new IllegalStateException("Unknown architecture profile: " + parcel.id());
            Rect lot = new Rect(parcel.lotX1(), parcel.lotZ1(), parcel.lotX2(), parcel.lotZ2());
            Rect mass = new Rect(parcel.massX1(), parcel.massZ1(), parcel.massX2(), parcel.massZ2());
            for (Rect road : ROAD_CORRIDORS) {
                if (lot.overlaps(road) || mass.overlaps(road))
                    throw new IllegalStateException("Parcel intersects a road corridor: " + parcel.id());
            }
        }

        for (int i = 0; i < PARCELS.size(); i++) {
            Parcel a = PARCELS.get(i);
            Rect lotA = new Rect(a.lotX1(), a.lotZ1(), a.lotX2(), a.lotZ2());
            Rect massA = new Rect(a.massX1(), a.massZ1(), a.massX2(), a.massZ2());
            for (int j = i + 1; j < PARCELS.size(); j++) {
                Parcel b = PARCELS.get(j);
                Rect lotB = new Rect(b.lotX1(), b.lotZ1(), b.lotX2(), b.lotZ2());
                Rect massB = new Rect(b.massX1(), b.massZ1(), b.massX2(), b.massZ2());
                if (lotA.overlaps(lotB) || massA.overlaps(massB))
                    throw new IllegalStateException("City parcel overlap: " + a.id() + " / " + b.id());
            }
        }
        if (PARCELS.size() != 38) throw new IllegalStateException("Expected 38 planned city buildings");
    }
}
