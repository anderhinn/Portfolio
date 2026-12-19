package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.logic.PurchaseHistory;
import ee.ut.math.tvt.salessystem.ui.MoneyTableCell;
import ee.ut.math.tvt.salessystem.ui.ReceiptWindow;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * Encapsulates everything that has to do with the purchase tab (the tab
 * labelled "History" in the menu).
 */
public class HistoryController implements Initializable {

    private static final Logger log = LogManager.getLogger(HistoryController.class);
    private final PurchaseHistory purchaseHistory;
    private final ReceiptWindow receiptWindow = new ReceiptWindow();
    private List<Purchase> currentPurchases = new ArrayList<>();
    private int currentPage = 0;

    @FXML
    private TableView<Purchase> historyTableView;
    @FXML
    private TableView<SoldItem> historySoldItemInfo;
    @FXML
    private TableColumn<Purchase, Double> totalColumn;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;
    @FXML
    private Label pageLabel;

    public HistoryController(SalesSystemDAO dao) {
        this.purchaseHistory = new PurchaseHistory(dao);
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        log.debug("History tab initialized");
        totalColumn.setCellFactory(column -> new MoneyTableCell<>());

        historyTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldPurchase, newPurchase) -> {
            if (newPurchase != null) {
                showSoldItems(newPurchase);
            }
        });
        refreshHistoryItems();
    }

    public void refresh() {
        refreshHistoryItems();
    }

    @FXML
    public void applyDateFilter() {
        log.debug("Filter button clicked");
        try {
            List<Purchase> filtered = purchaseHistory.filterByDateRange(
                    startDatePicker.getValue(),
                    endDatePicker.getValue()
            );
            showPurchases(filtered);
        } catch (SalesSystemException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    public void showAllButtonClicked() {
        log.debug("Show all button clicked");
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        refreshHistoryItems();
    }

    @FXML
    protected void showLastPurchases() {
        log.debug("Show last 10 purchases button clicked");
        List<Purchase> lastPurchases = purchaseHistory.getLastPurchases();
        ObservableList<Purchase> observablePurchases =
                FXCollections.observableArrayList(lastPurchases);
        historyTableView.setItems(observablePurchases);
    }

    @FXML
    public void nextPage() {
        log.debug("Next page clicked");
        currentPage++;
        showPage();
    }

    @FXML
    public void previousPage() {
        log.debug("Previous page clicked");
        currentPage--;
        showPage();
    }

    @FXML
    public void reprintReceipt() {
        Purchase selected = historyTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            log.debug("Reprint clicked without a selected purchase");
            showInfo("Select a purchase in the table to reprint its receipt");
            return;
        }
        log.debug("Reprinting receipt for purchase {}", selected.getId());
        receiptWindow.printReceipt(selected);
    }

    @FXML
    public void showSoldItems(Purchase purchase) {
        Purchase selected = historyTableView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            historySoldItemInfo.setItems(FXCollections.observableArrayList(purchase.getItems()));
        }
    }

    private void showInfo(String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Reprint receipt");
        alert.setHeaderText(null);
        alert.setContentText(text);
        alert.showAndWait();
    }

    private void showPage() {
        List<Purchase> page = purchaseHistory.getPage(currentPurchases, currentPage);
        historyTableView.setItems(FXCollections.observableList(page));
        historyTableView.refresh();
        int pageCount = purchaseHistory.getPageCount(currentPurchases);
        pageLabel.setText("Page " + (currentPage + 1) + " of " + pageCount);
        previousButton.setDisable(currentPage == 0);
        nextButton.setDisable(currentPage == pageCount - 1);
    }

    private void showPurchases(List<Purchase> purchases) {
        currentPurchases = purchases;
        currentPage = 0;
        showPage();
    }

    private void refreshHistoryItems() {
        showPurchases(purchaseHistory.getPurchases());
    }

    private void showError(String text) {
        log.debug("History filter failed: {}", text);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(text);
        alert.showAndWait();
    }
}