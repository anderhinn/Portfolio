package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;

/**
 * A class that adds initial products to the warehouse
 */
public class StockDataInitializer {
    private final SalesSystemDAO dao;

    public StockDataInitializer(SalesSystemDAO dao) {
        this.dao = dao;
    }

    public void initialize() {
        //start one transaction for all initial products
        dao.beginTransaction();

        try {
            //Add the products only if they do not exist
            addIfMissing(new StockItem(1L, "Lays chips", "Potato chips", 11.0, 5));
            addIfMissing(new StockItem(2L, "Chupa-chups", "Sweets", 8.0, 8));
            addIfMissing(new StockItem(3L, "Frankfurters", "Beer sauseges", 15.0, 12));
            addIfMissing(new StockItem(4L, "Free beer", "Student's delight", 0.0, 100));

            //save all changes
            dao.commitTransaction();
        } catch (RuntimeException e) {
            //undo changes if something goes wrong
            dao.rollbackTransaction();
            throw e;
        }
    }

    private void addIfMissing(StockItem item) {
        //Check if the product alreeady exists
        if (dao.findStockItem(item.getId()) == null) {
            //save only new products
            dao.saveStockItem(item);
        }
    }
}
