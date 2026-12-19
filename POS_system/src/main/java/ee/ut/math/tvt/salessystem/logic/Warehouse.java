package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItemStatus;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.List;

/**
 * Business logic for managing warehouse stock.
 */
public class Warehouse {
    private static final Logger log = LogManager.getLogger(Warehouse.class);

    private final SalesSystemDAO dao;

    public Warehouse(SalesSystemDAO dao) {
        this.dao = dao;
    }

    /**
     * Adds a new product to the warehouse or increases the quantity of an existing one.
     *
     * @param name         product name
     * @param idText       barcode as text
     * @param priceText    price as text
     * @param quantityText quantity as text
     * @throws SalesSystemException if the input is invalid or conflicts with an existing product
     */
    public void addStockItem(String name, String idText, String priceText, String quantityText) {
        validateInput(name, idText, priceText, quantityText);

        long id;
        double price;
        int quantity;

        try {
            id = Long.parseLong(idText.trim());
            price = Double.parseDouble(priceText.trim());
            quantity = Integer.parseInt(quantityText.trim());
        } catch (NumberFormatException e) {
            throw new SalesSystemException("Barcode, price and quantity must be numbers");
        }

        validateValues(id, price, quantity);

        price = normalizePrice(price);

        saveOrUpdateStockItem(id, name.trim(), price, quantity);
    }

    public void addQuantityToExistingStockItem(String idText, String quantityText) {
        long id;
        int quantity;

        try {
            id = Long.parseLong(idText.trim());
            quantity = Integer.parseInt(quantityText.trim());
        } catch (NumberFormatException e) {
            throw new SalesSystemException("Barcode and quantity must be numbers");
        }

        if (id < 0) {
            throw new SalesSystemException("Barcode cannot be negative");
        }

        if (quantity <= 0) {
            throw new SalesSystemException("Quantity must be positive");
        }

        StockItem existing = dao.findStockItem(id);

        if (existing == null) {
            throw new SalesSystemException(
                    "Unknown barcode. Name, price and quantity are required"
            );
        }

        addStockItem(
                existing.getName(),
                idText,
                String.valueOf(existing.getPrice()),
                quantityText
        );
    }

    private void validateInput(String name, String idText, String priceText, String quantityText) {
        if (isBlank(name)) {
            throw new SalesSystemException("Product name is required");
        }

        if (isBlank(idText) || isBlank(priceText) || isBlank(quantityText)) {
            throw new SalesSystemException("Barcode, price and quantity are required");
        }
    }

    private void validateValues(long id, double price, int quantity) {
        if (!Double.isFinite(price)) {
            throw new SalesSystemException("Price must be a valid number");
        }

        if (id < 0) {
            throw new SalesSystemException("Barcode cannot be negative");
        }

        if (quantity <= 0) {
            throw new SalesSystemException("Quantity must be positive");
        }

        if (price < 0) {
            throw new SalesSystemException("Price cannot be negative");
        }
    }


    private double normalizePrice(double price) {
        double roundedPrice = MoneyCalculator.round(price);

        if (roundedPrice != price) {
            log.debug("Price {} rounded to {}", price, roundedPrice);
        }

        return roundedPrice;
    }

    private void saveOrUpdateStockItem(long id, String name, double price, int quantity) {
        dao.beginTransaction();

        try {
            StockItem existing = dao.findStockItem(id);

            if (existing != null) {
                updateExistingStockItem(existing, id, name, price, quantity);
            } else {
                createStockItem(id, name, price, quantity);
            }

            dao.commitTransaction();

        } catch (RuntimeException e) {
            dao.rollbackTransaction();
            throw e;
        }
    }

    private void updateExistingStockItem(
            StockItem existing,
            long id,
            String name,
            double price,
            int quantity) {

        if (!existing.getName().equalsIgnoreCase(name)) {
            throw new SalesSystemException(
                    "Barcode " + id + " already belongs to product '" + existing.getName() + "'"
            );
        }

        if (Double.compare(existing.getPrice(), price) != 0) {
            throw new SalesSystemException(
                    "The price of this product has changed, add it under a new barcode"
            );
        }

        existing.setQuantity(existing.getQuantity() + quantity);

        log.debug("Increased stock quantity for product id={}", id);

        if (existing.getStatus() == StockItemStatus.Discontinued) {
            existing.setStatus(StockItemStatus.Active);
        }
    }

    private void createStockItem(long id, String name, double price, int quantity) {
        StockItem item = new StockItem(id, name, "", price, quantity);
        dao.saveStockItem(item);

        log.debug("Created new stock item with id={}", id);
    }

    public void toggleStatus(long id) {
        dao.beginTransaction();
        try {
            StockItem item = dao.findStockItem(id);
            if (item == null) {
                throw new SalesSystemException("No stock item with id " + id);
            }
            item.toggleStatus();
            log.debug("Product status changed: id={}, status={}", id, item.getStatus());
            dao.commitTransaction();
        } catch (RuntimeException e) {
            dao.rollbackTransaction();
            throw e;
        }
    }

    public List<StockItem> getStockItems() {
        return dao.findStockItems();
    }

    public StockItem getStockItemById(long id) {
        return dao.findStockItem(id);
    }

    /**
     * Returns true if the string is null, empty, or contains only whitespace.
     */
    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    public List<StockItem> findStockItemsByName(String name){
        if (name == null || name.trim().isEmpty()){
            return List.of();
        }

        String prefix = name.trim().toLowerCase();

        return dao.findStockItemsByName(prefix).stream()
                .filter(item -> item.getName().toLowerCase().startsWith(prefix)).toList();
    }
}