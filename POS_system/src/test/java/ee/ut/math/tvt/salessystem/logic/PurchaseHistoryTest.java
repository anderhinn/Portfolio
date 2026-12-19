package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.InMemorySalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PurchaseHistoryTest {

    private final InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
    private final PurchaseHistory history = new PurchaseHistory(dao);

    @Test
    void findPurchasesReturnsPurchaseAfterSubmit() {
        // Arrange
        ShoppingCart cart = new ShoppingCart(dao);
        StockItem item = dao.findStockItem(1L);

        // Act
        cart.addItem(new SoldItem(item, 2));
        cart.submitCurrentPurchase();

        // Assert
        List<Purchase> purchases = dao.findPurchases();
        assertEquals(1, purchases.size());
        assertEquals(22.0, purchases.get(0).getTotal(), 0.001);
    }

    @Test
    void filterIncludesBoundaryDaysAndExcludesOutside() {
        // Arrange
        savePurchaseOn(LocalDate.of(2026, 10, 31)); // before period
        savePurchaseOn(LocalDate.of(2026, 11, 1));  // first day
        savePurchaseOn(LocalDate.of(2026, 11, 15)); // middle
        savePurchaseOn(LocalDate.of(2026, 11, 30)); // last day
        savePurchaseOn(LocalDate.of(2026, 12, 1));  // after period

        // Act
        List<Purchase> result = history.filterByDateRange(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)
        );

        // Assert
        assertEquals(3, result.size());
        assertEquals(LocalDate.of(2026, 11, 30), result.get(0).getDate());
        assertEquals(LocalDate.of(2026, 11, 1), result.get(2).getDate());
    }

    @Test
    void filterThrowsWhenStartIsAfterEnd() {
        assertThrows(
                SalesSystemException.class,
                () -> history.filterByDateRange(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1))
        );
    }

    @Test
    void filterThrowsWhenDateIsMissing() {
        assertThrows(
                SalesSystemException.class,
                () -> history.filterByDateRange(null, LocalDate.of(2026, 11, 30))
        );
    }

    @Test
    void lastPageContainsRemainingPurchases() {
        // Arrange
        for (int i = 0; i < 25; i++) {
            savePurchaseOn(LocalDate.of(2026, 11, 1));
        }

        // Act
        List<Purchase> lastPage = history.getPage(dao.findPurchases(), 2);

        // Assert
        assertEquals(5, lastPage.size());
    }

    @Test
    void pageCountRoundsUpForIncompleteLastPage() {
        // Arrange
        for (int i = 0; i < 25; i++) {
            savePurchaseOn(LocalDate.of(2026, 11, 1));
        }

        // Act
        int pages = history.getPageCount(dao.findPurchases());

        // Assert
        assertEquals(3, pages);
    }

    @Test
    void getPageThrowsWhenPageDoesNotExist() {
        // Arrange
        for (int i = 0; i < 25; i++) {
            savePurchaseOn(LocalDate.of(2026, 11, 1));
        }

        // Act + Assert
        assertThrows(
                SalesSystemException.class,
                () -> history.getPage(dao.findPurchases(), 3)
        );
    }



    private void savePurchaseOn(LocalDate date) {
        StockItem item = dao.findStockItem(1L);
        dao.savePurchase(new Purchase(List.of(new SoldItem(item, 1)), date));
    }

    @Test
    void findLastPurchasesReturnsLastTen() {
        for (int i = 1; i <= 15; i++) {
            savePurchaseOn(LocalDate.of(2026, 11, i));
        }

        List<Purchase> result = dao.findLastPurchases(10);

        assertEquals(10, result.size());

        // Newest purchase should be first
        assertEquals(LocalDate.of(2026, 11, 15), result.get(0).getDate());

        // Tenth newest
        assertEquals(LocalDate.of(2026, 11, 6), result.get(9).getDate());
    }

    @Test
    void findPurchasesBetweenReturnsCorrectPurchases() {
        savePurchaseOn(LocalDate.of(2026, 10, 31));
        savePurchaseOn(LocalDate.of(2026, 11, 1));
        savePurchaseOn(LocalDate.of(2026, 11, 15));
        savePurchaseOn(LocalDate.of(2026, 11, 30));
        savePurchaseOn(LocalDate.of(2026, 12, 1));

        List<Purchase> result = dao.findPurchasesBetween(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)
        );

        assertEquals(3, result.size());

        // Check that both boundaries are included
        assertEquals(LocalDate.of(2026, 11, 30), result.get(0).getDate());
        assertEquals(LocalDate.of(2026, 11, 15), result.get(1).getDate());
        assertEquals(LocalDate.of(2026, 11, 1), result.get(2).getDate());
    }

    // KAN-196: "rc" in the CLI must print the newest purchase
    @Test
    void getLastPurchaseReturnsNewestPurchase() {
        savePurchaseOn(LocalDate.of(2026, 11, 1));
        savePurchaseOn(LocalDate.of(2026, 11, 10));
        savePurchaseOn(LocalDate.of(2026, 11, 20));

        assertEquals(LocalDate.of(2026, 11, 20), history.getLastPurchase().getDate());
    }

    @Test
    void getLastPurchaseReturnsNullWhenNoPurchases() {
        assertNull(history.getLastPurchase());
    }
}