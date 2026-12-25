package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobilitySkillPolicyTest {
    @Test
    void normalMobilityIsAForwardBurstWithAlmostNoVerticalLift() {
        MobilitySkillPolicy.Motion motion = MobilitySkillPolicy.calculate(
            0.0, 1.0, 0.0, MobilitySkillPolicy.Mode.LEAP);

        assertEquals(0.0, motion.velocityX(), 1.0E-9);
        assertEquals(0.10, motion.velocityY(), 1.0E-9);
        assertEquals(2.15, motion.velocityZ(), 1.0E-9);
        assertEquals(0, motion.slowFallingTicks());
        assertEquals(8, motion.speedDurationTicks());
    }

    @Test
    void sprintIsFasterHorizontallyAndKeepsItsVerticalHopLow() {
        MobilitySkillPolicy.Motion leap = MobilitySkillPolicy.calculate(
            1.0, 0.0, 0.0, MobilitySkillPolicy.Mode.LEAP);
        MobilitySkillPolicy.Motion sprint = MobilitySkillPolicy.calculate(
            1.0, 0.0, 0.0, MobilitySkillPolicy.Mode.SPRINT);

        assertTrue(Math.hypot(sprint.velocityX(), sprint.velocityZ())
            > Math.hypot(leap.velocityX(), leap.velocityZ()));
        assertEquals(0.12, sprint.velocityY(), 1.0E-9);
        assertEquals(30, sprint.speedDurationTicks());
        assertEquals(1, sprint.speedAmplifier());
        assertEquals(0, sprint.slowFallingTicks());
    }

    @Test
    void sprintPreservesOnlyASmallBoundedUpwardVelocity() {
        MobilitySkillPolicy.Motion high = MobilitySkillPolicy.calculate(
            0.0, 1.0, 4.0, MobilitySkillPolicy.Mode.SPRINT);
        MobilitySkillPolicy.Motion negative = MobilitySkillPolicy.calculate(
            0.0, 1.0, -3.0, MobilitySkillPolicy.Mode.SPRINT);

        assertEquals(0.30, high.velocityY(), 1.0E-9);
        assertEquals(0.12, negative.velocityY(), 1.0E-9);
    }

    @Test
    void directionIsNormalizedAndVerticalLookHasAStableForwardFallback() {
        MobilitySkillPolicy.Motion normalized = MobilitySkillPolicy.calculate(
            10.0, 0.0, 0.0, MobilitySkillPolicy.Mode.SPRINT);
        MobilitySkillPolicy.Motion fallback = MobilitySkillPolicy.calculate(
            0.0, 0.0, 0.0, MobilitySkillPolicy.Mode.LEAP);

        assertEquals(2.55, normalized.velocityX(), 1.0E-9);
        assertEquals(0.0, normalized.velocityZ(), 1.0E-9);
        assertEquals(0.0, fallback.velocityX(), 1.0E-9);
        assertEquals(2.15, fallback.velocityZ(), 1.0E-9);
        assertTrue(Double.isFinite(fallback.velocityY()));
    }

    @Test
    void nonFiniteInputIsRejectedInsteadOfCreatingAnInvalidVelocity() {
        assertThrows(IllegalArgumentException.class, () ->
            MobilitySkillPolicy.calculate(Double.NaN, 0.0, 0.0, MobilitySkillPolicy.Mode.LEAP));
    }
}
