package studywords;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::openWindow);
    }

    private static void openWindow() {
        StudyStyle.install();
        Path defaultDirectory = Paths.get(System.getProperty("user.home"), ".word-checkin");
        // 测试时可以指定单独的数据目录。
        Path directory = Paths.get(System.getProperty("wordcheckin.dataDir", defaultDirectory.toString()));
        try {
            StudyStore store = StudyStore.open(directory);
            StudyFrame window = new StudyFrame(store);
            window.setVisible(true);
        } catch (IOException error) {
            StudyDialog.info(null, "无法打开学习数据", error.getMessage() + "\n" + directory);
        }
    }
}
