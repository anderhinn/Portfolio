package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.ui.MoneyTableCell;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ee.ut.math.tvt.salessystem.logic.Warehouse;
import ee.ut.math.tvt.salessystem.SalesSystemException;

import java.net.URL;
import java.util.ResourceBundle;

public class WarehouseController implements Initializable {

    private static final Logger log = LogManager.getLogger(WarehouseController.class);
    private final SalesSystemDAO dao;
    private final Warehouse warehouse;

    @FXML
    private Button addItem;
    @FXML
    private TableView<StockItem> warehouseTableView;
    @FXML
    private TextField barCodeField;
    @FXML
    private TextField quantityField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField priceField;
    @FXML
    private TableColumn<StockItem, Double> priceColumn;

    public WarehouseController(SalesSystemDAO dao) {
        this.dao = dao;
        this.warehouse = new Warehouse(dao);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        priceColumn.setCellFactory(column -> new MoneyTableCell<>());

        barCodeField.focusedProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue) {
                fillProductFieldsByBarcode();
            }
        });

        refreshStockItems();
    }

    @FXML
    public void refreshButtonClicked() {
        log.debug("Warehouse refresh button clicked");
        refreshStockItems();
    }

    public void refresh(){
        refreshStockItems();
    }

    @FXML
    public void toggleStatusButtonClicked() {
        StockItem selected = warehouseTableView.getSelectionModel().getSelectedItem();

        if (selected == null) {
            log.debug("Status change attempted without selecting a product");
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setHeaderText(null);
            alert.setContentText("Please select a product in the table first.");
            alert.showAndWait();
            return;
        }

        try {
            warehouse.toggleStatus(selected.getId());
            log.debug("Product status changed: id={}, status={}", selected.getId(), selected.getStatus());

            refreshStockItems();
        } catch (SalesSystemException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    public void addStockItem() {
        log.debug("Add product button clicked");

        try {
            warehouse.addStockItem(
                    nameField.getText(),
                    barCodeField.getText(),
                    priceField.getText(),
                    quantityField.getText()
            );

            log.debug("Product successfully added to warehouse");
            refreshStockItems();

        } catch (SalesSystemException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String text) {
        log.debug("Product input validation failed: {}", text);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(text);
        alert.showAndWait();
    }

    private void refreshStockItems() {
        warehouseTableView.setItems(FXCollections.observableList(warehouse.getStockItems()));
        warehouseTableView.refresh();
    }

    private void fillProductFieldsByBarcode() {
        String barcodeText = barCodeField.getText().trim();

        if (barcodeText.isEmpty()) {
            return;
        }

        try {
            long barcode = Long.parseLong(barcodeText);
            StockItem item = warehouse.getStockItemById(barcode);

            if (item != null) {
                nameField.setText(item.getName());
                priceField.setText(String.valueOf(item.getPrice()));

                log.debug("Existing product found: id={}", barcode);
            }
        } catch (NumberFormatException e) {
            // Unknown/non-numeric barcode remains editable as before.
            log.debug("Barcode is not a valid number: {}", barcodeText);
        }
    }
}