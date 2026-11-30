package studywords;

import static studywords.StudyStyle.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

final class StudyFrame extends JFrame {
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日");

    private enum Page {
        STUDY("今日背诵", StudyArtwork.Symbol.BOOK),
        REVIEW("生词复习", StudyArtwork.Symbol.REVIEW),
        LIBRARY("词库管理", StudyArtwork.Symbol.CARDS),
        HISTORY("打卡记录", StudyArtwork.Symbol.CALENDAR);

        final String title;
        final StudyArtwork.Symbol symbol;

        Page(String title, StudyArtwork.Symbol symbol) {
            this.title = title;
            this.symbol = symbol;
        }
    }

    private final StudyStore store;
    private final JPanel content = panel(new BorderLayout(), PAPER);
    private final JPanel workspace = panel(new BorderLayout(0, 18), PAPER);
    private final JPanel header = panel(new BorderLayout(), PAPER);
    private final JPanel heading = panel(new BorderLayout(), PAPER);
    private final JLabel title = label("", 32, Font.BOLD, INK);
    private final JLabel date = label("", 14, Font.PLAIN, MUTED);
    private final JLabel progress = label("", 24, Font.BOLD, INK);
    private final JLabel status = label("", 14, Font.PLAIN, MUTED);
    private final JButton goal = button("设置目标", true);
    private final Map<Page, JButton> navigation = new EnumMap<>(Page.class);
    private final Timer dayTimer;
    private final JPanel dock = panel(new BorderLayout(), PAPER);
    private boolean narrow;
    private boolean shortWindow;
    private JPanel studyStats;
    private Flashcard currentCard;
    private LocalDate displayedDate;
    private Page page = Page.STUDY;

