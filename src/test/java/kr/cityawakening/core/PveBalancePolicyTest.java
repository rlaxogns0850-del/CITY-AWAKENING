package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PveBalancePolicyTest {
    @Test void waveFiveIsReducedAndScalesGentlyForParties() {
        assertEquals(8, PveBalancePolicy.waveFiveEnemyCount(1, 8, 1));
        assertEquals(9, PveBalancePolicy.waveFiveEnemyCount(2, 8, 1));
        assertEquals(11, PveBalancePolicy.waveFiveEnemyCount(4, 8, 1));
    }

    @Test void partySizeAndConfigurationAreClampedSafely() {
        assertEquals(8, PveBalancePolicy.waveFiveEnemyCount(0, 8, 1));
        assertEquals(11, PveBalancePolicy.waveFiveEnemyCount(8, 8, 1));
        assertEquals(1, PveBalancePolicy.waveFiveEnemyCount(4, 0, -2));
    }

    @Test void combatMultipliersStayInsideIntendedBounds() {
        assertEquals(1.30, PveBalancePolicy.playerDamageMultiplier(1.30), 0.00001);
        assertEquals(1.0, PveBalancePolicy.playerDamageMultiplier(0.5), 0.00001);
        assertEquals(0.75, PveBalancePolicy.playerDamageTakenMultiplier(0.75), 0.00001);
        assertEquals(0.1, PveBalancePolicy.playerDamageTakenMultiplier(0.0), 0.00001);
        assertEquals(1.0, PveBalancePolicy.playerDamageTakenMultiplier(2.0), 0.00001);
    }
}
