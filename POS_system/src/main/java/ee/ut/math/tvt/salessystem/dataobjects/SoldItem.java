package ee.ut.math.tvt.salessystem.dataobjects;


import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import jakarta.persistence.*;

/**
 * Already bought StockItem. SoldItem duplicates name and price for preserving history.
 */

@Entity
public class SoldItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)//denis
    private Long id;
    @ManyToOne //denis
    private StockItem stockItem;
    private String name;
    private Integer quantity;
    private double price;


    protected SoldItem(){}//constructor for Hibernate

    public SoldItem(StockItem stockItem, int quantity) {

        this.stockItem = stockItem;
        this.name = stockItem.getName();
        this.price = stockItem.getPrice();
        this.quantity = quantity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public double getSum() {
        return MoneyCalculator.lineSum(price, quantity);
    }

    public StockItem getStockItem() {
        return stockItem;
    }

    public void setStockItem(StockItem stockItem) {
        this.stockItem = stockItem;
    }

    public Long getStockItemId() {
        return stockItem.getId();
    }

    @Override
    public String toString() {
        return String.format("SoldItem{id=%d, name='%s'}", id, name);
    }
}