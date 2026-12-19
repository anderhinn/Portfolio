package ee.ut.math.tvt.salessystem.dao;

import java.util.ArrayList;
import java.util.List;

public class RecordingSalesSystemDAO extends InMemorySalesSystemDAO {

    private final List<String> transactionCalls = new ArrayList<>();

    @Override
    public void beginTransaction() {
        transactionCalls.add("begin");
        super.beginTransaction();
    }

    @Override
    public void commitTransaction() {
        transactionCalls.add("commit");
        super.commitTransaction();
    }

    @Override
    public void rollbackTransaction() {
        transactionCalls.add("rollback");
        super.rollbackTransaction();
    }

    public List<String> getTransactionCalls() {
        return transactionCalls;
    }
}