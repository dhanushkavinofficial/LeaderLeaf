package ledgerleaf;

import java.nio.file.*;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

final class Archive {
    static String escape(String value) {
        return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
    }
    static Path save(Path directory, String seller, String buyer, List<Billing.Item> items,
                     String discount, String tax, Billing.Totals sums) throws IOException {
        if (items.isEmpty()) throw new IllegalArgumentException("Add an item before saving.");
        String id = "INV-" + LocalDate.now() + "-" + UUID.randomUUID();
        StringBuilder rows = new StringBuilder();
        for (var item : items)
            rows.append("<tr><td>").append(escape(item.name())).append("</td><td>").append(item.quantity())
                .append("</td><td>").append(item.price().setScale(2)).append("</td><td>").append(item.amount()).append("</td></tr>");
        String html = """
            <!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Invoice %s</title><style>
            body{font:16px system-ui,sans-serif;color:#183c35;max-width:820px;margin:6vh auto;padding:24px}
            h1{font:48px Georgia;margin:12px 0}header{border-bottom:3px solid #28634f}
            small{overflow-wrap:anywhere}table{border-collapse:collapse;width:100%%;margin:32px 0}
            td,th{padding:12px 6px;border-bottom:1px solid #cdd9d2;text-align:right}
            td:first-child,th:first-child{text-align:left;overflow-wrap:anywhere}section{text-align:right}
            @media print{thead{display:table-header-group}tr{break-inside:avoid}}
            </style><header><p>%s</p><h1>Invoice</h1><p><small>%s</small></p></header>
            <p>Issued on %s</p><p>Billed to <strong>%s</strong></p>
            <table><thead><tr><th>Item</th><th>Qty</th><th>Rate (INR)</th><th>Amount (INR)</th></tr></thead>
            <tbody>%s</tbody></table><section><p>Subtotal · INR %s</p><p>Discount (%s%%) · INR %s</p>
            <p>Tax (%s%%) · INR %s</p><h2>Total · INR %s</h2></section></html>
            """.formatted(id,escape(seller),id,LocalDate.now(),escape(buyer),rows,sums.subtotal(),
                          discount,sums.discount(),tax,sums.tax(),sums.total());
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory,"invoice-", ".tmp");
        Path target = directory.resolve(id + ".html");
        try {
            Files.writeString(temp, html);
            try { Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp,target); }
            return target;
        } finally { Files.deleteIfExists(temp); }
    }
}
