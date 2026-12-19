package ee.ut.math.tvt.salessystem.logic;
import ee.ut.math.tvt.salessystem.access.AppView;
import ee.ut.math.tvt.salessystem.access.Role;
import ee.ut.math.tvt.salessystem.access.UserSession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class RoleAccessTest {

    @Test
    void testCashierAccess() {
        UserSession session = new UserSession();
        session.startSession(Role.CASHIER);

        assertTrue(session.canAccess(AppView.PURCHASE));
        assertFalse(session.canAccess(AppView.WAREHOUSE));
        assertFalse(session.canAccess(AppView.HISTORY));
        assertFalse(session.canAccess(AppView.TEAM));
    }

    @Test
    void testWarehouseManagerAccess() {
        UserSession session = new UserSession();
        session.startSession(Role.WAREHOUSE_MANAGER);

        assertTrue(session.canAccess(AppView.WAREHOUSE));
        assertFalse(session.canAccess(AppView.PURCHASE));
    }

    @Test
    void testAccountantAccess() {
        UserSession session = new UserSession();
        session.startSession(Role.ACCOUNTANT);

        assertTrue(session.canAccess(AppView.HISTORY));
        assertFalse(session.canAccess(AppView.PURCHASE));
    }

    @Test
    void testTeamManagerAccess() {
        UserSession session = new UserSession();
        session.startSession(Role.TEAM_MANAGER);

        assertTrue(session.canAccess(AppView.TEAM));
        assertFalse(session.canAccess(AppView.WAREHOUSE));
    }

    @Test
    void testAdministratorAccess() {
        UserSession session = new UserSession();
        session.startSession(Role.ADMINISTRATOR);

        for (AppView view: AppView.values()) {
            assertTrue(session.canAccess(view));
        }
    }
}

