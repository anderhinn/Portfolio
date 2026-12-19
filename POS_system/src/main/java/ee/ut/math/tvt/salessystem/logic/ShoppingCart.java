package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItemStatus;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

public class ShoppingCart {
    private static final Logger log = LogManager.getLogger(ShoppingCart.class);

    private final List<SoldItem> items = new ArrayList<>();
    private final CheckoutProcessor checkoutProcessor;

    public ShoppingCart(SalesSystemDAO dao) {
        this.checkoutProcessor = new CheckoutProcessor(dao);
    }

    public void addProduct(StockItem stockItem, int quantity) {
        addItem(new SoldItem(stockItem, quantity));
    }

    /**
     * Add new SoldItem to table.
     */
    public void addItem(SoldItem item) {
        StockItem stockitem = item.getStockItem();

        log.debug("Adding item {} with quantity {}", stockitem.getId(), item.getQuantity());

        // KAN-199: zero or negative quantity must not get into the cart
        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            log.debug("Rejected quantity {} for product {}", item.getQuantity(), stockitem.getId());
            throw new SalesSystemException("Quantity must be positive");
        }

        if (stockitem.getStatus() == StockItemStatus.Discontinued) {
            log.debug("Product {} is discontinued", stockitem.getId());
            throw new SalesSystemException("Product is discontinued and cannot be sold");
        }
        if (stockitem.getQuantity() - item.getQuantity() < 0 || stockitem.getQuantity() < 0) {
            log.debug("Not enough stock for product {}", stockitem.getId());
            throw new SalesSystemException("The amount is reached");
        } else {
            boolean found = false;
            for (SoldItem existingItem : items) {
                if (existingItem.getStockItem().getId().equals(item.getStockItem().getId())) {
                    int newQuantity = existingItem.getQuantity() + item.getQuantity();
                    if (stockitem.getQuantity() - newQuantity < 0) {
                        log.debug("Not enough stock for product {}", stockitem.getId());
                        throw new SalesSystemException("The amount is reached");
                    }
                    existingItem.setQuantity(newQuantity);

                    found = true;
                    break;
                }
            }
            if (!found) {
                items.add(item);
            }
            log.debug("Product {} added to cart with quantity {}", stockitem.getId(), item.getQuantity());
        }
    }


    public List<SoldItem> getItems() {
        return items;
    }

    public boolean matchesSearch(SoldItem item, String name) {
        return item.getName().toLowerCase().contains(name.toLowerCase());
    }

    public List<SoldItem> searchItems(String name) {
        List<SoldItem> matchingItems = new ArrayList<>();

        for (SoldItem item : items) {
            if (matchesSearch(item, name)) {
                matchingItems.add(item);
            }
        }

        return matchingItems;
    }

    public void cancelCurrentPurchase() {
        items.clear();
    }

    public Purchase submitCurrentPurchase() {
        // All changes of one purchase are saved in one transaction: everything or nothing
        if (items.isEmpty()) {
            throw new SalesSystemException("Cannot confirm an empty purchase");
        }
        Purchase purchase = checkoutProcessor.processPurchase(items);
        items.clear();
        return purchase;
    }

    /**
     * Total sum of all items in the cart, rounded to cents.
     */
    public double getTotal() {
        return MoneyCalculator.sum(getItems().stream().map(SoldItem::getSum).toList());
    }
}