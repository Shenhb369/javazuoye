package studywords;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

final class StudyStyle {
    static final Color PAPER = new Color(0xFBF7EF);
    static final Color WHITE = Color.WHITE;
    static final Color INK = new Color(0x352923);
    static final Color MUTED = new Color(0x6E5A50);
    static final Color LINE = new Color(0xEBDFD2);
    static final Color ACCENT = new Color(0xA83924);
    static final Color ACCENT_TINT = new Color(0xFBE7D9);
    static final Color RED = new Color(0x963F36);
    private static final Color FOCUS = ACCENT.darker();
    private static final Color DISABLED_FILL = new Color(0xF0EAE3);
    private static final Color DISABLED_TEXT = new Color(0x75675F);
    private static final Color ROW_ALTERNATE = new Color(0xFEFBF7);
    private static final Color HOVER_TINT = new Color(0x10352923, true);
    private static final Color PRESSED_TINT = new Color(0x22352923, true);
    private static final Color PRIMARY_HOVER_TINT = new Color(0x16401C14, true);
    private static final Color PRIMARY_PRESSED_TINT = new Color(0x2B401C14, true);
    private static final Color SHADOW_OUTSIDE = new Color(0x06664027, true);
    private static final Color SHADOW_MIDDLE = new Color(0x09664027, true);
    private static final Color SHADOW_INSIDE = new Color(0x0D664027, true);
    private static final String FONT_FAMILY = chooseFontFamily();

    private StudyStyle() {
    }

    static void install() {
        FontUIResource normal = new FontUIResource(font(14, Font.PLAIN));
        for (String key : new String[] {"Button", "Label", "TextField", "TextArea", "Spinner",
                "Table", "TableHeader", "OptionPane", "Panel"}) {
            UIManager.put(key + ".font", normal);
        }
        UIManager.put("OptionPane.messageFont", normal);
        UIManager.put("Button.select", ACCENT_TINT);
        UIManager.put("Button.focus", FOCUS);
        UIManager.put("Button.disabledText", DISABLED_TEXT);
        UIManager.put("OptionPane.background", PAPER);
        UIManager.put("Panel.background", PAPER);
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", INK);
        UIManager.put("TextField.caretForeground", INK);
        UIManager.put("TextField.selectionBackground", ACCENT_TINT);
        UIManager.put("TextField.selectionForeground", INK);
    }

