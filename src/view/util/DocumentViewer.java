package view.util;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * DocumentViewer
 * --------------
 * Pop-up used for invoices and receipts, with Print and Save buttons.
 */
public final class DocumentViewer {

    private DocumentViewer() {}

    public static void show(Component parent, String title, String text, String suggestedFileName) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);

        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(Theme.mono(13));
        area.setBorder(new EmptyBorder(14, 18, 14, 18));
        area.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(560, 520));
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JButton print = UI.secondaryButton("Print");
        JButton save  = UI.secondaryButton("Save as .txt");
        JButton close = UI.primaryButton("Close");

        print.addActionListener(e -> {
            try {
                area.print();
            } catch (Exception ex) {
                UI.error(dialog, "Could not print: " + ex.getMessage());
            }
        });
        save.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(suggestedFileName));
            if (chooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.writeString(chooser.getSelectedFile().toPath(), text, StandardCharsets.UTF_8);
                    UI.info(dialog, "Saved to " + chooser.getSelectedFile().getAbsolutePath());
                } catch (Exception ex) {
                    UI.error(dialog, "Could not save: " + ex.getMessage());
                }
            }
        });
        close.addActionListener(e -> dialog.dispose());

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));
        root.add(scroll, BorderLayout.CENTER);
        root.add(UI.rowRight(print, save, close), BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
