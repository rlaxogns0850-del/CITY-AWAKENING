package kr.cityawakening.core;

/** Central policy for player-versus-player damage during a live match. */
final class MatchCombatPolicy {
    private MatchCombatPolicy() {}

    static boolean canDamage(boolean matchActive,
                             boolean attackerParticipant,
                             boolean victimParticipant,
                             boolean friendlyFire,
                             boolean attackerDowned,
                             boolean victimDowned,
                             boolean selfDamage) {
        return matchActive
            && attackerParticipant
            && victimParticipant
            && !friendlyFire
            && !attackerDowned
            && !victimDowned
            && !selfDamage;
    }
}
