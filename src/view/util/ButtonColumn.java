package view.util;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.table.*;

/**
 * ButtonColumn Helper
 * -------------------
 * Enables clickable buttons inside JTable cells.
 * Use:
 *   new ButtonColumn(table, action, columnIndex);
 */
public class ButtonColumn extends AbstractCellEditor implements TableCellRenderer, TableCellEditor, ActionListener {
    private final JTable table;
    private final Action action;
    private final JButton renderButton;
    private final JButton editButton;
    private String text;
    private int editingRow;

    public ButtonColumn(JTable table, Action action, int column) {
        this.table = table;
        this.action = action;

        renderButton = createStyledButton();
        editButton = createStyledButton();
        editButton.addActionListener(this);

        TableColumnModel columnModel = table.getColumnModel();
        columnModel.getColumn(column).setCellRenderer(this);
        columnModel.getColumn(column).setCellEditor(this);
    }

    /** Creates consistent light-themed buttons for table cells */
    private JButton createStyledButton() {
        JButton btn = new JButton();
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.BLACK); // text color
        btn.setBackground(new Color(245, 245, 245)); // light gray background
        btn.setBorder(BorderFactory.createLineBorder(new Color(10, 45, 50), 1)); // thin dark border
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true); // ensure background color shows up
        return btn;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        renderButton.setText((value == null) ? "" : value.toString());
        if (isSelected) {
            renderButton.setForeground(Color.BLACK);
            renderButton.setBackground(new Color(225, 235, 235)); // slight highlight
        } else {
            renderButton.setForeground(Color.BLACK);
            renderButton.setBackground(new Color(245, 245, 245));
        }
        return renderButton;
    }

    @Override
    public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
        text = (value == null) ? "" : value.toString();
        editButton.setText(text);
        editingRow = row;
        editButton.setForeground(Color.BLACK);
        editButton.setBackground(new Color(230, 230, 230)); // subtle edit state
        return editButton;
    }

    @Override
    public Object getCellEditorValue() {
        return text;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        fireEditingStopped();
        ActionEvent event = new ActionEvent(table, ActionEvent.ACTION_PERFORMED, "" + editingRow);
        action.actionPerformed(event);
    }
}
