package ee.ut.math.tvt.salessystem.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoneyCalculatorTest {

    @Test
    void testSumOfPointOneAndPointTwoIsExact() {
        // plain double gives 0.30000000000000004
        assertEquals(0.3, MoneyCalculator.sum(List.of(0.1, 0.2)));
    }

    @Test
    void testLineSumIsExact() {
        // plain double gives 3.3000000000000003
        assertEquals(3.3, MoneyCalculator.lineSum(1.10, 3));
    }

    @Test
    void testRoundHalfUp() {
        assertEquals(1.01, MoneyCalculator.round(1.005));
        assertEquals(2.0, MoneyCalculator.round(1.999));
        assertEquals(2.0, MoneyCalculator.round(2.004));
    }

    @Test
    void testSumOfEmptyListIsZero() {
        assertEquals(0.0, MoneyCalculator.sum(List.of()));
    }

    @Test
    void testFormatAlwaysShowsTwoDecimals() {
        assertEquals("3.30", MoneyCalculator.format(3.3));
        assertEquals("2.00", MoneyCalculator.format(2));
        assertEquals("0.00", MoneyCalculator.format(0));
    }
}