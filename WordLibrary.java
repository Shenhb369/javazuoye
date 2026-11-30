package studywords;

import static studywords.StudyStyle.*;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;

final class WordLibrary extends JPanel {
    private final StudyStore store;
    private final BiConsumer<String, Boolean> showStatus;
    private final JTextField search = new JTextField();
    private final JLabel count = label("", 13, Font.PLAIN, MUTED);
    private final WordTableModel model = new WordTableModel();
    private final JTable table = new WordTable(model);
    private final JButton edit = button("编辑", false);
    private final JButton delete = button("删除", false);

    WordLibrary(StudyStore store, BiConsumer<String, Boolean> showStatus) {
        super(new BorderLayout(0, 16));
        this.store = store;
        this.showStatus = showStatus;
        setBackground(PAPER);

        JButton add = button("新增单词", true);
        add.setName("add-word");
        edit.setName("edit-word");
        delete.setName("delete-word");
        delete.setForeground(RED);

        JLabel searchLabel = label("搜索", 14, Font.BOLD, INK);
        searchLabel.setLabelFor(search);
        search.setName("word-search");
        search.setBackground(WHITE);
        search.setToolTipText("搜索英文单词或中文释义");
        search.getAccessibleContext().setAccessibleDescription("输入英文单词或中文释义");
        outline(search, 9);
        search.setPreferredSize(new Dimension(236, add.getPreferredSize().height));

        JPanel filter = panel(new BorderLayout(12, 0), PAPER);
        filter.add(searchLabel, BorderLayout.WEST);
        filter.add(search, BorderLayout.CENTER);
        filter.add(count, BorderLayout.EAST);

        JPanel actions = panel(new BorderLayout(8, 0), PAPER);
        actions.add(edit, BorderLayout.WEST);
        actions.add(delete, BorderLayout.CENTER);
        actions.add(add, BorderLayout.EAST);

        JPanel actionRow = panel(new BorderLayout(), PAPER);
        actionRow.add(actions, BorderLayout.EAST);
        JPanel toolbar = panel(new BorderLayout(16, 8), PAPER);
        toolbar.add(filter, BorderLayout.WEST);
        toolbar.add(actionRow, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);
        Runnable reflowToolbar = () -> {
            if (getWidth() == 0) {
                return;
            }
            BorderLayout layout = (BorderLayout) toolbar.getLayout();
            int needed = filter.getPreferredSize().width + actionRow.getPreferredSize().width + layout.getHgap();
            boolean stacked = getWidth() < needed;
            String actionPosition = stacked ? BorderLayout.SOUTH : BorderLayout.EAST;
            if (!actionPosition.equals(layout.getConstraints(actionRow))) {
                toolbar.remove(filter);
                toolbar.remove(actionRow);
                toolbar.add(filter, stacked ? BorderLayout.CENTER : BorderLayout.WEST);
                toolbar.add(actionRow, actionPosition);
                toolbar.revalidate();
                toolbar.repaint();
            }
        };
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                reflowToolbar.run();
            }
        });
        count.addPropertyChangeListener("text", event -> reflowToolbar.run());

        table.setName("word-table");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(235);
        table.getColumnModel().getColumn(1).setPreferredWidth(510);
        table.getColumnModel().getColumn(2).setPreferredWidth(145);
        table.getColumnModel().getColumn(2).setMinWidth(105);
        table.getColumnModel().getColumn(2).setMaxWidth(180);
        add(tableScroll(table), BorderLayout.CENTER);

        add.addActionListener(event -> editWord(null));
        edit.addActionListener(event -> editWord(selectedWord()));
        delete.addActionListener(event -> deleteWord());
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && table.rowAtPoint(event.getPoint()) >= 0) {
                    editWord(selectedWord());
                }
            }
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refresh();
            }
        });
        refresh();
    }

    void refresh() {
        String term = search.getText().trim().toLowerCase(Locale.ROOT);
        List<Word> all = store.listWords();
        model.today = store.getProgress().getDate();
        model.rows.clear();
        for (Word word : all) {
            if (word.getEnglish().toLowerCase(Locale.ROOT).contains(term)
                    || word.getMeaning().toLowerCase(Locale.ROOT).contains(term)) {
                model.rows.add(word);
            }
        }
        model.fireTableDataChanged();
        count.setText(term.isEmpty() ? "共 " + all.size() + " 词"
            : "匹配 " + model.rows.size() + " / " + all.size() + " 词");
        updateActions();
    }

    private void updateActions() {
        boolean selected = selectedWord() != null;
        edit.setEnabled(selected);
        delete.setEnabled(selected);
    }

    private Word selectedWord() {
        int index = table.getSelectedRow();
        return index >= 0 && index < model.rows.size() ? model.rows.get(index) : null;
    }

    private void editWord(Word existing) {
        JTextField english = new JTextField(existing == null ? "" : existing.getEnglish(), 19);
        JTextField meaning = new JTextField(existing == null ? "" : existing.getMeaning(), 19);
        english.setName("word-english-input");
        meaning.setName("word-meaning-input");
        outline(english, 8);
        outline(meaning, 8);
        english.setBackground(WHITE);
        meaning.setBackground(WHITE);

        JLabel englishLabel = label("英文单词", 14, Font.BOLD, INK);
        englishLabel.setLabelFor(english);
        JLabel meaningLabel = label("中文释义", 14, Font.BOLD, INK);
        meaningLabel.setLabelFor(meaning);

        JPanel labels = panel(new GridLayout(2, 1, 0, 12), WHITE);
        labels.add(englishLabel);
        labels.add(meaningLabel);
        JPanel inputs = panel(new GridLayout(2, 1, 0, 12), WHITE);
        inputs.add(english);
        inputs.add(meaning);
        JPanel fields = panel(new BorderLayout(16, 0), WHITE);
        fields.setBorder(padding(8, 3, 8, 3));
        fields.add(labels, BorderLayout.WEST);
        fields.add(inputs, BorderLayout.CENTER);
        JTextArea errorText = dialogText("", Font.PLAIN, true);
        JPanel body = panel(new BorderLayout(0, 6), WHITE);
        body.add(fields, BorderLayout.CENTER);
        body.add(errorText, BorderLayout.SOUTH);
        String dialogTitle = existing == null ? "新增单词" : "编辑单词";

        StudyDialog.confirm(this, dialogTitle, body, "保存", false, english, () -> {
            try {
                if (existing == null) {
                    store.addWord(english.getText(), meaning.getText());
                    // 清掉搜索条件，让刚加的词显示在表里。
                    search.setText("");
                    showStatus.accept("已新增词条。", false);
                } else {
                    store.updateWord(existing.getId(), english.getText(), meaning.getText());
                    showStatus.accept("已保存词条。", false);
                }
                refresh();
                return true;
            } catch (IOException | IllegalArgumentException error) {
                errorText.setText(error.getMessage());
                errorText.setCaretPosition(0);
                errorText.setVisible(true);
                return false;
            }
        });
    }

    private void deleteWord() {
        Word selected = selectedWord();
        if (selected == null) {
            return;
        }
        JTextArea name = dialogText(selected.getEnglish(), Font.BOLD, false);
        JTextArea consequences = dialogText("删除后，单词将从词库和生词本移除。已有打卡记录会保留。", Font.PLAIN, false);
        JTextArea errorText = dialogText("", Font.PLAIN, true);
        JPanel body = panel(new BorderLayout(0, 9), WHITE);
        body.add(name, BorderLayout.NORTH);
        body.add(consequences, BorderLayout.CENTER);
        body.add(errorText, BorderLayout.SOUTH);

        StudyDialog.confirm(this, "删除词条", body, "删除", true, null, () -> {
            try {
                store.deleteWord(selected.getId());
                refresh();
                showStatus.accept("已删除词条。", false);
                return true;
            } catch (IOException | IllegalArgumentException error) {
                errorText.setText(error.getMessage());
                errorText.setCaretPosition(0);
                errorText.setVisible(true);
                return false;
            }
        });
    }

    private static JTextArea dialogText(String content, int weight, boolean error) {
        JTextArea text = StudyDialog.message(content);
        text.setFont(font(14, weight));
        text.setForeground(error ? RED : INK);
        text.setFocusable(false);
        text.setVisible(!error);
        return text;
    }

    private static final class WordTable extends JTable {
        WordTable(WordTableModel model) {
            super(model);
            setToolTipText("");
        }

        @Override
        public String getToolTipText(MouseEvent event) {
            int row = rowAtPoint(event.getPoint());
            int column = columnAtPoint(event.getPoint());
            if (row < 0 || column < 0) {
                return null;
            }
            int contentWidth = prepareRenderer(getCellRenderer(row, column), row, column).getPreferredSize().width;
            if (contentWidth <= getCellRect(row, column, false).width) {
                return null;
            }
            String value = getValueAt(row, column).toString()
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            return "<html><div style='width: 250px'>" + value + "</div></html>";
        }
    }

    private static final class WordTableModel extends AbstractTableModel {
        private final List<Word> rows = new ArrayList<>();
        private final String[] columns = {"英文单词", "中文释义", "学习状态"};
        private LocalDate today;

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Word word = rows.get(row);
            switch (column) {
                case 0:
                    return word.getEnglish();
                case 1:
                    return word.getMeaning();
                default:
                    if (word.isMistake()) {
                        return "待复习";
                    }
                    return word.getDueDate().isAfter(today) ? "已学习" : "待学习";
            }
        }
    }
}
