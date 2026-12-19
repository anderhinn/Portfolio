package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItemStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CheckoutProcessor {
    private static final Logger log = LogManager.getLogger(CheckoutProcessor.class);

    private final SalesSystemDAO dao;

    public CheckoutProcessor(SalesSystemDAO dao) {
        this.dao = dao;
    }

    public Purchase processPurchase(List<SoldItem> items) {
        dao.beginTransaction();
        log.debug("Submitting purchase with {} items", items.size());
        // KAN-184: remember stock quantities to restore them in memory after rollback
        Map<Long, Integer> oldQuantities = new HashMap<>();
        try {

            for (SoldItem item : items) {
                StockItem stockItem = dao.findStockItem(item.getStockItem().getId());
                log.debug("Processing product {} with quantity {}", item.getStockItem().getId(), item.getQuantity());
                // KAN-184: throw SalesSystemException instead of IllegalArgumentException so GUI shows an error instead of crashing
                if (stockItem == null || item.getQuantity() <= 0) {
                    throw new SalesSystemException("Invalid stock item or quantity");
                }
                // KAN-184: check Discontinued status again on submit
                if (stockItem.getStatus() == StockItemStatus.Discontinued) {
                    log.debug("Product {} is discontinued", stockItem.getId());
                    throw new SalesSystemException("Product is discontinued and cannot be sold " + stockItem.getName());
                }
                int totalQuantity = 0;

                for (SoldItem otherItem : items) {
                    if (otherItem.getStockItem().getId().equals(stockItem.getId())) {
                        totalQuantity += otherItem.getQuantity();
                    }
                }

                // KAN-184: clear error message with product name
                if (totalQuantity > stockItem.getQuantity()) {
                    throw new SalesSystemException("Not enough items in stock " + stockItem.getName());
                }
            }

            for (SoldItem item : items) {
                StockItem stockItem = item.getStockItem();
                // KAN-184: save old quantity before changing it
                oldQuantities.put(stockItem.getId(),stockItem.getQuantity());
                stockItem.setQuantity(stockItem.getQuantity() - item.getQuantity());
                dao.saveSoldItem(item);
            }

            Purchase newpurchase = new Purchase(items, LocalDate.now());
            dao.savePurchase(newpurchase);
            dao.commitTransaction();

            return newpurchase;
        } catch (Exception e) {
            dao.rollbackTransaction();
            // KAN-184: rollback reverts only the database, so restore quantities in memory too
            for (SoldItem item : items) {
                StockItem stockItem = item.getStockItem();
                if(oldQuantities.containsKey(stockItem.getId())){
                    stockItem.setQuantity(oldQuantities.get(stockItem.getId()));
                }
                // KAN-198: the database may already have given the item an id before the error;
                // reset it so a retry saves the item as a new row
                item.setId(null);
            }
            throw e;
        }
    }
}
