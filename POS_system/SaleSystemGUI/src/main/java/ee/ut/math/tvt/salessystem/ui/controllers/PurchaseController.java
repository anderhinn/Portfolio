package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.logic.ShoppingCart;
import ee.ut.math.tvt.salessystem.logic.Warehouse;
import ee.ut.math.tvt.salessystem.ui.MoneyTableCell;
import ee.ut.math.tvt.salessystem.ui.ReceiptWindow;
import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import javafx.collections.transformation.FilteredList;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Encapsulates everything that has to do with the purchase tab (the tab
 * labelled "Point-of-sale" in the menu). Consists of the purchase menu,
 * current purchase dialog and shopping cart table.
 */
public class PurchaseController implements Initializable {

    private static final Logger log = LogManager.getLogger(PurchaseController.class);

    private final Warehouse warehouse;
    private ObservableList<SoldItem> observableItems;
    private FilteredList<SoldItem> filteredList;
    private final SalesSystemDAO dao;
    private final ShoppingCart shoppingCart;
    private final WarehouseController warehouseController;


    @FXML
    private TextField searchField;
    @FXML
    private Button newPurchase;
    @FXML
    private Button submitPurchase;
    @FXML
    private Button cancelPurchase;
    @FXML
    private TextField barCodeField;
    @FXML
    private TextField quantityField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField priceField;
    @FXML
    private Button addItemButton;
    @FXML
    private TableView<SoldItem> purchaseTableView;
    @FXML
    private Label totalSumLabel;
    @FXML
    private TableColumn<SoldItem, Double> priceColumn;
    @FXML
    private TableColumn<SoldItem, Double> sumColumn;

