package ee.ut.math.tvt.salessystem.access;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserSessionTest {

    private UserSession session;

    @BeforeEach
    void setUp() {
        session = new UserSession();
    }

    @Test
    void testStartSessionStoresSelectedRole() {
        session.startSession(Role.ACCOUNTANT);

        assertTrue(session.isStarted());
        assertEquals(Role.ACCOUNTANT, session.getCurrentRole());
    }

    @Test
    void testStartSessionWithNullRoleThrows() {
        assertThrows(IllegalArgumentException.class, () -> session.startSession(null));
    }

    @Test
    void testGetCurrentRoleBeforeSelectionThrows() {
        assertThrows(IllegalStateException.class, () -> session.getCurrentRole());
    }

    @Test
    void testNoAccessBeforeRoleIsSelected() {
        for (AppView view : AppView.values()) {
            assertFalse(session.canAccess(view), "No access expected to " + view);
        }
    }

    @Test
    void testAccessFollowsSelectedRole() {
        session.startSession(Role.WAREHOUSE_MANAGER);

        assertTrue(session.canAccess(AppView.WAREHOUSE));
        assertFalse(session.canAccess(AppView.PURCHASE));
    }
}