    StudyFrame(StudyStore store) {
        super("单词背诵打卡系统");
        this.store = store;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setIconImages(java.util.Arrays.asList(appIcon(16), appIcon(32), appIcon(64)));
        setMinimumSize(new Dimension(560, 520));
        Dimension available = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
            .getMaximumWindowBounds().getSize();
        setSize(Math.min(1160, available.width), Math.min(768, available.height));
        setLocationRelativeTo(null);

        heading.add(title, BorderLayout.WEST);
        heading.add(date, BorderLayout.EAST);
        status.setName("status");
        status.setHorizontalAlignment(SwingConstants.CENTER);
        workspace.add(heading, BorderLayout.NORTH);
        workspace.add(content, BorderLayout.CENTER);
        workspace.add(status, BorderLayout.SOUTH);
        buildMasthead();
        buildDock();
        add(header, BorderLayout.NORTH);
        add(workspace, BorderLayout.CENTER);
        add(dock, BorderLayout.SOUTH);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                resizeLayout();
            }
        });
        resizeLayout();

        dayTimer = new Timer(30_000, event -> refreshDate());
        dayTimer.start();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeStore();
            }

            @Override
            public void windowActivated(WindowEvent event) {
                refreshDate();
            }
        });
        showPage(Page.STUDY);
    }

    private static java.awt.Image appIcon(int size) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(size, size,
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(ACCENT);
            graphics.fillRoundRect(0, 0, size, size, size / 2, size / 2);
            graphics.setFont(font(Math.round(size * 0.46f), Font.BOLD));
            java.awt.FontMetrics metrics = graphics.getFontMetrics();
            graphics.setColor(WHITE);
            graphics.drawString("Aa", (size - metrics.stringWidth("Aa")) / 2,
                (size + metrics.getAscent() - metrics.getDescent()) / 2);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private void buildMasthead() {
        JPanel brand = panel(new FlowLayout(FlowLayout.LEFT, 10, 2), PAPER);
        JLabel mark = label("Aa", 18, Font.BOLD, WHITE);
        JPanel markTile = surface(new GridBagLayout(), ACCENT, 10);
        markTile.setPreferredSize(new Dimension(39, 39));
        markTile.add(mark);
        brand.add(markTile);
        brand.add(label("单词打卡", 24, Font.BOLD, INK));
        header.add(brand, BorderLayout.WEST);
        goal.setName("set-goal");
        goal.addActionListener(event -> editGoal());
        JPanel settings = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0), PAPER);
        settings.add(goal);
        header.add(settings, BorderLayout.EAST);
    }

    private void buildDock() {
        JPanel toolbar = floating(new GridLayout(1, 0, 4, 0), 19);
        toolbar.setBorder(padding(11, 13, 13, 13));
        for (Page destination : Page.values()) {
            JButton button = button(destination.title, false);
            button.setName("nav-" + destination.name());
            button.setIcon(destination.symbol);
            button.setHorizontalTextPosition(SwingConstants.CENTER);
            button.setVerticalTextPosition(SwingConstants.BOTTOM);
            button.setIconTextGap(2);
            button.setFont(font(13, Font.BOLD));
            button.setBorder(padding(4, 8, 5, 8));
            button.addActionListener(event -> showPage(destination));
            navigation.put(destination, button);
            toolbar.add(button);
        }
        dock.add(fitWidth(toolbar, 610), BorderLayout.CENTER);
    }

    private void resizeLayout() {
        narrow = getWidth() < 690;
        shortWindow = getHeight() < 635;
        boolean compact = narrow || shortWindow;
        header.setBorder(compact ? padding(7, 12, 0, 17) : padding(21, 21, 0, 31));
        workspace.setBorder(compact ? padding(4, 17, 0, 17) : padding(14, 32, 2, 32));
        dock.setBorder(compact ? padding(1, 10, 5, 10) : padding(2, 10, 18, 10));
        ((BorderLayout) workspace.getLayout()).setVgap(compact ? 5 : 12);
        resizeStudyPage();
        revalidate();
    }

    private void resizeStudyPage() {
        if (studyStats == null) {
            return;
        }
        boolean compact = narrow || shortWindow;
        int statsHeight = 108;
        if (narrow) {
            statsHeight = 111;
        } else if (shortWindow) {
            statsHeight = 82;
        }
        ((GridLayout) studyStats.getLayout()).setRows(narrow ? 2 : 1);
        progress.setFont(font(compact ? 20 : 24, Font.BOLD));
        studyStats.setPreferredSize(new Dimension(760, statsHeight));
        studyStats.setBorder(compact ? padding(12, 21, 14, 21) : padding(17, 30, 21, 30));
        if (currentCard != null) {
            currentCard.setCompact(compact);
        }
    }

    private Progress refreshProgress() {
        Progress updated = store.getProgress();
        displayedDate = updated.getDate();
        date.setText(displayedDate.format(DISPLAY_DATE));
        progress.setText(updated.getStudied() + " / " + updated.getGoal() + " 词");
        return updated;
    }

    private void refreshDate() {
        if (!store.getProgress().getDate().equals(displayedDate)) {
            if (page == Page.LIBRARY) {
                // 跨天时刷新当前表格，让还开着的编辑窗口继续用这张表。
                refreshProgress();
                ((WordLibrary) content.getComponent(0)).refresh();
            } else {
                showPage(page);
            }
        }
    }

    private void showPage(Page destination) {
        showPage(destination, " ", -1);
    }

    private void showPage(Page destination, String feedback, long previousId) {
        page = destination;
        Progress updated = refreshProgress();
        title.setText(page.title);
        heading.setVisible(page == Page.LIBRARY || page == Page.HISTORY);
        showStatus(feedback, false);
        for (Page item : Page.values()) {
            JButton button = navigation.get(item);
            boolean selected = item == page;
            button.setBackground(selected ? ACCENT_TINT : WHITE);
            button.setForeground(selected ? ACCENT : MUTED);
            button.getAccessibleContext().setAccessibleDescription(selected ? "当前页面" : null);
        }
        getRootPane().setDefaultButton(null);
        content.removeAll();
        studyStats = null;
        currentCard = null;
        switch (page) {
            case STUDY:
            case REVIEW:
                content.add(studyPage(updated, page == Page.REVIEW, previousId));
                break;
            case LIBRARY:
                content.add(new WordLibrary(store, this::showStatus));
                break;
            case HISTORY:
                content.add(historyPage(updated));
                break;
            default:
                throw new AssertionError(page);
        }
        content.revalidate();
        content.repaint();
    }

    private JPanel studyPage(Progress current, boolean review, long previousId) {
        List<Word> queue = store.getQueue(review);
        JPanel study = panel(new BorderLayout(0, 12), PAPER);
        studyStats = statistics(current, queue.size(), review);
        JComponent card;
        if (queue.isEmpty()) {
            JPanel empty = new StudyArtwork.Card(new GridBagLayout(), review);
            empty.setPreferredSize(new Dimension(760, 175));
            empty.add(label(review ? "生词本已清空" : "今日待学习的单词已完成", 23, Font.BOLD, INK));
            card = empty;
        } else {
            currentCard = new Flashcard(nextWord(queue, previousId), current.getDate(), review);
            card = currentCard;
        }
        study.add(fitWidth(studyStats, 760), BorderLayout.SOUTH);
        study.add(fitWidth(card, 760), BorderLayout.CENTER);
        resizeStudyPage();
        return study;
    }

    private Word nextWord(List<Word> queue, long previousId) {
        for (int index = 0; index < queue.size(); index++) {
            if (queue.get(index).getId() == previousId) {
                // 翻到队尾后从第一张继续。
                return queue.get((index + 1) % queue.size());
            }
        }
        return queue.get(0);
    }

    private JPanel fitWidth(JComponent item, int width) {
        JPanel wrapper = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                java.awt.Insets insets = getInsets();
                return new Dimension(width, item.getPreferredSize().height + insets.top + insets.bottom);
            }

            @Override
            public void doLayout() {
                java.awt.Insets insets = getInsets();
                int height = Math.max(0, getHeight() - insets.top - insets.bottom);
                int childHeight = Math.min(height, item.getPreferredSize().height);
                int childWidth = Math.min(width, getWidth());
                item.setBounds((getWidth() - childWidth) / 2, insets.top + (height - childHeight) / 2,
                    childWidth, childHeight);
            }
        };
        wrapper.setBackground(PAPER);
        wrapper.add(item);
        return wrapper;
    }

    private JPanel statistics(Progress current, int remaining, boolean review) {
        JPanel stats = floating(new GridLayout(1, 4, 13, 0), 18);
        progress.setName("daily-progress");
        stats.add(statistic("今日进度", progress));
        stats.add(statistic(review ? "待复习" : "待学习", label(remaining + " 词", 24, Font.BOLD, INK)));
        stats.add(statistic("连续打卡", label(current.getStreak() + " 天", 24, Font.BOLD, INK)));
        JLabel state = current.isCheckedIn() ? label("已打卡", 24, Font.BOLD, ACCENT)
            : label("待完成", 24, Font.BOLD, INK);
        stats.add(statistic("今日状态", state));
        return stats;
    }

    private JPanel statistic(String text, JLabel value) {
        JPanel item = panel(new GridLayout(2, 1, 0, 4), WHITE);
        value.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel caption = label(text, 14, Font.PLAIN, MUTED);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        caption.setBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, LINE));
        item.add(value);
        item.add(caption);
        return item;
    }

    private final class Flashcard extends StudyArtwork.Card {
        private final JTextPane english;
        private final JScrollPane englishScroll;
        private final JScrollPane meaningScroll;
        private final JLabel mode;
        private final String wordFont = new Font("Consolas", Font.PLAIN, 56).getFamily();
        private Boolean compactLayout;

        Flashcard(Word word, LocalDate dateShown, boolean review) {
            super(new BorderLayout(), review);
            mode = label(review ? "生词复习" : "今日背诵", 14, Font.BOLD, INK);
            add(mode, BorderLayout.NORTH);
            JPanel text = panel(new BorderLayout(0, 6), PAPER);
            text.setOpaque(false);
            english = cardText(word.getEnglish(), 56, Font.PLAIN, INK);
            english.setName("flashcard-english");
            english.getAccessibleContext().setAccessibleName("英文单词");
            JTextPane meaning = cardText("", 22, Font.PLAIN, MUTED);
            meaning.setName("flashcard-meaning");
            meaning.getAccessibleContext().setAccessibleName("中文释义");
            englishScroll = cardScroll(english, 680, 94, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            meaningScroll = cardScroll(meaning, 680, 42, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            englishScroll.setOpaque(false);
            englishScroll.getViewport().setOpaque(false);
            meaningScroll.setOpaque(false);
            meaningScroll.getViewport().setOpaque(false);
            text.add(englishScroll, BorderLayout.NORTH);
            text.add(meaningScroll, BorderLayout.CENTER);
            add(text, BorderLayout.CENTER);

            JPanel actions = panel(new FlowLayout(FlowLayout.CENTER, 12, 0), PAPER);
            actions.setOpaque(false);
            JButton reveal = flashcardButton("查看释义", true);
            reveal.setName("reveal");
            JButton wrong = flashcardButton("还没记住", false);
            wrong.setName("wrong");
            JButton right = flashcardButton("记住了", true);
            right.setName("right");
            // 点开释义后才显示作答按钮。
            wrong.setVisible(false);
            right.setVisible(false);
            reveal.addActionListener(event -> {
                meaning.setText(word.getMeaning());
                meaning.setCaretPosition(0);
                reveal.setVisible(false);
                wrong.setVisible(true);
                right.setVisible(true);
                StudyFrame.this.getRootPane().setDefaultButton(null);
                right.requestFocusInWindow();
            });
            wrong.addActionListener(event -> answer(word, false, dateShown));
            right.addActionListener(event -> answer(word, true, dateShown));
            actions.add(reveal);
            actions.add(wrong);
            actions.add(right);
            add(actions, BorderLayout.SOUTH);
            StudyFrame.this.getRootPane().setDefaultButton(reveal);
        }

        void setCompact(boolean compact) {
            if (compactLayout != null && compactLayout == compact) {
                return;
            }
            compactLayout = compact;
            mode.setVisible(!compact);
            setBorder(compact ? padding(9, 12, 11, 12) : padding(19, 24, 24, 24));
            ((BorderLayout) getLayout()).setVgap(compact ? 6 : 10);
            englishScroll.setPreferredSize(new Dimension(680, compact ? 71 : 94));
            meaningScroll.setPreferredSize(new Dimension(680, compact ? 36 : 42));
            SimpleAttributeSet style = new SimpleAttributeSet();
            String family = Font.DIALOG.equals(wordFont) ? Font.MONOSPACED : wordFont;
            int size = compact ? 38 : 56;
            english.setFont(new Font(family, Font.PLAIN, size));
            StyleConstants.setFontFamily(style, family);
            StyleConstants.setFontSize(style, size);
            english.getStyledDocument().setCharacterAttributes(0, english.getDocument().getLength(), style, false);
        }
    }

    private JTextPane cardText(String text, int size, int style, Color color) {
        JTextPane area = new JTextPane();
        area.setText(text);
        area.setCaretPosition(0);
        SimpleAttributeSet alignment = new SimpleAttributeSet();
        StyleConstants.setAlignment(alignment, StyleConstants.ALIGN_CENTER);
        area.setParagraphAttributes(alignment, false);
        area.setFont(font(size, style));
        area.setForeground(color);
        area.setOpaque(false);
        area.setEditable(false);
        area.setBorder(padding(4, 10, 4, 10));
        return area;
    }

    private void answer(Word word, boolean remembered, LocalDate dateShown) {
        // 跨天后先换卡，再记录新一天的作答。
        if (!store.getProgress().getDate().equals(dateShown)) {
            showPage(page, "日期已更新，请重新查看卡片。", -1);
            return;
        }
        boolean alreadyCheckedIn = store.getProgress().isCheckedIn();
        try {
            Progress after = store.answer(word.getId(), remembered);
            String feedback = remembered ? "已记录「记住了」。" : "已保留在生词本。";
            if (!alreadyCheckedIn && after.isCheckedIn()) {
                feedback += " 已完成今日打卡。";
            }
            showPage(page, feedback, word.getId());
        } catch (IOException | IllegalArgumentException error) {
            showStatus(error.getMessage(), true);
        }
    }

    private void editGoal() {
        JTextField input = new JTextField(Integer.toString(store.getProgress().getGoal()), 21);
        input.setName("goal-input");
        outline(input, 10);
        input.selectAll();
        JLabel prompt = label("每日学习词数（1–999）", 14, Font.BOLD, INK);
        prompt.setLabelFor(input);
        JLabel error = label("", 13, Font.PLAIN, RED);
        error.setName("goal-error");
        error.setVisible(false);
        JPanel body = panel(new BorderLayout(0, 9), WHITE);
        body.add(prompt, BorderLayout.NORTH);
        body.add(input, BorderLayout.CENTER);
        body.add(error, BorderLayout.SOUTH);
        boolean saved = StudyDialog.confirm(this, "设置目标", body, "保存目标", false, input, () -> {
            try {
                store.setGoal(Integer.parseInt(input.getText().trim()));
                return true;
            } catch (IllegalArgumentException invalid) {
                error.setText("请输入 1 到 999 之间的整数。");
            } catch (IOException failure) {
                error.setText(failure.getMessage());
            }
            error.setVisible(true);
            input.requestFocusInWindow();
            return false;
        });
        if (saved) {
            Progress updated = store.getProgress();
            String feedback = updated.isCheckedIn() ? "已保存目标，今日已打卡。" : "已保存每日目标。";
            // 原地更新提示，保留词库搜索。
            if (page == Page.LIBRARY) {
                refreshProgress();
                showStatus(feedback, false);
            } else {
                showPage(page, feedback, -1);
            }
        }
    }

    private JPanel historyPage(Progress current) {
        List<CheckIn> history = store.getHistory();
        JPanel historyPanel = panel(new BorderLayout(0, 17), PAPER);
        JPanel metrics = panel(new GridLayout(1, 3, 12, 0), PAPER);
        metrics.add(metric("今日状态", current.isCheckedIn() ? "已打卡" : "待完成"));
        metrics.add(metric("连续打卡", current.getStreak() + " 天"));
        metrics.add(metric("累计打卡", history.size() + " 天"));
        historyPanel.add(metrics, BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(new String[] {"日期", "达标时学习量", "当时目标"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (CheckIn item : history) {
            model.addRow(new Object[] {item.getDate(), item.getStudied() + " 词", item.getGoal() + " 词"});
        }
        JTable table = new JTable(model);
        table.setName("history-table");
        historyPanel.add(tableScroll(table), BorderLayout.CENTER);
        if (history.isEmpty()) {
            historyPanel.add(label("达到每日目标后，记录会显示在这里。", 14, Font.PLAIN, MUTED),
                BorderLayout.SOUTH);
        }
        return historyPanel;
    }

    private JPanel metric(String caption, String value) {
        JPanel metric = surface(new GridLayout(2, 1, 0, 8), WHITE, 16);
        metric.setBorder(padding(18, 19, 18, 19));
        metric.add(label(caption, 14, Font.PLAIN, MUTED));
        metric.add(label(value, 23, Font.BOLD, INK));
        return metric;
    }

    private void showStatus(String feedback, boolean error) {
        status.setForeground(error ? RED : MUTED);
        status.setText(feedback);
    }

    private void closeStore() {
        dayTimer.stop();
        try {
            store.close();
        } catch (IOException error) {
            StudyDialog.info(this, "关闭学习数据", error.getMessage());
        } finally {
            dispose();
        }
    }

}