    public PurchaseController(SalesSystemDAO dao, ShoppingCart shoppingCart, WarehouseController warehouseController, Warehouse warehouse) {
        this.dao = dao;
        this.shoppingCart = shoppingCart;
        this.warehouseController = warehouseController;
        this.warehouse = warehouse;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        priceColumn.setCellFactory(column -> new MoneyTableCell<>());
        sumColumn.setCellFactory(column -> new MoneyTableCell<>());

        cancelPurchase.setDisable(true);
        submitPurchase.setDisable(true);

        observableItems = FXCollections.observableArrayList(shoppingCart.getItems());
        filteredList = new FilteredList<>(observableItems);

        purchaseTableView.setItems(filteredList);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredList.setPredicate(item -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }

                return shoppingCart.matchesSearch(item, newValue);
            });
        });

        disableProductField(true);

        this.barCodeField.focusedProperty().addListener(new ChangeListener<Boolean>() {
            @Override
            public void changed(ObservableValue<? extends Boolean> observableValue, Boolean oldPropertyValue, Boolean newPropertyValue) {
                if (!newPropertyValue) {
                    fillInputsBySelectedStockItem();
                }
            }
        });
        this.nameField.focusedProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue) {
                searchStockItemsByName();
            }
        });
    }

    /**
     * Event handler for the <code>new purchase</code> event.
     */
    @FXML
    protected void newPurchaseButtonClicked() {
        log.debug("New sale process started");
        try {
            enableInputs();
        } catch (SalesSystemException e) {
            log.debug("Could not start new sale: {}", e.getMessage());
        }
    }

    /**
     * Event handler for the <code>cancel purchase</code> event.
     */
    @FXML
    protected void cancelPurchaseButtonClicked() {
        log.debug("Sale cancelled");
        try {
            shoppingCart.cancelCurrentPurchase();
            observableItems.setAll(shoppingCart.getItems());
            updateTotalSum();
            disableInputs();
            purchaseTableView.refresh();
        } catch (SalesSystemException e) {
            log.debug("Could not cancel purchase: {}", e.getMessage());
        }
    }

    /**
     * Event handler for the <code>submit purchase</code> event.
     */
    @FXML
    protected void submitPurchaseButtonClicked() {
        ReceiptWindow receiptWindow = new ReceiptWindow();

        try {
            log.debug("Contents of the current basket: {}", shoppingCart.getItems());
            Purchase purchase = shoppingCart.submitCurrentPurchase();
            log.debug("Sale complete");
            warehouseController.refresh();
            if (askToPrintReceipt()) {
                receiptWindow.printReceipt(purchase);
            }
            disableInputs();
            purchaseTableView.refresh();
            observableItems.setAll(shoppingCart.getItems());
            updateTotalSum();
            newPurchaseButtonClicked();
        } catch (SalesSystemException e) {
            log.debug("Purchase not confirmed: {}", e.getMessage());

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private boolean askToPrintReceipt() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Reminder");
        alert.setHeaderText(null);
        alert.setContentText("Do you want to print the receipt?");

        ButtonType yesButton = new ButtonType("Yes");
        ButtonType noButton = new ButtonType("No");

        alert.getButtonTypes().setAll(yesButton, noButton);
        return alert.showAndWait().orElse(noButton) == yesButton;
    }

    // switch UI to the state that allows to proceed with the purchase
    private void enableInputs() {
        resetProductField();
        disableProductField(false);
        cancelPurchase.setDisable(false);
        submitPurchase.setDisable(false);
        newPurchase.setDisable(true);
    }

    // switch UI to the state that allows to initiate new purchase
    private void disableInputs() {
        resetProductField();
        cancelPurchase.setDisable(true);
        submitPurchase.setDisable(true);
        newPurchase.setDisable(false);
        disableProductField(true);
    }

    private void fillInputsBySelectedStockItem() {
        StockItem stockItem = getStockItemByBarcode();
        if (stockItem != null) {
            nameField.setText(stockItem.getName());
            priceField.setText(String.valueOf(stockItem.getPrice()));
        } else {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Invalid barcode");
            alert.setHeaderText(null);
            alert.setContentText("Barcode does not exist");
            alert.showAndWait();
            resetProductField();
        }
    }

    // Search the warehouse for a StockItem with the bar code entered
    // to the barCode textfield.
    private StockItem getStockItemByBarcode() {
        try {
            long code = Long.parseLong(barCodeField.getText());
            return getStockItemById(code);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public StockItem getStockItemById(long id) {
        return warehouse.getStockItemById(id);
    }

    /**
     * Add new item to the cart.
     */
    @FXML
    public void addItemEventHandler() {
        // add chosen item to the shopping cart.
        StockItem stockItem = getStockItemByBarcode();

        if (stockItem != null) {
            String quantityText = quantityField.getText().trim();
            int quantity;
            if (quantityText.isEmpty()) {
                quantity = 1;
            } else {
                try {
                    quantity = Integer.parseInt(quantityText);
                } catch (NumberFormatException e) {
                    log.debug("Invalid quantity entered: {}", quantityText);
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Invalid quantity");
                    alert.setHeaderText(null);
                    alert.setContentText("Quantity must be a whole number");
                    alert.showAndWait();
                    return;
                }
            }
            try {
                shoppingCart.addProduct(stockItem, quantity);
                observableItems.setAll(shoppingCart.getItems());

                purchaseTableView.refresh();
                updateTotalSum();
            } catch (SalesSystemException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText(null);
                alert.setContentText(e.getMessage());
                log.debug("Could not add item: {}", e.getMessage());
                alert.showAndWait();
            }
        }
    }

    /**
     * Sets whether or not the product component is enabled.
     */
    private void disableProductField(boolean disable) {
        this.addItemButton.setDisable(disable);
        this.barCodeField.setDisable(disable);
        this.quantityField.setDisable(disable);
        this.nameField.setDisable(disable);
        this.priceField.setDisable(disable);
    }

    /**
     * Reset dialog fields.
     */
    private void resetProductField() {
        barCodeField.setText("");
        quantityField.setText("1");
        nameField.setText("");
        priceField.setText("");
    }

    private void updateTotalSum() {
        totalSumLabel.setText(MoneyCalculator.format(shoppingCart.getTotal()));
    }

    private void searchStockItemsByName() {
        String name = nameField.getText().trim();

        if (name.isEmpty()) {
            return;
        }

        var items = warehouse.findStockItemsByName(name);

        if (items.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Product search");
            alert.setHeaderText(null);
            alert.setContentText("No products found.");
            alert.showAndWait();
            clearSelectedProduct();
            return;
        }

        if (items.size() == 1) {
            fillInputsByStockItem(items.get(0));
            return;
        }

        // wrap every found product
        var options = items.stream().map(ProductOption::new).toList();

        ChoiceDialog<ProductOption> dialog =
                new ChoiceDialog<>(options.get(0), options);

        dialog.setTitle("Product search");
        dialog.setHeaderText("Several products found");
        dialog.setContentText("Select a product:");

        // fill the form on selection, clear it on Cancel
        dialog.showAndWait().ifPresentOrElse(
                option -> fillInputsByStockItem(option.item()),
                this::clearSelectedProduct);
    }

    private void fillInputsByStockItem(StockItem stockItem) {
        barCodeField.setText(String.valueOf(stockItem.getId()));
        nameField.setText(stockItem.getName());
        priceField.setText(String.valueOf(stockItem.getPrice()));
    }

    // removes the previously selected product; the entered quantity is kept
    private void clearSelectedProduct() {
        barCodeField.setText("");
        nameField.setText("");
        priceField.setText("");
    }

    // controls the text shown for one entry of the product search dialog
    private record ProductOption(StockItem item) {
        @Override
        public String toString() {
            return String.format("Product name: %s, ID: %d, Price: %s Euro",
                    item.getName(), item.getId(), MoneyCalculator.format(item.getPrice()));
        }
    }
}