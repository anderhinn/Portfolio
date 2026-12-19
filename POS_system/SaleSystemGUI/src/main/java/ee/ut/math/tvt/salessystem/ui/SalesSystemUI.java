package ee.ut.math.tvt.salessystem.ui;

import ee.ut.math.tvt.salessystem.access.Role;
import ee.ut.math.tvt.salessystem.access.UserSession;
import ee.ut.math.tvt.salessystem.dao.HibernateSalesSystemDAO;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.logic.ShoppingCart;
import ee.ut.math.tvt.salessystem.logic.StockDataInitializer;
import ee.ut.math.tvt.salessystem.logic.Warehouse;
import ee.ut.math.tvt.salessystem.ui.controllers.MainController;
import ee.ut.math.tvt.salessystem.ui.controllers.WarehouseController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ChoiceDialog;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Optional;

public class SalesSystemUI extends Application {

    private static final Logger log = LogManager.getLogger(SalesSystemUI.class);

    private Warehouse warehouse;
    private SalesSystemDAO dao;

    private final UserSession userSession = new UserSession();

    @Override
    public void start(Stage primaryStage) throws Exception {

        dao = new HibernateSalesSystemDAO();

        warehouse = new Warehouse(dao);

        new StockDataInitializer(dao).initialize();

        ShoppingCart shoppingCart = new ShoppingCart(dao);
        WarehouseController warehouseController = new WarehouseController(dao);

        Optional<Role> selectedRole = askForRole();

        if (selectedRole.isEmpty()) {
            Platform.exit();
            return;
        }

        userSession.startSession(selectedRole.get());

        MainController mainController =
                new MainController(
                        dao,
                        shoppingCart,
                        warehouseController,
                        userSession, warehouse
                );

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("Main.fxml")
        );

        loader.setController(mainController);

        Scene scene = new Scene(loader.load(), 600, 500);

        scene.getStylesheets().add(
                getClass().getResource("DefaultTheme.css").toExternalForm()
        );

        primaryStage.setTitle(
                "Sales system - " + userSession.getCurrentRole()
        );

        primaryStage.setScene(scene);
        primaryStage.show();

        log.info("Salesystem GUI started");
    }

    private Optional<Role> askForRole() {
        ChoiceDialog<Role> dialog =
                new ChoiceDialog<>(Role.CASHIER, Role.values());

        dialog.setTitle("Sales system");
        dialog.setHeaderText("Select your role");
        dialog.setContentText("Role:");

        return dialog.showAndWait();
    }

    @Override
    public void stop() {
        log.info("Salesystem GUI stopped");
    }
}