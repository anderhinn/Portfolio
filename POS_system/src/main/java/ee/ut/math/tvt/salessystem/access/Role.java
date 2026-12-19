package ee.ut.math.tvt.salessystem.access;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** User roles and the views each role can access (access matrix: KAN-96). */
public enum Role {
    CASHIER("Cashier", EnumSet.of(AppView.PURCHASE)),
    WAREHOUSE_MANAGER("Warehouse manager", EnumSet.of(AppView.WAREHOUSE)),
    ACCOUNTANT("Accountant", EnumSet.of(AppView.HISTORY)),
    TEAM_MANAGER("Team manager", EnumSet.of(AppView.TEAM)),
    ADMINISTRATOR("Administrator", EnumSet.allOf(AppView.class));

    private final String displayName;
    private final Set<AppView> accessibleViews;

    Role(String displayName, Set<AppView> accessibleViews) {
        this.displayName = displayName;
        this.accessibleViews = Collections.unmodifiableSet(accessibleViews);
    }

    /** Name shown to the user, e.g. in the role selection at start-up. */
    public String getDisplayName() {
        return displayName;
    }

    public boolean canAccess(AppView view) {
        return accessibleViews.contains(view);
    }

    public Set<AppView> getAccessibleViews() {
        return accessibleViews;
    }

    /** Shows the readable name (e.g. "Cashier") in lists such as the role selection dialog. */
    @Override
    public String toString() {
        return displayName;
    }

    /** Returns the role by its number in the selection menu (1 = first role). */
    public static Role fromMenuNumber(int number) {
        Role[] roles = values();
        if (number < 1 || number > roles.length) {
            throw new IllegalArgumentException("There is no role with number " + number);
        }
        return roles[number - 1];
    }
}