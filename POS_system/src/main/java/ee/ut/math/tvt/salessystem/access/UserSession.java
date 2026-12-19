package ee.ut.math.tvt.salessystem.access;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Keeps the role selected for the current run of the application. */
public class UserSession {

    private static final Logger log = LogManager.getLogger(UserSession.class);

    private Role currentRole;

    public void startSession(Role role) {
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null");
        }
        this.currentRole = role;
        log.info("Session started with role {}", role);
    }

    public boolean isStarted() {
        return currentRole != null;
    }

    public Role getCurrentRole() {
        if (currentRole == null) {
            throw new IllegalStateException("No role has been selected");
        }
        return currentRole;
    }

    public boolean canAccess(AppView view) {
        boolean allowed = isStarted() && currentRole.canAccess(view);
        log.debug("Access check: role={}, view={}, allowed={}", currentRole, view, allowed);
        return allowed;
    }
}