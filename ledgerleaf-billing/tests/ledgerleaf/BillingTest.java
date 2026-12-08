package ledgerleaf;

import java.math.BigDecimal;
import java.nio.file.*;
import java.util.List;

public class BillingTest {
    public static void main(String[] args) throws Exception {
        var items = List.of(new Billing.Item("Tea & <toast>", 3, new BigDecimal("19.99")));
        var totals = Billing.calculate(items,new BigDecimal("10"),new BigDecimal("5"));
        if (!totals.total().equals(new BigDecimal("56.67"))) throw new AssertionError(totals);
        var free = Billing.calculate(items,new BigDecimal("100"),new BigDecimal("18"));
        if (free.total().signum()!=0) throw new AssertionError(free);
        try {
            new Billing.Item("Tea",0,BigDecimal.ONE);
            throw new AssertionError("Zero quantity accepted");
        } catch (IllegalArgumentException expected) { }
        Path folder = Files.createTempDirectory("ledgerleaf-test");
        try {
            Path receipt = Archive.save(folder,"Studio","Walk-in",items,"10","5",totals);
            String html = Files.readString(receipt);
            if (!html.contains("Tea &amp; &lt;toast&gt;") || !html.contains("INR 56.67"))
                throw new AssertionError("Invalid receipt");
            Files.delete(receipt);
        } finally { Files.delete(folder); }
        System.out.println("Billing and archive checks passed.");
    }
}
