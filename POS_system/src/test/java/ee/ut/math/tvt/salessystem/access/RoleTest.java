package ee.ut.math.tvt.salessystem.access;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoleTest {

    @Test
    void testFromMenuNumberReturnsCorrectRole() {
        assertEquals(Role.CASHIER, Role.fromMenuNumber(1));
        assertEquals(Role.ADMINISTRATOR, Role.fromMenuNumber(5));
    }

    @Test
    void testFromMenuNumberRejectsZero() {
        assertThrows(IllegalArgumentException.class, () -> Role.fromMenuNumber(0));
    }

    @Test
    void testFromMenuNumberRejectsNumberAboveLastRole() {
        assertThrows(IllegalArgumentException.class, () -> Role.fromMenuNumber(6));
    }

    @Test
    void testFromMenuNumberRejectsNegativeNumber() {
        assertThrows(IllegalArgumentException.class, () -> Role.fromMenuNumber(-1));
    }

    @Test
    void testCashierCanAccessOnlyPurchase() {
        assertTrue(Role.CASHIER.canAccess(AppView.PURCHASE));
        assertFalse(Role.CASHIER.canAccess(AppView.WAREHOUSE));
        assertFalse(Role.CASHIER.canAccess(AppView.HISTORY));
        assertFalse(Role.CASHIER.canAccess(AppView.TEAM));
    }

    @Test
    void testAdministratorCanAccessAllViews() {
        for (AppView view : AppView.values()) {
            assertTrue(Role.ADMINISTRATOR.canAccess(view), "Administrator should access " + view);
        }
    }
}