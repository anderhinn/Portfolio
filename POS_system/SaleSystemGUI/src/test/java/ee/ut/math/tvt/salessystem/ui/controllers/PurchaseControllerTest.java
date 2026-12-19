package ee.ut.math.tvt.salessystem.ui.controllers;

import ee.ut.math.tvt.salessystem.dao.InMemorySalesSystemDAO;
import ee.ut.math.tvt.salessystem.logic.ShoppingCart;
import ee.ut.math.tvt.salessystem.logic.Warehouse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;

public class PurchaseControllerTest {

    @Test
    void invalidBarcodeIsRejected() {
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();
        ShoppingCart shoppingCart = new ShoppingCart(dao);
        Warehouse warehouse = new Warehouse(dao);

        PurchaseController controller =
                new PurchaseController(dao, shoppingCart, null, warehouse);

        assertNull(controller.getStockItemById(999L));
    }
}