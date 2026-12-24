package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CitySitePlanTest {
    @Test
    void validatesAllLotsBeforeConstructionAndKeepsMassesHumanScale() {
        assertDoesNotThrow(CitySitePlan::validate);
        assertEquals(38, CitySitePlan.parcels().size());
        for (CitySitePlan.Parcel parcel : CitySitePlan.parcels()) {
            assertTrue(parcel.massWidth() >= 16 && parcel.massWidth() <= 22);
            assertTrue(parcel.massDepth() >= 16 && parcel.massDepth() <= 23);
            assertTrue(parcel.massX1() > parcel.lotX1());
            assertTrue(parcel.massZ1() > parcel.lotZ1());
            assertTrue(parcel.massX2() < parcel.lotX2());
            assertTrue(parcel.massZ2() < parcel.lotZ2());
        }
    }

    @Test
    void theNewBuildingMassesAreSubstantiallyNarrowerThanTheirOldPlots() {
        double averageLotWidth = CitySitePlan.parcels().stream()
            .mapToInt(CitySitePlan.Parcel::lotWidth).average().orElseThrow();
        double averageBuildingWidth = CitySitePlan.parcels().stream()
            .mapToInt(CitySitePlan.Parcel::massWidth).average().orElseThrow();
        assertTrue(averageBuildingWidth <= averageLotWidth * 0.72,
            "At least 28% of the average lot width must remain available for human-scale setbacks.");
    }
}