    static JPanel panel(LayoutManager layout, Color color) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(color);
        return panel;
    }

    static JPanel surface(LayoutManager layout, Color fill, int radius) {
        JPanel panel = new JPanel(layout) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D paint = smoothGraphics(graphics);
                paint.setColor(getBackground());
                paint.fillRoundRect(0, 0, getWidth(), getHeight(), radius * 2, radius * 2);
                paint.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBackground(fill);
        return panel;
    }

    static JPanel floating(LayoutManager layout, int radius) {
        JPanel panel = new JPanel(layout) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                int x = 8;
                int y = 8;
                int width = getWidth() - 16;
                int height = getHeight() - 18;
                if (width <= 0 || height <= 0) {
                    return;
                }

                int arc = radius * 2;
                Graphics2D paint = smoothGraphics(graphics);
                paint.setColor(SHADOW_OUTSIDE);
                paint.fillRoundRect(x - 8, y - 2, width + 16, height + 12, arc + 16, arc + 16);
                paint.setColor(SHADOW_MIDDLE);
                paint.fillRoundRect(x - 5, y, width + 10, height + 9, arc + 10, arc + 10);
                paint.setColor(SHADOW_INSIDE);
                paint.fillRoundRect(x - 2, y + 2, width + 4, height + 4, arc + 4, arc + 4);
                paint.setColor(getBackground());
                paint.fillRoundRect(x, y, width, height, arc, arc);
                paint.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBackground(WHITE);
        panel.setBorder(padding(8, 8, 10, 8));
        return panel;
    }

    static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    static void outline(JComponent component, int inset) {
        component.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(10), padding(inset, inset, inset, inset)));
    }

    static Font font(int size, int style) {
        return new Font(FONT_FAMILY, style, size);
    }

    static JLabel label(String text, int size, int weight, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(size, weight));
        label.setForeground(color);
        return label;
    }

    static JButton button(String text, boolean primary) {
        return new RoundedButton(text, primary, false);
    }

    static JButton flashcardButton(String text, boolean primary) {
        RoundedButton button = new RoundedButton(text, primary, true);
        Dimension preferred = button.getPreferredSize();
        button.setPreferredSize(new Dimension(Math.max(132, preferred.width), Math.max(42, preferred.height)));
        if (!primary) {
            button.setBackground(ACCENT_TINT);
            button.setForeground(ACCENT);
        }
        return button;
    }

    static JPanel centered(JComponent item, Color background) {
        JPanel center = panel(new GridBagLayout(), background);
        center.add(item);
        return center;
    }

    static JScrollPane cardScroll(JComponent text, int width, int height, int horizontalPolicy) {
        JScrollPane scroll = new JScrollPane(text, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            horizontalPolicy);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(width, height));
        styleScrollbar(scroll.getVerticalScrollBar(), new Dimension(13, 0));
        if (horizontalPolicy != JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            styleScrollbar(scroll.getHorizontalScrollBar(), new Dimension(0, 13));
        }
        return scroll;
    }

    static JScrollPane tableScroll(JTable table) {
        table.setFont(font(14, Font.PLAIN));
        table.setRowHeight(46);
        table.setRowMargin(1);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(LINE);
        table.setBackground(WHITE);
        table.setForeground(INK);
        table.setSelectionBackground(ACCENT_TINT);
        table.setSelectionForeground(INK);
        table.setFillsViewportHeight(true);
        table.getAccessibleContext().setAccessibleDescription("使用方向键选择记录");
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable owner, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(owner, value, selected, focused, row, column);
                setFont(font(13, Font.BOLD));
                setForeground(MUTED);
                setBackground(ACCENT_TINT);
                setBorder(padding(12, 15, 12, 15));
                return this;
            }
        });
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable owner, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(owner, value, selected, focused, row, column);
                // 词条按原文显示，避免表格把它当成 HTML。
                putClientProperty("html.disable", Boolean.TRUE);
                setText(value == null ? "" : value.toString());
                setBackground(selected ? owner.getSelectionBackground() : row % 2 == 0 ? WHITE : ROW_ALTERNATE);
                setForeground(selected ? owner.getSelectionForeground() : INK);
                setBorder(focused
                    ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FOCUS), padding(0, 14, 0, 14))
                    : padding(1, 15, 1, 15));
                return this;
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(WHITE);
        styleScrollbar(scroll.getVerticalScrollBar(), new Dimension(13, 0));
        return scroll;
    }

    private static void styleScrollbar(JScrollBar bar, Dimension preferredSize) {
        bar.setPreferredSize(preferredSize);
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected JButton createDecreaseButton(int direction) {
                return trackEnd();
            }

            @Override
            protected JButton createIncreaseButton(int direction) {
                return trackEnd();
            }

            private JButton trackEnd() {
                JButton end = new JButton();
                end.setPreferredSize(new Dimension(0, 0));
                end.setFocusable(false);
                return end;
            }

            @Override
            protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
                graphics.setColor(WHITE);
                graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
                if (!bounds.isEmpty()) {
                    Graphics2D paint = smoothGraphics(graphics);
                    paint.setColor(isDragging || isThumbRollover() ? MUTED : LINE);
                    paint.fillRoundRect(bounds.x + 3, bounds.y + 3, bounds.width - 6, bounds.height - 6, 7, 7);
                    paint.dispose();
                }
            }
        });
    }

    private static String chooseFontFamily() {
        String[] familyNames = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ENGLISH);
        return Arrays.stream(familyNames).anyMatch("Microsoft YaHei UI"::equalsIgnoreCase)
            ? "Microsoft YaHei UI" : Font.DIALOG;
    }

    private static Graphics2D smoothGraphics(Graphics graphics) {
        Graphics2D paint = (Graphics2D) graphics.create();
        paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return paint;
    }

    private static final class RoundedBorder extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final int radius;

        RoundedBorder(int radius) {
            this.radius = radius;
        }

        @Override
        public Insets getBorderInsets(Component component, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D paint = smoothGraphics(graphics);
            paint.setColor(component.isFocusOwner() ? FOCUS : LINE);
            paint.drawRoundRect(x, y, width - 1, height - 1, radius * 2, radius * 2);
            paint.dispose();
        }
    }

    private static final class RoundedButton extends JButton {
        private static final long serialVersionUID = 1L;
        private static final int ARC = 20;
        private final boolean primary;
        private final boolean simpleFocus;

        RoundedButton(String text, boolean primary, boolean simpleFocus) {
            super(text);
            this.primary = primary;
            this.simpleFocus = simpleFocus;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBackground(primary ? ACCENT : WHITE);
            setForeground(primary ? WHITE : INK);
            setFont(font(14, Font.BOLD));
            setBorder(padding(11, 17, 11, 17));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D paint = smoothGraphics(graphics);
            int width = getWidth() - 3;
            int height = getHeight() - 3;
            paint.setColor(isEnabled() ? getBackground() : DISABLED_FILL);
            paint.fillRoundRect(1, 1, width + 1, height + 1, ARC, ARC);

            ButtonModel model = getModel();
            if (isEnabled() && (model.isRollover() || model.isPressed())) {
                Color hoverTint = primary ? PRIMARY_HOVER_TINT : HOVER_TINT;
                Color pressedTint = primary ? PRIMARY_PRESSED_TINT : PRESSED_TINT;
                paint.setColor(model.isPressed() && model.isArmed() ? pressedTint : hoverTint);
                paint.fillRoundRect(1, 1, width + 1, height + 1, ARC, ARC);
            }

            if (!primary) {
                paint.setColor(LINE);
                paint.drawRoundRect(1, 1, width, height, ARC, ARC);
            }
            if (isFocusOwner()) {
                if (simpleFocus) {
                    paint.setStroke(new BasicStroke(1.5f));
                    paint.setColor(primary ? WHITE : FOCUS);
                    paint.drawRoundRect(4, 4, width - 6, height - 6, ARC - 6, ARC - 6);
                } else {
                    paint.setStroke(new BasicStroke(2));
                    paint.setColor(FOCUS);
                    paint.drawRoundRect(1, 1, width, height, ARC, ARC);
                    paint.setStroke(new BasicStroke(1));
                    paint.setColor(WHITE);
                    paint.drawRoundRect(3, 3, width - 4, height - 4, ARC - 4, ARC - 4);
                }
            }
            paint.dispose();
            super.paintComponent(graphics);
        }
    }
}
