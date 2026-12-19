package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.access.AppView;
import ee.ut.math.tvt.salessystem.access.UserSession;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.logic.ShoppingCart;
import ee.ut.math.tvt.salessystem.logic.Warehouse;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    private static final Logger log = LogManager.getLogger(MainController.class);

    private final SalesSystemDAO dao;
    private final Warehouse warehouse;
    private final ShoppingCart shoppingCart;
    private final WarehouseController warehouseController;
    private final UserSession userSession;

    @FXML
    private TabPane tabPane;

    @FXML
    private Tab purchaseTab;

    @FXML
    private Tab stockTab;

    @FXML
    private Tab historyTab;

    @FXML
    private Tab teamTab;

    public MainController(SalesSystemDAO dao,
                          ShoppingCart shoppingCart,
                          WarehouseController warehouseController,
                          UserSession userSession, Warehouse warehouse) {
        this.dao = dao;
        this.shoppingCart = shoppingCart;
        this.warehouseController = warehouseController;
        this.userSession = userSession;
        this.warehouse = warehouse;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            PurchaseController purchaseController =
                    new PurchaseController(dao, shoppingCart, warehouseController, warehouse);

            HistoryController historyController =
                    new HistoryController(dao);

            purchaseTab.setContent(
                    loadControls("PurchaseTab.fxml", purchaseController)
            );

            stockTab.setContent(
                    loadControls("WarehouseTab.fxml", warehouseController)
            );

            historyTab.setContent(
                    loadControls("HistoryTab.fxml", historyController)
            );

            teamTab.setContent(
                    loadControls("TeamTab.fxml", new TeamController())
            );

            setupAccess(purchaseTab, AppView.PURCHASE);
            setupAccess(stockTab, AppView.WAREHOUSE);
            setupAccess(historyTab, AppView.HISTORY);
            setupAccess(teamTab, AppView.TEAM);

            historyTab.setOnSelectionChanged(event -> {
                if (historyTab.isSelected()) {
                    historyController.refresh();
                }
            });

        } catch (IOException e) {
            throw new RuntimeException("Failed to load application views", e);
        }
    }

    private void setupAccess(Tab tab, AppView view) {
        if (!userSession.canAccess(view)) {
            tabPane.getTabs().remove(tab);
        }
    }

    private Node loadControls(String fxml, Initializable controller) throws IOException {
        log.debug("Loading FXML {}", fxml);

        URL resource = getClass().getResource("/ee/ut/math/tvt/salessystem/ui/" + fxml);

        if (resource == null) {
            throw new IllegalArgumentException(fxml + " not found");
        }

        FXMLLoader loader = new FXMLLoader(resource);
        loader.setController(controller);

        return loader.load();
    }
}