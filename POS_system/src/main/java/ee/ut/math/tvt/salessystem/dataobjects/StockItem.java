package ee.ut.math.tvt.salessystem.dataobjects;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

/**
 * Stock item.
 */
@Entity
@Table(name="STOCKITEM")
public class StockItem {

    @Id
    private Long id;

    @Column(name = "NAME")
    private String name;

    @Column(name="PRICE")
    private double price;

    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name="QUANTITY")
    private int quantity;

    //We want to keep "Active" and "Discontinued" statuses as they are, not "0" and "1"
    @Enumerated(EnumType.STRING)
    @Column(name="STATUS")
    private StockItemStatus status = StockItemStatus.Active;

    public StockItem() {
    }

    public StockItem(Long id, String name, String description, double price, int quantity) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    @Override
    public String toString() {
        return String.format("StockItem{id=%d, name='%s'}", id, name);
    }

    public StockItemStatus getStatus() {
        return status;
    }

    public void setStatus(StockItemStatus status) {
        this.status = status;
    }

    public void toggleStatus() {
        if (status == StockItemStatus.Active) {
            status = StockItemStatus.Discontinued;
        } else {
            status = StockItemStatus.Active;
        }
    }
}
