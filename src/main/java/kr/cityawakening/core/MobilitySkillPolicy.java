package kr.cityawakening.core;

/**
 * Deterministic movement tuning for the standalone tactical mobility item.
 * Keeping the velocity profile pure makes its range/vertical impulse testable
 * without starting a Paper server.
 */
final class MobilitySkillPolicy {
    enum Mode { LEAP, SPRINT }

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

        if (mode == Mode.LEAP) {
            double impulse = 2.15;
            double vertical = Math.max(0.10, Math.min(0.22, currentVerticalVelocity));
            return new Motion(x * impulse, vertical, z * impulse, 8, 1, 0);
        }

        double vertical = Math.max(0.12, Math.min(0.30, currentVerticalVelocity));
        double impulse = 2.05;
        return new Motion(x * impulse, vertical, z * impulse, 30, 1, 0);
    }
}
