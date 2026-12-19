package ee.ut.math.tvt.salessystem.logic;

import ee.ut.math.tvt.salessystem.SalesSystemException;
import ee.ut.math.tvt.salessystem.dao.SalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.Purchase;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Business logic for viewing purchase history.
 */
public class PurchaseHistory {
    private static final Logger log = LogManager.getLogger(PurchaseHistory.class);

    private final SalesSystemDAO dao;
    public static final int  PAGE_SIZE  = 10;
    public static final int LAST_PURCHASES_COUNT = 10;

    public PurchaseHistory(SalesSystemDAO dao) {
        this.dao = dao;
    }

    public int getPageCount(List<Purchase> purchases){

        if(purchases.isEmpty())return 1;

        int pages =purchases.size()/PAGE_SIZE;

        if(purchases.size()%PAGE_SIZE >0) pages++;

        return pages;

    }

    public List<Purchase> getPage(List<Purchase> purchases, int pageIndex) {
        log.debug("Getting page {}", pageIndex);

        if (pageIndex < 0 || pageIndex >= getPageCount(purchases)) {
            throw new SalesSystemException("Page does not exist");
        }

        int from = pageIndex * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, purchases.size());

        return new ArrayList<>(purchases.subList(from, to));
    }




    /**
     * Returns purchases made between start and end, both days included.
     *
     * @throws SalesSystemException if a date is missing or start is after end
     */
    public List<Purchase> filterByDateRange(LocalDate start, LocalDate end) {
        log.debug("Filtering purchases from {} to {}", start, end);

        if (start == null || end == null) {
            log.debug("Filter rejected: start or end date is missing");
            throw new SalesSystemException("Please select both dates");
        }
        if (start.isAfter(end)) {
            log.debug("Filter rejected: start {} is after end {}", start, end);
            throw new SalesSystemException("Start date must be before end date");
        }

        return dao.findPurchasesBetween(start, end);
    }

    public List<Purchase> getLastPurchases(){
        return dao.findLastPurchases(LAST_PURCHASES_COUNT);
    }

    /**
     * Returns the newest purchase (by date and time), or null if there are no purchases yet.
     */
    public Purchase getLastPurchase() {
        List<Purchase> last = dao.findLastPurchases(1);
        return last.isEmpty() ? null : last.get(0);
    }

    public List<Purchase> getPurchases(){
        return dao.findPurchases();
    }

    public Purchase getPurchase(Long id){
        return dao.findPurchase(id);
    }
}