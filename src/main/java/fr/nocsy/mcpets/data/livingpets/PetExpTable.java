package fr.nocsy.mcpets.data.livingpets;

public class PetExpTable {

    private static double baseExp = 50.0;
    private static double exponent = 1.45;
    private static double linearModifier = 25.0;

    public static void configure(double base, double exp, double linear) {
        baseExp = base > 0 ? base : 50.0;
        exponent = exp > 0 ? exp : 1.45;
        linearModifier = linear >= 0 ? linear : 25.0;
    }

    /**
     * Get the experience required to level up from currentLevel to currentLevel + 1
     */
    public static double getExpForNextLevel(int currentLevel) {
        if (currentLevel < 1) currentLevel = 1;
        // Formula: BaseExp * (Level ^ Exponent) + LinearModifier * Level
        double val = baseExp * Math.pow(currentLevel, exponent) + (linearModifier * currentLevel);
        return Math.max(10.0, Math.round(val));
    }

    /**
     * Calculate total cumulative experience required to reach targetLevel from level 1
     */
    public static double getTotalExpToReach(int targetLevel) {
        if (targetLevel <= 1) return 0.0;
        double total = 0;
        for (int l = 1; l < targetLevel; l++) {
            total += getExpForNextLevel(l);
        }
        return total;
    }

    /**
     * Determine level (1..maxLevel) reached from a total cumulative experience
     */
    public static int getLevelFromTotalExp(double totalExp, int maxLevel) {
        if (totalExp <= 0) return 1;
        double accumulated = 0;
        for (int l = 1; l < maxLevel; l++) {
            double req = getExpForNextLevel(l);
            if (accumulated + req > totalExp) {
                return l;
            }
            accumulated += req;
        }
        return maxLevel;
    }
}
