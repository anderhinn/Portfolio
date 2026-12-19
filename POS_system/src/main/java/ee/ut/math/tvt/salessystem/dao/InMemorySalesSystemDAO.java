package ee.ut.math.tvt.salessystem.dao;

import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InMemorySalesSystemDAO implements SalesSystemDAO {

    private final List<StockItem> stockItemList;
    private final List<SoldItem> soldItemList;
    private final List<Purchase> purchaseList;
    private List<SoldItem> soldItemsBackup;
    private List<Purchase> purchasesBackup;

    // Creates 4 demo stock items on every start.
    // Tests rely on these items (ids 1-4), do not remove them.
    public InMemorySalesSystemDAO() {
        List<StockItem> items = new ArrayList<StockItem>();
        items.add(new StockItem(1L, "Lays chips", "Potato chips", 11.0, 5));
        items.add(new StockItem(2L, "Chupa-chups", "Sweets", 8.0, 8));
        items.add(new StockItem(3L, "Frankfurters", "Beer sauseges", 15.0, 12));
        items.add(new StockItem(4L, "Free Beer", "Student's delight", 0.0, 100));
        this.stockItemList = items;
        this.soldItemList = new ArrayList<>();
        this.purchaseList = new ArrayList<>();
    }

    @Override
    public List<StockItem> findStockItems() {
        return new ArrayList<>(stockItemList);
    }

    @Override
    public StockItem findStockItem(long id) {
        for (StockItem item : stockItemList) {
            if (item.getId() == id)
                return item;
        }
        return null;
    }

    // Unlike Hibernate (SQL LIKE), % and _ are treated as normal characters here, not wildcards.
    @Override
    public List<StockItem> findStockItemsByName(String name) {
        List<StockItem> results = new ArrayList<>();
        for (StockItem item: stockItemList) {
            if (item.getName().toLowerCase().contains(name.toLowerCase())) {
                results.add(item);
            }
        }
        return results;
    }

    @Override
    public void saveSoldItem(SoldItem item) {
        item.setId(soldItemList.size() + 1L);
        soldItemList.add(item);
    }

    @Override
    public void saveStockItem(StockItem stockItem) {
        for (int i = 0; i < stockItemList.size(); i++) {
            if (stockItemList.get(i).getId().equals(stockItem.getId())) {
                stockItemList.set(i, stockItem);
                return;
            }
        }
        stockItemList.add(stockItem);
    }

    @Override
    public List<Purchase> findPurchases() {
        List<Purchase> purchases = new ArrayList<>(purchaseList);
        sortNewestFirst(purchases);
        return purchases;
    }

    @Override
    public void savePurchase(Purchase purchase) {
        purchase.setId(purchaseList.size() + 1L);
        purchaseList.add(purchase);
    }

    @Override
    public Purchase findPurchase(long id) {
        for (Purchase purchase : purchaseList) {
            if (purchase.getId() != null && purchase.getId() == id) {
                return purchase;
            }
        }
        return null;
    }

    @Override
    public void beginTransaction() {
        soldItemsBackup = new ArrayList<>(soldItemList);
        purchasesBackup = new ArrayList<>(purchaseList);
    }

    @Override
    public void rollbackTransaction() {
        if (soldItemsBackup != null) {
            soldItemList.clear();
            soldItemList.addAll(soldItemsBackup);
        }
        if (purchasesBackup != null) {
            purchaseList.clear();
            purchaseList.addAll(purchasesBackup);
        }
        soldItemsBackup = null;
        purchasesBackup = null;
    }

    @Override
    public void commitTransaction() {
        soldItemsBackup = null;
        purchasesBackup = null;
    }

    @Override
    public List<Purchase> findLastPurchases(int limit) {
        List<Purchase> purchases = findPurchases();
        return new ArrayList<>(purchases.subList(0, Math.min(limit, purchases.size())));
    }

    @Override
    public List<Purchase> findPurchasesBetween(LocalDate from, LocalDate to) {
        List<Purchase> purchasesBetween = new ArrayList<>();
        for (Purchase purchase : purchaseList) {
            if (!purchase.getDate().isBefore(from) && !purchase.getDate().isAfter(to)){
                purchasesBetween.add(purchase);
            }
        }
        sortNewestFirst(purchasesBetween);
        return purchasesBetween;
    }

    private void sortNewestFirst(List<Purchase> purchases) {
        purchases.sort((p1, p2)-> {
            int result = p2.getDate().compareTo(p1.getDate());

            if (result == 0){
                result = p2.getTime().compareTo(p1.getTime());
            }
            return result;
        });
    }
}