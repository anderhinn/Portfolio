package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReceiptGeneratorTest {

    private final ReceiptGenerator generator = new ReceiptGenerator();

    /** Milk 3 x 1.10 = 3.30, Bread 2 x 0.85 = 1.70, total 5.00 */
    private Purchase createPurchase() {
        StockItem milk = new StockItem(1L, "Milk", "", 1.10, 10);
        StockItem bread = new StockItem(2L, "Bread", "", 0.85, 5);
        return new Purchase(List.of(new SoldItem(milk, 3), new SoldItem(bread, 2)));    }

    @Test
    void testReceiptContainsAllItemNames() {
        String receipt = generator.createReceipt(createPurchase());

        assertTrue(receipt.contains("Milk"));
        assertTrue(receipt.contains("Bread"));
    }

    @Test
    void testReceiptShowsLineSumsWithTwoDecimals() {
        String receipt = generator.createReceipt(createPurchase());

        assertTrue(receipt.contains("3.30"), "Milk line sum");
        assertTrue(receipt.contains("1.70"), "Bread line sum");
    }

    @Test
    void testReceiptShowsTotal() {
        String receipt = generator.createReceipt(createPurchase());

        assertTrue(receipt.contains("TOTAL: 5.00"));
    }

    @Test
    void testReceiptShowsPurchaseDate() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));

        String receipt = generator.createReceipt(createPurchase());

        assertTrue(receipt.contains("Date: " + today));
    }

    @Test
    void testReceiptWithoutIdShowsDash() {
        String receipt = generator.createReceipt(createPurchase());

        assertTrue(receipt.contains("Purchase no: -"));
    }

    @Test
    void testNullPurchaseIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> generator.createReceipt(null));
    }
}