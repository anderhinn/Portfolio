package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.logic.TeamInfo;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URL;
import java.util.ResourceBundle;

public class TeamController implements Initializable {
    private static final Logger log = LogManager.getLogger(TeamController.class);

    @FXML
    private Label teamNameLabel;

    @FXML
    private Label teamleaderLabel;

    @FXML
    private Label emailLabel;

    @FXML
    private Label membersLabel;

    @FXML
    private ImageView logoImageView;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            TeamInfo teamInfo = new TeamInfo();

            teamNameLabel.setText(teamInfo.getTeamName());
            teamleaderLabel.setText(teamInfo.getTeamLeader());
            emailLabel.setText(teamInfo.getTeamLeaderEmail());
            membersLabel.setText(teamInfo.getTeamMembers());
            membersLabel.setWrapText(true);

            String logoPath = teamInfo.getLogoPath();

            URL logoUrl = (logoPath != null)
                    ? getClass().getClassLoader().getResource(logoPath)
                    : null;

            if (logoUrl != null) {
                logoImageView.setImage(new Image(logoUrl.toExternalForm()));
            } else {
                log.error("Team logo not found: {}", logoPath);
            }
        } catch (IllegalStateException e) {
            log.error("Failed to load team information", e);
        }
    }
}