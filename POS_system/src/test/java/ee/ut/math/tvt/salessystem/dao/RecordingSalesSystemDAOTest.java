package ee.ut.math.tvt.salessystem.dao;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RecordingSalesSystemDAOTest {

    @Test
    void recordsTransactionCallsInOrder() {
        RecordingSalesSystemDAO dao = new RecordingSalesSystemDAO();

        dao.beginTransaction();
        dao.commitTransaction();

        assertEquals(List.of("begin", "commit"), dao.getTransactionCalls());
    }
}