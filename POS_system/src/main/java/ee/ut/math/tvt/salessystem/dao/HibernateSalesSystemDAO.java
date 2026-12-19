package ee.ut.math.tvt.salessystem.dao;

import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import ee.ut.math.tvt.salessystem.dataobjects.SoldItem;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * SalesSystemDAO implementation that stores data in the HSQLDB database using Hibernate.
 */
public class HibernateSalesSystemDAO implements SalesSystemDAO {

    private final EntityManagerFactory emf;
    private final EntityManager entityManager;

    public HibernateSalesSystemDAO() {
        // If you get ConnectException / JDBCConnectionException, you probably forgot
        // to start the database ("gradlew hsql") before starting the application.
        emf = Persistence.createEntityManagerFactory("POS");
        entityManager = emf.createEntityManager();
    }

    /**
     * Creates a DAO with some persistence.xml properties replaced,
     * e.g. another JDBC URL for tests.
     */
    public HibernateSalesSystemDAO(Map<String, Object> overrides) {
        emf = Persistence.createEntityManagerFactory("POS", overrides);
        entityManager = emf.createEntityManager();
    }

    public void close() {
        entityManager.close();
        emf.close();
    }

    // ---------- Transactions (KAN-172, Marina) ----------

    @Override
    public void beginTransaction() {
        entityManager.getTransaction().begin();
    }

    @Override
    public void rollbackTransaction() {
        entityManager.getTransaction().rollback();
    }

    @Override
    public void commitTransaction() {
        entityManager.getTransaction().commit();
    }

    // ---------- Warehouse (KAN-175, Milena) ----------
    //createQuery - creates a database query
    //select... - selects all stock items
    //getResultList - executees the query and returns a list
    @Override
    public List<StockItem> findStockItems() {
        return entityManager.createQuery("SELECT s FROM StockItem s", StockItem.class).getResultList();
    }

    //Find a stock item by its id
    @Override
    public StockItem findStockItem(long id) {
        return entityManager.find(StockItem.class, id);
    }

    //lower(s.name) - convert the product name to lowercase
    //:name - a parameter that gets its value later
    //setParameter - give a value to the query parameter
    @Override
    public List<StockItem> findStockItemsByName(String name) {
        return entityManager.createQuery("SELECT s FROM StockItem s WHERE LOWER(s.name) LIKE LOWER(:name)", StockItem.class).setParameter("name", "%" + name + "%").getResultList();
    }

    //Makes a NEW object managed by hibernate so it can be inserted into the database...
    //... the actual insert may happen later, when the transaction is flushed or commited
    @Override
    public void saveStockItem(StockItem stockItem) {
        entityManager.persist(stockItem);
    }

    // ---------- Purchase saving (KAN-177, Denis) ----------

    @Override
    public void saveSoldItem(SoldItem item) {
        entityManager.persist(item);

    }

    @Override
    public void savePurchase(Purchase purchase) {

        entityManager.persist(purchase);
    }

    // ---------- Purchase history (KAN-141, Ander) ----------

    @Override
    public List<Purchase> findPurchases() {
        return entityManager.createQuery("SELECT p from Purchase p order by p.date desc, p.time desc", Purchase.class).getResultList();
    }

    @Override
    public Purchase findPurchase(long id) {
        return entityManager.find(Purchase.class, id);
    }

    @Override
    public List<Purchase> findLastPurchases(int limit) {
        TypedQuery<Purchase> query = entityManager.createQuery("SELECT p from Purchase p order by p.date desc, p.time desc", Purchase.class);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @Override
    public List<Purchase> findPurchasesBetween(LocalDate from, LocalDate to) {
        TypedQuery<Purchase> query =
                entityManager.createQuery("SELECT p from Purchase p where p.date >= :from and p.date<= :to order by p.date desc, p.time desc", Purchase.class);
        query.setParameter("from", from);
        query.setParameter("to", to);
        return query.getResultList();
    }
}