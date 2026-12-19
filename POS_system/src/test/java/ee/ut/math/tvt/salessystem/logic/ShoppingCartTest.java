package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.InMemorySalesSystemDAO;
import ee.ut.math.tvt.salessystem.dao.RecordingSalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ShoppingCartTest {
    @Test
    void stockQuantityDecreasesAfterPurchase() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);


        StockItem stockItem = dao.findStockItem(1L);
        assertEquals(5, stockItem.getQuantity());

        cart.addItem(new SoldItem(stockItem, 2));
        cart.submitCurrentPurchase();

        assertEquals(3, dao.findStockItem(1L).getQuantity());
    }

    @Test
    void discontinuedProductCannotBeAdded() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);
        stockItem.toggleStatus();


        assertThrows(
                SalesSystemException.class,
                () -> cart.addItem(new SoldItem(stockItem, 1))
        );
    }

    @Test
    void invalidQuantity() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        assertThrows(
                SalesSystemException.class,
                () -> cart.addItem(new SoldItem(stockItem, 6))
        );
    }

    @Test
    void duplicateItemMerging() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem1 = dao.findStockItem(1L);
        StockItem stockItem2 = dao.findStockItem(1L);

        cart.addItem(new SoldItem(stockItem1, 2));
        cart.addItem(new SoldItem(stockItem2, 3));

        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void totalSumCalculations() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem1 = dao.findStockItem(1L);
        StockItem stockItem2 = dao.findStockItem(2L);



        cart.addItem(new SoldItem(stockItem1, 2));
        cart.addItem(new SoldItem(stockItem2, 3));

        assertEquals(2, cart.getItems().size());
        assertEquals(46.0, (cart.getItems().get(0).getPrice() * cart.getItems().get(0).getQuantity()) + (cart.getItems().get(1).getPrice()*cart.getItems().get(1).getQuantity()));
    }

    @Test
    void sumForEachProduct() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem1 = dao.findStockItem(1L);



        cart.addItem(new SoldItem(stockItem1, 5));


        assertEquals(1, cart.getItems().size());
        assertEquals(55.0, (cart.getItems().get(0).getPrice() * cart.getItems().get(0).getQuantity()));
    }

    // KAN-199: zero or negative quantity is rejected and the cart stays empty
    @Test
    void zeroOrNegativeQuantityCannotBeAdded() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);
        StockItem stockItem = dao.findStockItem(1L);

        assertThrows(SalesSystemException.class, () -> cart.addItem(new SoldItem(stockItem, 0)));
        assertThrows(SalesSystemException.class, () -> cart.addItem(new SoldItem(stockItem, -5)));
        assertTrue(cart.getItems().isEmpty());
    }

    // KAN-199: a negative amount must not reduce a line that is already in the cart
    @Test
    void negativeQuantityDoesNotChangeExistingLine() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);
        StockItem stockItem = dao.findStockItem(1L);

        cart.addItem(new SoldItem(stockItem, 2));
        assertThrows(SalesSystemException.class, () -> cart.addItem(new SoldItem(stockItem, -2)));
        assertEquals(2, cart.getItems().get(0).getQuantity());
    }

    // KAN-198: after a database error the cart items have no id and the stock is restored
    @Test
    void failedSaveResetsItemIdsAndRestoresStock() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO() {
            private long nextId = 1;

            @Override
            public void saveSoldItem(SoldItem item) {
                item.setId(nextId++); // the database gives the row an id
            }

            @Override
            public void savePurchase(Purchase purchase) {
                throw new RuntimeException("Simulated database error");
            }
        };
        ShoppingCart cart = new ShoppingCart(dao);
        StockItem stockItem = dao.findStockItem(1L);

        cart.addItem(new SoldItem(stockItem, 2));
        assertThrows(RuntimeException.class, cart::submitCurrentPurchase);

        assertNull(cart.getItems().get(0).getId());
        assertEquals(5, dao.findStockItem(1L).getQuantity());
    }

    // KAN-206: stock quantity goes down for every product in the purchase
    @Test
    void testSubmittingCurrentPurchaseDecreasesStockItemQuantity() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem1 = dao.findStockItem(1L); // 5 in stock
        StockItem stockItem2 = dao.findStockItem(2L); // 8 in stock

        cart.addItem(new SoldItem(stockItem1, 2));
        cart.addItem(new SoldItem(stockItem2, 3));
        cart.submitCurrentPurchase();

        assertEquals(3, dao.findStockItem(1L).getQuantity());
        assertEquals(5, dao.findStockItem(2L).getQuantity());
    }

    // KAN-206: the purchase is saved in one transaction: begin, then commit
    @Test
    void testSubmittingCurrentPurchaseBeginsAndCommitsTransaction() {
        RecordingSalesSystemDAO dao = new RecordingSalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);
        cart.addItem(new SoldItem(stockItem, 1));
        cart.submitCurrentPurchase();

        assertEquals(List.of("begin", "commit"), dao.getTransactionCalls());
    }

    // KAN-206: one purchase with the right items is saved in the history
    @Test
    void testSubmittingCurrentOrderCreatesHistoryItem() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        SoldItem soldItem1 = new SoldItem(dao.findStockItem(1L), 2);
        SoldItem soldItem2 = new SoldItem(dao.findStockItem(2L), 3);

        cart.addItem(soldItem1);
        cart.addItem(soldItem2);
        cart.submitCurrentPurchase();

        List<Purchase> purchases = dao.findPurchases();
        assertEquals(1, purchases.size());

        Purchase purchase = purchases.get(0);
        assertEquals(2, purchase.getItems().size());
        assertTrue(purchase.getItems().contains(soldItem1));
        assertTrue(purchase.getItems().contains(soldItem2));
    }

    // KAN-206: the saved purchase has today's date and the current time
    @Test
    void testSubmittingCurrentOrderSavesCorrectTime() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);
        cart.addItem(new SoldItem(stockItem, 1));
        cart.submitCurrentPurchase();

        Purchase purchase = dao.findPurchases().get(0);
        assertEquals(LocalDate.now(), purchase.getDate());

        long seconds = Math.abs(ChronoUnit.SECONDS.between(purchase.getTime(), LocalTime.now()));
        assertTrue(seconds <= 2);
    }

    @Test
    void testAddingExistingItem() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        cart.addItem(new SoldItem(stockItem, 2));
        cart.addItem(new SoldItem(stockItem, 3));

        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().get(0).getQuantity());
    }

    @Test
    void testAddingNewItem() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        cart.addItem(new SoldItem(stockItem, 2));

        assertEquals(1, cart.getItems().size());
        assertEquals(2, cart.getItems().get(0).getQuantity());
        assertEquals(stockItem, cart.getItems().get(0).getStockItem());
    }

    @Test
    void testAddingItemWithNegativeQuantity() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        assertThrows(
                SalesSystemException.class,
                () -> cart.addItem(new SoldItem(stockItem, -1))
        );

        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void testAddingItemWithQuantityTooLarge() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        int warehouseQuantity = stockItem.getQuantity();

        assertThrows(
                SalesSystemException.class,
                () -> cart.addItem(new SoldItem(stockItem, warehouseQuantity + 1))
        );

        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void testAddingItemWithQuantitySumTooLarge() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem stockItem = dao.findStockItem(1L);

        int warehouseQuantity = stockItem.getQuantity();

        cart.addItem(new SoldItem(stockItem, warehouseQuantity - 1));

        assertThrows(
                SalesSystemException.class,
                () -> cart.addItem(new SoldItem(stockItem, 2))
        );

        assertEquals(warehouseQuantity - 1, cart.getItems().get(0).getQuantity());
    }

    @Test
    void testCancellingOrder() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem firstItem = dao.findStockItem(1L);
        StockItem secondItem = dao.findStockItem(2L);

        //Add an item and cancel the purchase
        cart.addItem(new SoldItem(firstItem, 2));
        cart.cancelCurrentPurchase();

        //Make a new purchase with a different item
        cart.addItem(new SoldItem(secondItem, 3));
        cart.submitCurrentPurchase();

        //Only the new item should be saved
        List<Purchase> purchases = dao.findPurchases();
        assertEquals(1, purchases.size());
        assertEquals(1, purchases.get(0).getItems().size());
        assertEquals(secondItem.getId(), purchases.get(0).getItems().get(0).getStockItem().getId());
    }

    @Test
    void testCancellingOrderQuantitiesUnchanged() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem firstItem = dao.findStockItem(1L);
        StockItem secondItem = dao.findStockItem(2L);

        int firstQuantity = firstItem.getQuantity();
        int secondQuantity = secondItem.getQuantity();

        cart.addItem(new SoldItem(firstItem, 2));
        cart.addItem(new SoldItem(secondItem, 3));

        cart.cancelCurrentPurchase();

        assertEquals(firstQuantity, dao.findStockItem(1L).getQuantity());
        assertEquals(secondQuantity, dao.findStockItem(2L).getQuantity());
    }
}