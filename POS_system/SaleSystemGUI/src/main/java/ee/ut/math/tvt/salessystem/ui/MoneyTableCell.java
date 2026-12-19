package ee.ut.math.tvt.salessystem.ui;

import ee.ut.math.tvt.salessystem.util.MoneyCalculator;
import javafx.scene.control.TableCell;

/** Table cell that shows a money amount with two decimals, e.g. 3.3 -> "3.30". */
public class MoneyTableCell<S> extends TableCell<S, Double> {

    @Override
    protected void updateItem(Double amount, boolean empty) {
        super.updateItem(amount, empty);
        setText(empty || amount == null ? null : MoneyCalculator.format(amount));
    }
}