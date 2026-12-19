package ee.ut.math.tvt.salessystem.dataobjects;

import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Purchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(name= "PURCHASE_DATE")
    private LocalDate date;

    @Column(name= "PURCHASE_TIME")
    private LocalTime time;

    @OneToMany
    @JoinColumn(name= "PURCHASE_ID")
    private List<SoldItem> items;

    protected Purchase() {
    }

    public Purchase(List<SoldItem> items) {
        this(items, LocalDate.now());
    }

    public Purchase(List<SoldItem> items, LocalDate date) {
        this.items = new ArrayList<>(items);
        this.date = date;
        this.time = LocalTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public double getTotal() {
        return MoneyCalculator.sum(items.stream().map(SoldItem::getSum).toList());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }

    public List<SoldItem> getItems() {
        return items;
    }
}