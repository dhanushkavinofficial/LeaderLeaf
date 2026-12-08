package ledgerleaf;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** All monetary amounts are INR. Round the invoice-level discount and tax separately. */
final class Billing {
    static String required(String value, String label) {
        String clean = value.strip();
        if (clean.isEmpty() || clean.length() > 120)
            throw new IllegalArgumentException(label + " must contain 1–120 characters.");
        return clean;
    }

    static BigDecimal decimal(String text, String label, BigDecimal maximum) {
        if (!text.strip().matches("[0-9]{1,9}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException(label + " needs a positive number or zero, with up to two decimals.");
        BigDecimal value = new BigDecimal(text.strip());
        if (value.compareTo(maximum) > 0) throw new IllegalArgumentException(label + " exceeds " + maximum + ".");
        return value;
    }

    record Item(String name, int quantity, BigDecimal price) {
        Item {
            name = required(name, "Item name");
            if (quantity < 1 || quantity > 999999) throw new IllegalArgumentException("Quantity must be 1–999999.");
            price = decimal(price.toPlainString(), "Unit price", new BigDecimal("999999999.99"));
        }
        BigDecimal amount() { return price.multiply(BigDecimal.valueOf(quantity)).setScale(2); }
    }

    record Totals(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal total) {}
    static Totals calculate(List<Item> items, BigDecimal discountRate, BigDecimal taxRate) {
        BigDecimal subtotal = items.stream().map(Item::amount).reduce(new BigDecimal("0.00"), BigDecimal::add);
        BigDecimal discount = percent(subtotal, discountRate);
        BigDecimal net = subtotal.subtract(discount);
        BigDecimal tax = percent(net, taxRate);
        return new Totals(subtotal, discount, tax, net.add(tax));
    }
    private static BigDecimal percent(BigDecimal base, BigDecimal rate) {
        decimal(rate.toPlainString(), "Percentage", new BigDecimal("100"));
        return base.multiply(rate).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
    }
}
