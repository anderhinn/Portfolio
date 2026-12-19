package ee.ut.math.tvt.salessystem.logic;
import ee.ut.math.tvt.salessystem.dao.InMemorySalesSystemDAO;
import ee.ut.math.tvt.salessystem.dataobjects.StockItem;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class InMemorySalesSystemDAOTest {

    @Test
    void testSearchByPartiaName(){
        InMemorySalesSystemDAO dao = new InMemorySalesSystemDAO();

        List<StockItem> results = dao.findStockItemsByName("CHIPS");
        assertEquals(1, results.size());
        assertEquals("Lays chips", results.get(0).getName());
    }
}
