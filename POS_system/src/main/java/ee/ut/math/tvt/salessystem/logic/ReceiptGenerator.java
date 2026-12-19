package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.format.DateTimeFormatter;

/** Builds the text of a receipt for a completed purchase. */
public class ReceiptGenerator {

    private static final Logger log = LogManager.getLogger(ReceiptGenerator.class);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String SEPARATOR = "----------------------------------------";

    public String createReceipt(Purchase purchase) {
        if (purchase == null) {
            throw new IllegalArgumentException("Purchase must not be null");
        }
        StringBuilder receipt = new StringBuilder();
        receipt.append("RECEIPT\n");
        receipt.append("Purchase no: ").append(purchase.getId() == null ? "-" : purchase.getId()).append("\n");
        receipt.append("Date: ").append(purchase.getDate().format(DATE_FORMAT))
                .append("  Time: ").append(purchase.getTime().format(TIME_FORMAT)).append("\n");
        receipt.append(SEPARATOR).append("\n");
        for (SoldItem item : purchase.getItems()) {
            receipt.append(String.format("%-18s %3d x %7s = %8s%n",
                    item.getName(),
                    item.getQuantity(),
                    MoneyCalculator.format(item.getPrice()),
                    MoneyCalculator.format(item.getSum())));
        }
        receipt.append(SEPARATOR).append("\n");
        receipt.append("TOTAL: ").append(MoneyCalculator.format(purchase.getTotal())).append("\n");

        log.debug("Receipt created for purchase {} with {} items", purchase.getId(), purchase.getItems().size());
        return receipt.toString();
    }
}