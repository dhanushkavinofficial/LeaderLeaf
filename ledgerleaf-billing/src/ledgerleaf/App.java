package ledgerleaf;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

public final class App extends JFrame {
    private static final Color INK = new Color(29,57,49), GREEN = new Color(32,96,75),
        PAPER = new Color(246,247,241), LINE = new Color(214,224,215);
    private final Path archive = Path.of(System.getProperty("user.home"),"Ledgerleaf","invoices");
    private final List<Billing.Item> items = new ArrayList<>();
    private final JTextField seller = new JTextField(), buyer = new JTextField(), name = new JTextField(),
        qty = new JTextField("1"), price = new JTextField();
    private final JSpinner discount = rate(), tax = rate();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Description","Qty","Unit price (₹)","Amount (₹)"},0) {
        public boolean isCellEditable(int row,int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel subtotal = new JLabel(), deduction = new JLabel(), taxAmount = new JLabel(),
        total = new JLabel(), status = new JLabel("Draft invoice");
    private final JButton save = button("Issue invoice",this::issue);
    private Path issued;
    private boolean dirty;

    private App() {
        super("Ledgerleaf • Billing studio");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() { public void windowClosing(WindowEvent e) {
            if (canDiscard()) dispose();
        }});
        JPanel page = new JPanel(new BorderLayout(0,16));
        page.setBackground(PAPER); page.setBorder(new EmptyBorder(18,22,18,22));
        JPanel banner = panel(new BorderLayout(14,0),INK);
        JLabel title = new JLabel("Ledgerleaf"); title.setForeground(Color.WHITE);
        title.setFont(new Font(Font.SERIF,Font.PLAIN,36)); banner.add(title,BorderLayout.WEST);
        banner.add(button("Invoice archive",this::history),BorderLayout.EAST);
        page.add(banner,BorderLayout.NORTH);
        JPanel editor = panel(new BorderLayout(0,12),Color.WHITE);
        JPanel fields = stack();
        JLabel heading = new JLabel("Invoice details"); heading.setFont(new Font(Font.SERIF,Font.PLAIN,26));
        fields.add(heading); fields.add(row(field("Your business",seller),field("Bill to",buyer)));
        fields.add(field("Item description",name));
        fields.add(row(field("Quantity",qty),field("Unit price (INR)",price),button("Add item",this::addItem)));
        editor.add(fields,BorderLayout.NORTH);
        table.setRowHeight(32); table.setShowVerticalLines(false); table.setGridColor(LINE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(230);
        table.getTableHeader().setReorderingAllowed(false);
        editor.add(new JScrollPane(table),BorderLayout.CENTER);
        editor.add(button("Remove selected item",this::removeItem),BorderLayout.SOUTH);
        JPanel summary = panel(new BorderLayout(),new Color(231,239,229));
        JPanel figures = stack(); JLabel label = new JLabel("Summary"); label.setFont(heading.getFont());
        figures.add(label); figures.add(field("Discount (%)",discount)); figures.add(field("Tax (%)",tax));
        for (JLabel figure : new JLabel[]{subtotal,deduction,taxAmount,total}) {
            figure.setBorder(new EmptyBorder(8,0,2,0)); figures.add(figure);
        }
        total.setFont(new Font(Font.SANS_SERIF,Font.BOLD,20)); summary.add(figures,BorderLayout.NORTH);
        summary.add(save,BorderLayout.SOUTH);
        JPanel middle = new JPanel(new BorderLayout(14,0)); middle.setOpaque(false);
        middle.add(editor,BorderLayout.CENTER); middle.add(summary,BorderLayout.EAST); page.add(middle);
        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false);
        footer.add(status); footer.add(button("New invoice",this::reset),BorderLayout.EAST);
        page.add(footer,BorderLayout.SOUTH); setContentPane(page);
        for (var input : List.of(seller,buyer,name,qty,price)) input.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { dirty=true; }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { dirty=true; }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { dirty=true; }
        });
        discount.addChangeListener(e->{dirty=true;refresh();}); tax.addChangeListener(e->{dirty=true;refresh();});
        price.addActionListener(e->guard(this::addItem));
        refresh(); setMinimumSize(new Dimension(820,620)); setSize(1030,710); setLocationRelativeTo(null);
    }
    private static JPanel stack() {
        JPanel p=new JPanel(); p.setOpaque(false); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); return p;
    }
    private static JPanel row(Component... components) {
        JPanel p=new JPanel(new GridLayout(1,components.length,10,0)); p.setOpaque(false);
        for (Component c:components) p.add(c); return p;
    }
    private static JPanel field(String caption,JComponent input) {
        JPanel p=new JPanel(new BorderLayout(0,4)); p.setOpaque(false);
        p.setBorder(new EmptyBorder(6,0,4,0)); JLabel label=new JLabel(caption); label.setLabelFor(input);
        p.add(label,BorderLayout.NORTH); p.add(input); return p;
    }
    private static JPanel panel(LayoutManager layout,Color color) {
        JPanel p=new JPanel(layout); p.setBackground(color); p.setBorder(new CompoundBorder(
            new LineBorder(LINE),new EmptyBorder(14,16,14,16))); return p;
    }
    private static JSpinner rate() {
        var spin=new JSpinner(new SpinnerNumberModel(0d,0d,100d,0.25d));
        spin.setEditor(new JSpinner.NumberEditor(spin,"0.##")); return spin;
    }
    private JButton button(String caption,Runnable action) {
        JButton b=new JButton(caption); b.setBackground(GREEN); b.setForeground(Color.WHITE);
        b.setOpaque(true); b.setBorder(new EmptyBorder(9,14,9,14)); b.addActionListener(e->guard(action)); return b;
    }
    private void guard(Runnable action) {
        try { action.run(); } catch (Exception ex) { JOptionPane.showMessageDialog(this,ex.getMessage(),"Billing studio",JOptionPane.WARNING_MESSAGE); }
    }
    private void editable() {
        if (issued!=null) throw new IllegalArgumentException("Start a new invoice to make changes.");
    }
    private void addItem() {
        editable(); int count;
        try { count=Integer.parseInt(qty.getText().strip()); } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a whole number for quantity.");
        }
        var item=new Billing.Item(name.getText(),count,Billing.decimal(price.getText(),"Unit price",new BigDecimal("999999999.99")));
        items.add(item); model.addRow(new Object[]{item.name(),count,item.price().setScale(2),item.amount()});
        name.setText(""); qty.setText("1"); price.setText(""); refresh(); name.requestFocusInWindow();
    }
    private void removeItem() {
        editable(); int row=table.getSelectedRow();
        if (row<0) throw new IllegalArgumentException("Select an item to remove.");
        items.remove(row); model.removeRow(row); dirty=true; refresh();
    }
    private BigDecimal value(JSpinner spin) { return new BigDecimal(spin.getValue().toString()).stripTrailingZeros(); }
    private Billing.Totals sums() { return Billing.calculate(items,value(discount),value(tax)); }
    private void refresh() {
        var s=sums(); subtotal.setText("Subtotal    ₹ "+s.subtotal()); deduction.setText("Discount    ₹ "+s.discount());
        taxAmount.setText("Tax    ₹ "+s.tax()); total.setText("Total    ₹ "+s.total());
    }
    private void issue() {
        editable();
        if (!name.getText().isBlank() || !price.getText().isBlank())
            throw new IllegalArgumentException("Add the pending item or clear its description and price.");
        try {
            discount.commitEdit(); tax.commitEdit();
            var file=Archive.save(archive,Billing.required(seller.getText(),"Business name"),
                Billing.required(buyer.getText(),"Customer name"),items,value(discount).toPlainString(),value(tax).toPlainString(),sums());
            issued=file; dirty=false; save.setEnabled(false);
            for (var c : List.of(seller,buyer,name,qty,price,discount,tax)) c.setEnabled(false);
            status.setText("Saved in invoice archive"); JOptionPane.showMessageDialog(this,"Invoice saved to\n"+file);
        } catch (java.io.IOException | java.text.ParseException ex) { throw new IllegalArgumentException(ex.getMessage(),ex); }
    }
    private boolean canDiscard() {
        return !dirty || JOptionPane.showConfirmDialog(this,"Discard the current draft?","Unsaved draft",
            JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;
    }
    private void reset() {
        if (!canDiscard()) return;
        issued=null; items.clear(); model.setRowCount(0); buyer.setText(""); name.setText(""); qty.setText("1"); price.setText("");
        discount.setValue(0d); tax.setValue(0d); save.setEnabled(true);
        for (var c : List.of(seller,buyer,name,qty,price,discount,tax)) c.setEnabled(true);
        status.setText("Draft invoice"); refresh(); dirty=false; buyer.requestFocusInWindow();
    }
    private void history() {
        try {
            Files.createDirectories(archive);
            JFileChooser chooser=new JFileChooser(archive.toFile()); chooser.setDialogTitle("Open a saved invoice");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Invoice receipts (*.html)","html"));
            if (chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION) {
                Path path=chooser.getSelectedFile().toPath();
                if (!path.getFileName().toString().endsWith(".html")) throw new IllegalArgumentException("Select an HTML receipt.");
                Desktop.getDesktop().browse(path.toUri());
            }
        } catch (java.io.IOException ex) { throw new IllegalArgumentException("Could not open archive: "+ex.getMessage(),ex); }
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            UIManager.put("Label.foreground",INK);
            UIManager.put("TextField.margin",new Insets(6,8,6,8));
            new App().setVisible(true);
        });
    }
}
