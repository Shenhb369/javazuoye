package studywords;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.BooleanSupplier;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import static studywords.StudyStyle.*;

final class StudyDialog {
    private StudyDialog() {
    }

    static boolean confirm(Component owner, String title, JComponent body, String action, boolean destructive,
                           JComponent initialFocus, BooleanSupplier submit) {
        return show(owner, title, body, action, destructive, true, initialFocus, submit);
    }

    static void info(Component owner, String title, String text) {
        show(owner, title, message(text), "关闭", false, false, null, () -> true);
    }

    static JTextArea message(String text) {
        JTextArea message = new JTextArea(text);
        message.setColumns(28);
        message.setEditable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setFont(font(14, Font.PLAIN));
        message.setForeground(INK);
        message.setOpaque(false);
        message.setCaretPosition(0);
        return message;
    }

    private static boolean show(Component owner, String title, JComponent body, String action, boolean destructive,
                                boolean cancellable, JComponent initialFocus, BooleanSupplier submit) {
        Window host = owner instanceof Window ? (Window) owner
            : owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        JDialog dialog = new JDialog(host, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.getAccessibleContext().setAccessibleName(title);

        JPanel contents = panel(new BorderLayout(0, 20), WHITE);
        contents.setBorder(padding(21, 24, 19, 24));
        JScrollPane scroll = new JScrollPane(new DialogBody(body));
        scroll.setName("study-dialog-body");
        scroll.setBorder(padding(0, 0, 0, 0));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(WHITE);
        contents.add(scroll, BorderLayout.CENTER);

        JPanel actions = panel(new FlowLayout(FlowLayout.TRAILING, 8, 0), WHITE);
        JButton accept = button(action, true);
        accept.setName("study-dialog-submit");
        if (destructive) {
            accept.setBackground(RED);
        }
        JButton defaultButton = accept;
        if (cancellable) {
            JButton cancel = button("取消", false);
            cancel.setName("study-dialog-cancel");
            cancel.addActionListener(event -> dialog.dispose());
            bindEnter(cancel);
            actions.add(cancel);
            if (destructive) {
                // 删除时默认选中取消。
                defaultButton = cancel;
            }
        }
        actions.add(accept);
        contents.add(actions, BorderLayout.SOUTH);
        dialog.setContentPane(contents);

        JRootPane root = dialog.getRootPane();
        root.setDefaultButton(defaultButton);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dismiss-dialog");
        root.getActionMap().put("dismiss-dialog", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                dialog.dispose();
            }
        });
        bindEnter(accept);

        boolean[] accepted = {false};
        accept.addActionListener(event -> {
            if (submit.getAsBoolean()) {
                accepted[0] = true;
                dialog.dispose();
            } else {
                fit(dialog, host);
            }
        });

        JComponent target = initialFocus == null ? defaultButton : initialFocus;
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                SwingUtilities.invokeLater(target::requestFocusInWindow);
            }
        });
        fit(dialog, host);
        dialog.setVisible(true);
        return accepted[0];
    }

    private static void bindEnter(JButton button) {
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "dialog-click");
        button.getActionMap().put("dialog-click", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                button.doClick();
            }
        });
    }

    private static void fit(JDialog dialog, Window host) {
        boolean open = dialog.isShowing();
        dialog.pack();
        GraphicsConfiguration monitor = open || host == null
            ? dialog.getGraphicsConfiguration() : host.getGraphicsConfiguration();
        Rectangle work = new Rectangle(monitor.getBounds());
        Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(monitor);
        work.x += taskbar.left;
        work.y += taskbar.top;
        work.width -= taskbar.left + taskbar.right;
        work.height -= taskbar.top + taskbar.bottom;

        int maxWidth = work.width - 32;
        int maxHeight = work.height - 32;
        if (host != null && host.isShowing()) {
            maxWidth = Math.min(maxWidth, host.getWidth() - 24);
            maxHeight = Math.min(maxHeight, host.getHeight() - 24);
        }
        int width = Math.min(Math.max(1, maxWidth), Math.max(408, dialog.getWidth()));
        int height = Math.min(Math.max(1, maxHeight), dialog.getHeight());
        dialog.setSize(width, height);
        if (!open) {
            dialog.setLocationRelativeTo(host);
        }
        int x = Math.max(work.x, Math.min(dialog.getX(), work.x + work.width - width));
        int y = Math.max(work.y, Math.min(dialog.getY(), work.y + work.height - height));
        dialog.setLocation(x, y);
    }

    private static final class DialogBody extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        DialogBody(JComponent body) {
            super(new BorderLayout());
            setOpaque(false);
            add(body, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            int extent = orientation == SwingConstants.VERTICAL ? visible.height : visible.width;
            return Math.max(20, extent - 20);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
