package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.InMemorySalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItemStatus;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import org.mockito.InOrder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WarehouseTest {

    // Barcode that does not exist in the default in-memory data
    private static final long NEW_ID = 100L;

    private InMemorySalesSystemDAO dao;
    private Warehouse warehouse;

    @BeforeEach
    void setUp() {
        // Fresh DAO and Warehouse for every test, so tests do not affect each other
        dao = new InMemorySalesSystemDAO();
        warehouse = new Warehouse(dao);
    }

    @Test
    void testAddingItemWithEmptyName() {
        assertThrows(SalesSystemException.class,
                () -> warehouse.addStockItem("", "100", "5.0", "3"));
        // Product must not be saved to the warehouse
        assertNull(dao.findStockItem(NEW_ID));
    }

    @Test
    void testAddingItemWithNegativePrice() {
        assertThrows(SalesSystemException.class,
                () -> warehouse.addStockItem("Milk", "100", "-5.0", "3"));
        assertNull(dao.findStockItem(NEW_ID));
    }

    @Test
    void testAddingItemWithZeroQuantity() {
        assertThrows(SalesSystemException.class,
                () -> warehouse.addStockItem("Milk", "100", "5.0", "0"));
        assertNull(dao.findStockItem(NEW_ID));
    }

    @Test
    void testAddingStockToDiscontinuedProductMakesItActive() {
        warehouse.addStockItem("Milk", String.valueOf(NEW_ID), "5.0", "3");
        StockItem item = dao.findStockItem(NEW_ID);
        item.setStatus(StockItemStatus.Discontinued);

        // Adding more stock should reactivate the product
        warehouse.addStockItem("Milk", String.valueOf(NEW_ID), "5.0", "2");

        // Reload the item to check what is actually stored in the DAO
        StockItem updated = dao.findStockItem(NEW_ID);
        assertEquals(StockItemStatus.Active, updated.getStatus());
        assertEquals(5, updated.getQuantity());
    }

    @Test
    void testAddingItemBeginsAndCommitsTransaction() {
        SalesSystemDAO mockDao = mock(SalesSystemDAO.class);
        Warehouse testWarehouse = new Warehouse(mockDao);

        testWarehouse.addStockItem("Milk", "100", "5.0", "3");

        InOrder order = inOrder(mockDao);
        order.verify(mockDao, times(1)).beginTransaction();
        order.verify(mockDao, times(1)).commitTransaction();
        verify(mockDao, never()).rollbackTransaction();
    }

    @Test
    void testAddingNewItem() {
        SalesSystemDAO mockDao = mock(SalesSystemDAO.class);
        Warehouse testWarehouse = new Warehouse(mockDao);

        testWarehouse.addStockItem("Milk", "100", "5.0", "3");
        verify(mockDao).saveStockItem(argThat(item ->
                item.getId() == 100L
                        && item.getName().equals("Milk")
                        && item.getQuantity() == 3
                        && item.getPrice() == 5.0
        ));
    }

    @Test
    void testAddingExistingItem() {
        SalesSystemDAO mockDao= mock(SalesSystemDAO.class);
        Warehouse warehouse = new Warehouse(mockDao);

        StockItem existing = new StockItem(100L, "Milk", "", 5.0, 3);
        when(mockDao.findStockItem(100L)).thenReturn(existing);

        warehouse.addStockItem("Milk", "100", "5.0", "2");
        assertEquals(5, existing.getQuantity());
        verify(mockDao, never()).saveStockItem(any(StockItem.class));
    }

    @Test
    void testAddingItemWithNegativeQuantity(){
        SalesSystemDAO mockDao= mock(SalesSystemDAO.class);
        Warehouse warehouse = new Warehouse(mockDao);

        assertThrows(SalesSystemException.class, () -> warehouse.addStockItem("Milk", "100", "5.0", "-2"));
        verify(mockDao, never()).saveStockItem(any(StockItem.class));
    }

    @Test
    void testWarehouseItemsAfterPurchase() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);
        ShoppingCart cart = new ShoppingCart(dao);

        StockItem item = dao.findStockItem(1L);
        cart.addItem(new SoldItem(item, 2));
        cart.submitCurrentPurchase();

        assertEquals(3, warehouse.getStockItems().get(0).getQuantity());
    }

    @Test
    void testWarehouseItemsAfterAddingProduct() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        warehouse.addStockItem("Milk", "100", "5.0", "3");

        assertTrue(warehouse.getStockItems().stream().anyMatch(item -> item.getId() == 100L && item.getName().equals("Milk") && item.getQuantity() == 3));
    }

    @Test
    void testToggleStatusMakesProductDiscontinued() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        warehouse.toggleStatus(1L);

        assertEquals(StockItemStatus.Discontinued, dao.findStockItem(1L).getStatus());
    }

    @Test
    void testToggleStatusOfMissingProductThrows() {
        assertThrows(SalesSystemException.class, () -> warehouse.toggleStatus(999L));
    }

    @Test
    void findStockItemsByNameWithEmptyText() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        assertTrue(warehouse.findStockItemsByName("").isEmpty());
    }

    @Test
    void findStockItemsByNameWithNoMatch() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        assertTrue(warehouse.findStockItemsByName("XYZ").isEmpty());
    }

    @Test
    void findStockItemsByNameIsCaseInsensitive() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        List<StockItem> lowerCase = warehouse.findStockItemsByName("lays");
        List<StockItem> upperCase = warehouse.findStockItemsByName("LAYS");

        assertEquals(1, lowerCase.size());
        assertEquals(1, upperCase.size());
        assertEquals(lowerCase.get(0).getId(), upperCase.get(0).getId());
    }

    @Test
    void findStockItemsByNameWithSeveralMatches() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        Warehouse warehouse = new Warehouse(dao);

        dao.saveStockItem(new StockItem(5L, "Lays salt", "", 10.0, 5));
        dao.saveStockItem(new StockItem(6L, "Lays cheese", "", 12.0, 5));

        List<StockItem> result = warehouse.findStockItemsByName("lays");

        assertEquals(3, result.size());
    }
}