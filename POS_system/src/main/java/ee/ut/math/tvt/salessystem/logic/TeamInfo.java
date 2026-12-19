package ee.ut.math.tvt.salessystem.logic;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class TeamInfo {

    private final Properties properties = new Properties();

    public TeamInfo() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("application.properties")) {
            if (input==null) {
                throw new IllegalStateException("application.properties not found");
            }

            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load team information", e);
        }
    }

    public String getTeamName() {
        return properties.getProperty("team.name");
    }

    public String getTeamLeader() {
        return properties.getProperty("team.leader");
    }

    public String getTeamLeaderEmail() {
        return properties.getProperty("team.leader.email");
    }

    public String getTeamMembers() {
        return properties.getProperty("team.members");
    }

    public String getLogoPath() {
        return properties.getProperty("team.logo");
    }
}
