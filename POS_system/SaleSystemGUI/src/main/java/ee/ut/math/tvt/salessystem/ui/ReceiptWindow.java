package ee.ut.math.tvt.salessystem.ui;

import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.logic.ReceiptGenerator;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Shows ("prints") the receipt of a purchase in a separate window. */
public class ReceiptWindow {

    private static final Logger log = LogManager.getLogger(ReceiptWindow.class);

    private final ReceiptGenerator receiptGenerator = new ReceiptGenerator();

    public void printReceipt(Purchase purchase) {
        TextArea receiptText = new TextArea(receiptGenerator.createReceipt(purchase));
        receiptText.setEditable(false);
        receiptText.setStyle("-fx-font-family: monospace;");
        receiptText.setPrefColumnCount(45);
        receiptText.setPrefRowCount(15);

        Alert window = new Alert(Alert.AlertType.INFORMATION);
        window.setTitle("Receipt");
        window.setHeaderText(null);
        window.getDialogPane().setContent(receiptText);

        log.debug("Showing receipt for purchase {}", purchase.getId());
        window.showAndWait();
    }
}