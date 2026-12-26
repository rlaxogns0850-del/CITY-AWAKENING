package kr.cityawakening.core;

/**
 * Deterministic movement tuning for the standalone tactical mobility item.
 * Keeping the velocity profile pure makes its range/vertical impulse testable
 * without starting a Paper server.
 */
final class MobilitySkillPolicy {
    enum Mode { DASH, SPRINT }

    record Motion(double velocityX, double velocityY, double velocityZ,
                  int speedDurationTicks, int speedAmplifier, int slowFallingTicks) { }

    private MobilitySkillPolicy() { }

    static Motion calculate(double directionX, double directionZ,
                            double currentVerticalVelocity, Mode mode) {
        if (!Double.isFinite(directionX) || !Double.isFinite(directionZ)
            || !Double.isFinite(currentVerticalVelocity) || mode == null) {
            throw new IllegalArgumentException("Mobility motion inputs must be finite and mode must be present.");
        }

        double magnitude = Math.hypot(directionX, directionZ);
        double x = magnitude < 1.0E-6 ? 0.0 : directionX / magnitude;
        double z = magnitude < 1.0E-6 ? 1.0 : directionZ / magnitude;

        if (mode == Mode.DASH) {
            // The default mobility action is a horizontal burst, not a jump.
            double impulse = 2.55;
            double vertical = Math.max(0.08, Math.min(0.12, currentVerticalVelocity));
            return new Motion(x * impulse, vertical, z * impulse, 8, 1, 0);
        }

        double vertical = Math.max(0.10, Math.min(0.16, currentVerticalVelocity));
        double impulse = 3.00;
        return new Motion(x * impulse, vertical, z * impulse, 30, 1, 0);
    }
}
