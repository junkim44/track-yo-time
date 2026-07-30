import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

// shared dark theme so all pop up windows match the dock bar
public class UITheme {

    // ----- colors -----
    public static final Color BG        = Color.BLACK;              // window background
    public static final Color PANEL     = new Color(18, 18, 18);    // panels / surfaces
    public static final Color FIELD_BG  = new Color(30, 30, 30);    // text fields / combos
    public static final Color BUTTON_BG = new Color(40, 40, 40);    // buttons
    public static final Color BORDER    = new Color(70, 70, 70);    // thin grey outline
    public static final Color FG        = new Color(230, 230, 230); // primary text
    public static final Color MUTED     = new Color(140, 140, 140); // secondary text
    public static final Color SELECTION = new Color(80, 80, 80);    // selection highlight

    // ----- fonts -----
    public static final Font BASE  = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD  = new Font("SansSerif", Font.BOLD, 13);

    // method to style a panel with the dark surface color
    public static void stylePanel(JComponent panel) {
        panel.setBackground(PANEL);
        panel.setForeground(FG);
    }

    // method to style a label with light text
    public static void styleLabel(JLabel label) {
        label.setForeground(FG);
        label.setFont(BASE);
    }

    // method to style a flat minimal button
    public static void styleButton(AbstractButton b) {
        b.setFont(BASE);
        b.setBackground(BUTTON_BG);
        b.setForeground(FG);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
    }

    // method to style a text field
    public static void styleField(JTextField f) {
        f.setBackground(FIELD_BG);
        f.setForeground(FG);
        f.setCaretColor(FG);
        f.setFont(BASE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));
    }

    // method to style a checkbox
    public static void styleCheckBox(JCheckBox box) {
        box.setBackground(PANEL);
        box.setForeground(FG);
        box.setFont(BASE);
        box.setFocusPainted(false);
    }

    // method to style a combo box including its dropdown list and arrow button
    public static void styleCombo(JComboBox<?> c) {
        c.setFont(BASE);
        c.setBackground(FIELD_BG);
        c.setForeground(FG);
        c.setBorder(BorderFactory.createLineBorder(BORDER));
        // grey selection highlight instead of system blue
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                lbl.setBackground(isSelected ? SELECTION : FIELD_BG);
                lbl.setForeground(FG);
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                return lbl;
            }
        });
        // repaint the internal arrow button to grey
        for (Component child : c.getComponents()) {
            if (child instanceof AbstractButton) {
                AbstractButton arrow = (AbstractButton) child;
                arrow.setBackground(new Color(50, 50, 50));
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setFocusable(false);
            }
        }
    }

    // method to style a spinner and its inner editor field
    public static void styleSpinner(JSpinner s) {
        s.setFont(BASE);
        s.setBorder(BorderFactory.createLineBorder(BORDER));
        JComponent editor = s.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
            tf.setBackground(FIELD_BG);
            tf.setForeground(FG);
            tf.setCaretColor(FG);
        }
    }

    // method to apply the dark theme to a table and its header
    public static void styleTable(JTable table) {
        table.setBackground(PANEL);
        table.setForeground(FG);
        table.setFont(BASE);
        table.setRowHeight(26);
        table.setGridColor(new Color(45, 45, 45));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(FG);
        table.setFillsViewportHeight(true);

        // style the header for a minimal flat look
        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(28, 28, 28));
        header.setForeground(MUTED);
        header.setFont(BOLD);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setReorderingAllowed(false);
    }

    // method that returns a thin padding border in the panel color
    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    // ----- app icon -----
    // sizes we look for inside the jar; windows picks the closest one for the
    // taskbar button and alt-tab, so supplying several avoids blurry scaling
    private static final int[] ICON_SIZES = { 16, 32, 48, 64, 128, 256 };
    private static List<Image> appIcons = null;

    // method to put the app icon on a window, ignored if no icon is bundled.
    // child dialogs inherit the icon from their owner, so only top level
    // frames need to call this
    public static void applyIcon(Window window) {
        if (appIcons == null) {
            appIcons = loadIcons();
        }
        if (!appIcons.isEmpty()) {
            window.setIconImages(appIcons);
        }
    }

    // helper that pulls whatever icon sizes were bundled under /icons/
    private static List<Image> loadIcons() {
        List<Image> images = new ArrayList<>();
        for (int size : ICON_SIZES) {
            URL url = UITheme.class.getResource("/icons/icon-" + size + ".png");
            if (url != null) {
                images.add(new ImageIcon(url).getImage());
            }
        }
        // fall back to a single unsized icon.png if no numbered sizes exist
        if (images.isEmpty()) {
            URL single = UITheme.class.getResource("/icons/icon.png");
            if (single != null) {
                images.add(new ImageIcon(single).getImage());
            }
        }
        return images;
    }
}
