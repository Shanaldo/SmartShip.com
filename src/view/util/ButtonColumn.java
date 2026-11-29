package view.util;

import javax.swing.*;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.function.IntConsumer;

/**
 * ButtonColumn
 * ------------
 * Puts a clickable action in every cell of one table column
 * ("View invoice", "Receipt", "Pay now").
 *
 * Labels starting with "Pay" are drawn as a small green pill; everything
 * else as a link with a document icon. The callback receives the MODEL row
 * index, so it stays correct when the table is sorted. Empty cells show nothing.
 * The table model must allow editing of this column – see UI.modelWithButton(...).
 */
public class ButtonColumn extends AbstractCellEditor implements TableCellRenderer, TableCellEditor, ActionListener {

    private final JTable table;
    private final IntConsumer onClick;
    private final JButton editButton = makeButton("");
    private final JLabel blank = new JLabel();
    private String text = "";
    private int editingRow = -1;

    public ButtonColumn(JTable table, int column, IntConsumer onClick) {
        this.table = table;
        this.onClick = onClick;
        editButton.addActionListener(this);
        blank.setOpaque(true);
        blank.setBackground(Theme.CARD);
        TableColumnModel cm = table.getColumnModel();
        cm.getColumn(column).setCellRenderer(this);
        cm.getColumn(column).setCellEditor(this);
        cm.getColumn(column).setPreferredWidth(150);
    }

    private static JButton makeButton(String text) {
        boolean pay = text.startsWith("Pay");
        JButton b = pay ? UI.primaryButton(text, "card") : UI.linkButton(text);
        if (!pay) ((UI.FlatButton) b).iconName = "doc";
        b.setFont(Theme.bold(13));
        if (pay) b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        return b;
    }

    private Component wrap(JButton b, boolean selected) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        p.setBackground(selected ? Theme.SELECTION : Theme.CARD);
        p.add(b);
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(p.getBackground());
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.weightx = 1;
        outer.add(p, gc);
        return outer;
    }

    @Override
    public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus, int row, int col) {
        String s = value == null ? "" : value.toString();
        if (s.isEmpty()) return blank;
        if (s.startsWith("—") || s.equalsIgnoreCase("Not issued")) {
            JLabel l = UI.muted(s);
            l.setOpaque(true);
            l.setBackground(Theme.CARD);
            l.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
            return l;
        }
        return wrap(makeButton(s), sel);
    }

    @Override
    public Component getTableCellEditorComponent(JTable t, Object value, boolean sel, int row, int col) {
        text = value == null ? "" : value.toString();
        editingRow = row;
        if (text.isEmpty() || text.startsWith("—") || text.equalsIgnoreCase("Not issued")) return blank;
        JButton b = makeButton(text);
        b.addActionListener(this);
        return wrap(b, true);
    }

    @Override public Object getCellEditorValue() { return text; }

    @Override
    public void actionPerformed(ActionEvent e) {
        int viewRow = editingRow;
        fireEditingStopped();
        if (viewRow >= 0 && viewRow < table.getRowCount()) {
            onClick.accept(table.convertRowIndexToModel(viewRow));
        }
    }
}
