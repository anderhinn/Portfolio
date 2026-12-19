package ee.ut.math.tvt.salessystem.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

/** Exact money calculations, rounded to cents (2 decimals, HALF_UP). */
public final class MoneyCalculator {

    private static final int CENTS = 2;

    private MoneyCalculator() {
        // utility class, no instances
    }

    /** Rounds an amount to 2 decimals, e.g. 1.005 -> 1.01. */
    public static double round(double amount) {
        return toMoney(BigDecimal.valueOf(amount));
    }

    /** Price multiplied by quantity, rounded to cents. */
    public static double lineSum(double price, int quantity) {
        return toMoney(BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(quantity)));
    }

    /** Sum of amounts, rounded to cents. */
    public static double sum(Collection<Double> amounts) {
        BigDecimal total = BigDecimal.ZERO;
        for (double amount : amounts) {
            total = total.add(BigDecimal.valueOf(amount));
        }
        return toMoney(total);
    }

    /** Formats an amount for display, e.g. 3.3 -> "3.30". */
    public static String format(double amount) {
        return BigDecimal.valueOf(amount).setScale(CENTS, RoundingMode.HALF_UP).toPlainString();
    }

    private static double toMoney(BigDecimal value) {
        return value.setScale(CENTS, RoundingMode.HALF_UP).doubleValue();
    }
}