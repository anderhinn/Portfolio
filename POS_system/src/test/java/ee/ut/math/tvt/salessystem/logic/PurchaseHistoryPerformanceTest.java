package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.dao.HibernateSalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * KAN-142 / KAN-195: purchase history (last 10, between dates) must load within 1 second.
 * Uses an in-memory HSQLDB, so no "gradlew hsql" is needed and the real POS database is not touched.
 */
class PurchaseHistoryPerformanceTest {

    private static final int PURCHASE_COUNT = 100;
    private static final double MAX_LOAD_MS = 1000.0;
    private static final LocalDate PURCHASE_DATE = LocalDate.of(2026, 11, 1);

    private HibernateSalesSystemDAO dao;

    @BeforeEach
    void setUp() {
        dao = new HibernateSalesSystemDAO(Map.of(
                // database inside the test process instead of the server started by "gradlew hsql"
                "jakarta.persistence.jdbc.url", "jdbc:hsqldb:mem:perftest",
                // fresh tables for every test, dropped when the DAO is closed
                "hibernate.hbm2ddl.auto", "create-drop"));
        new StockDataInitializer(dao).initialize();
    }

    @AfterEach
    void tearDown() {
        dao.close();
    }

    @Test
    void purchaseHistoryLoadsWithinOneSecond() {
        savePurchases(dao.findStockItem(1L));

        long start = System.nanoTime();
        List<Purchase> last = dao.findLastPurchases(10);
        double lastMs = (System.nanoTime() - start) / 1_000_000.0;

        start = System.nanoTime();
        List<Purchase> between = dao.findPurchasesBetween(PURCHASE_DATE, PURCHASE_DATE.plusDays(29));
        double betweenMs = (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("Last 10: " + lastMs + " ms, between dates: " + betweenMs + " ms");

        assertEquals(10, last.size());
        assertEquals(PURCHASE_COUNT, between.size());
        assertTrue(lastMs < MAX_LOAD_MS, "Last 10 purchases loaded in " + lastMs + " ms");
        assertTrue(betweenMs < MAX_LOAD_MS, "Purchases between dates loaded in " + betweenMs + " ms");
    }

    // Saves purchases the same way as ShoppingCart.submitCurrentPurchase:
    // sold items first, then the purchase, all in one transaction
    private void savePurchases(StockItem item) {
        dao.beginTransaction();
        for (int i = 0; i < PURCHASE_COUNT; i++) {
            SoldItem soldItem = new SoldItem(item, 1);
            dao.saveSoldItem(soldItem);
            List<SoldItem> items = new ArrayList<>();
            items.add(soldItem);
            dao.savePurchase(new Purchase(items, PURCHASE_DATE));
        }
        dao.commitTransaction();
    }
}