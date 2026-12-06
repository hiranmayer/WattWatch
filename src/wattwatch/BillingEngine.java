
package wattwatch;

/**
 * BillingEngine handles electricity consumption,
 * tariff calculations and high-load detection.
 */
public class BillingEngine {

    // Electricity tariff configuration (illustrative rates)
    private static final double SLAB_1_LIMIT = 100.0;
    private static final double SLAB_2_LIMIT = 200.0;

    private static final double RATE_SLAB_1 = 4.0;
    private static final double RATE_SLAB_2 = 6.0;
    private static final double RATE_SLAB_3 = 8.0;

    private static final double FIXED_CHARGE = 50.0;

    // Power above this value triggers a high-load alert
    public static final double HIGH_LOAD_THRESHOLD = 3000.0;

    /**
     * Converts power consumption into energy (kWh).
     *
     * Formula:
     * Energy = (Power x Time) / 3,600,000
     */
    public static double calculateEnergyKWh(
            double powerWatts, int intervalSeconds) {

        if (!Double.isFinite(powerWatts) || powerWatts < 0
                || intervalSeconds < 0) {
            throw new IllegalArgumentException(
                    "Invalid power or time interval");
        }

        return (powerWatts * intervalSeconds) / 3600000.0;
    }

    /**
     * Calculates the electricity bill using
     * progressive slab-based tariff rates.
     */
    public static double calculateBill(double totalKWh) {

        if (!Double.isFinite(totalKWh) || totalKWh < 0) {
            throw new IllegalArgumentException(
                    "Invalid energy consumption");
        }

        double bill = FIXED_CHARGE;

        if (totalKWh <= SLAB_1_LIMIT) {

            bill += totalKWh * RATE_SLAB_1;

        } else if (totalKWh <= SLAB_2_LIMIT) {

            bill += (SLAB_1_LIMIT * RATE_SLAB_1)
                    + ((totalKWh - SLAB_1_LIMIT) * RATE_SLAB_2);

        } else {

            bill += (SLAB_1_LIMIT * RATE_SLAB_1)
                    + (SLAB_1_LIMIT * RATE_SLAB_2)
                    + ((totalKWh - SLAB_2_LIMIT) * RATE_SLAB_3);
        }

        return Math.round(bill * 100.0) / 100.0;
    }

    /**
     * Checks whether the current power exceeds
     * the configured high-load threshold.
     */
    public static boolean isHighLoad(double powerWatts) {

        if (!Double.isFinite(powerWatts) || powerWatts < 0) {
            throw new IllegalArgumentException("Invalid power reading");
        }

        return powerWatts > HIGH_LOAD_THRESHOLD;
    }
}
