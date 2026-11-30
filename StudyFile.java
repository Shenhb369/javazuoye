package studywords;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeSet;

final class StudyFile implements AutoCloseable {
    private static final String LEGACY_HEADER = "studywords\t1";
    private static final String HEADER = "studywords\t2";
    private static final String STARTER_RESOURCE = "starter.tsv";
    private static final String SUPPLEMENT_RESOURCE = "ecdict-common.tsv";
    private static final Set<Path> OPEN_DIRECTORIES = new HashSet<>();

    private final Path directory;
    private final Path dataFile;
    private final FileLock lock;

    private StudyFile(Path directory, FileLock lock) {
        this.directory = directory;
        this.dataFile = directory.resolve("study-data.tsv");
        this.lock = lock;
    }

    static synchronized StudyFile open(Path requestedDirectory) throws IOException {
        Path directory = Files.createDirectories(requestedDirectory).toRealPath();
        if (OPEN_DIRECTORIES.contains(directory)) {
            throw new IOException("该数据目录已经在使用。");
        }

        // 数据文件会被替换，用单独的锁文件防止两个窗口同时写入。
        FileChannel channel = FileChannel.open(directory.resolve("study-data.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            FileLock lock = channel.tryLock();
            if (lock == null) {
                throw new IOException("该数据目录已经在使用。");
            }
            OPEN_DIRECTORIES.add(directory);
            return new StudyFile(directory, lock);
        } catch (IOException | RuntimeException exception) {
            try {
                channel.close();
            } catch (IOException closeException) {
                exception.addSuppressed(closeException);
            }
            if (exception instanceof OverlappingFileLockException) {
                throw new IOException("该数据目录已经在使用。", exception);
            }
            throw exception;
        }
    }

    StudyState load(LocalDate firstDay) throws IOException {
        if (Files.notExists(dataFile)) {
            StudyState starter = new StudyState();
            Set<String> words = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            appendVocabulary(starter, words, firstDay, STARTER_RESOURCE);
            // 补充词库来自 Linwei 的 ECDICT，来源见 ECDICT-SOURCE.txt。
            appendVocabulary(starter, words, firstDay, SUPPLEMENT_RESOURCE);
            save(starter);
            return starter;
        }

        List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
        if (lines.size() < 2) {
            throw new IOException("学习数据格式无法识别。");
        }
        boolean legacy = LEGACY_HEADER.equals(lines.get(0));
        if (!legacy && !HEADER.equals(lines.get(0))) {
            throw new IOException("学习数据格式无法识别。");
        }

        StudyState state = new StudyState();
        Set<String> words = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        int lineIndex = 1;
        try {
            String[] settings = lines.get(lineIndex).split("\t", -1);
            require(settings.length == 3 && "settings".equals(settings[0]));
            state.goal = Integer.parseInt(settings[1]);
            StudyState.validateGoal(state.goal);
            state.nextId = Long.parseLong(settings[2]);
            require(state.nextId > 0);

            for (lineIndex = 2; lineIndex < lines.size(); lineIndex++) {
                String[] fields = lines.get(lineIndex).split("\t", -1);
                switch (fields[0]) {
                    case "word":
                        readWord(state, words, fields);
                        break;
                    case "studied":
                        readStudied(state, fields);
                        break;
                    case "checkin":
                        readCheckIn(state, fields);
                        break;
                    default:
                        throw new IllegalArgumentException("unknown type");
                }
            }
        } catch (IllegalArgumentException | DateTimeException exception) {
            throw new IOException("学习数据第 " + (lineIndex + 1) + " 行格式有误。", exception);
        }

        for (CheckIn checkIn : state.checkIns.values()) {
            if (checkIn.getStudied() > state.studiedCount(checkIn.getDate())) {
                throw new IOException("打卡快照与当日学习记录不一致。");
            }
        }
        if (legacy) {
            // 旧数据只补词一次，之后用户删掉的词不会补回。
            appendVocabulary(state, words, firstDay, SUPPLEMENT_RESOURCE);
            save(state);
        }
        return state;
    }

    private static void appendVocabulary(StudyState state, Set<String> existing, LocalDate dueDate,
                                         String resourceName) throws IOException {
        InputStream resource = StudyFile.class.getResourceAsStream("/studywords/" + resourceName);
        if (resource == null) {
            throw new IOException("找不到内置词库 " + resourceName + "。");
        }

        Set<String> sourceWords = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try (BufferedReader input = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                require(fields.length == 2);
                String english = StudyState.cleanText(fields[0], "英文单词");
                String meaning = StudyState.cleanText(fields[1], "中文释义");
                require(sourceWords.add(english));
                // 已有同名词时，保留本地的释义和学习状态。
                if (existing.add(english)) {
                    if (state.nextId == Long.MAX_VALUE) {
                        throw new IOException("词库已用完可用编号。");
                    }
                    long id = state.nextId++;
                    state.words.put(id, new Word(id, english, meaning, dueDate, false));
                }
            }
            require(!sourceWords.isEmpty());
        } catch (IllegalArgumentException exception) {
            throw new IOException("内置词库 " + resourceName + " 格式有误。", exception);
        }
    }

    private static void readWord(StudyState state, Set<String> words, String[] fields) {
        require(fields.length == 6);
        long id = readId(state, fields[1]);
        LocalDate dueDate = LocalDate.parse(fields[2]);
        require("0".equals(fields[3]) || "1".equals(fields[3]));
        boolean mistake = "1".equals(fields[3]);
        String english = StudyState.cleanText(fields[4], "英文单词");
        String meaning = StudyState.cleanText(fields[5], "中文释义");
        require(words.add(english) && !state.words.containsKey(id));
        state.words.put(id, new Word(id, english, meaning, dueDate, mistake));
    }

    private static void readStudied(StudyState state, String[] fields) {
        require(fields.length >= 3);
        LocalDate date = LocalDate.parse(fields[1]);
        require(!state.studiedByDay.containsKey(date));
        Set<Long> studied = new LinkedHashSet<>();
        for (int i = 2; i < fields.length; i++) {
            require(studied.add(readId(state, fields[i])));
        }
        state.studiedByDay.put(date, studied);
    }

    private static void readCheckIn(StudyState state, String[] fields) {
        require(fields.length == 4);
        LocalDate date = LocalDate.parse(fields[1]);
        int studied = Integer.parseInt(fields[2]);
        int goal = Integer.parseInt(fields[3]);
        StudyState.validateGoal(goal);
        require(studied >= goal && !state.checkIns.containsKey(date));
        state.checkIns.put(date, new CheckIn(date, studied, goal));
    }

    private static long readId(StudyState state, String field) {
        long id = Long.parseLong(field);
        require(id > 0 && id < state.nextId);
        return id;
    }

    private static void require(boolean condition) {
        if (!condition) {
            throw new IllegalArgumentException("invalid study data");
        }
    }

    void save(StudyState state) throws IOException {
        if (!lock.isValid()) {
            throw new IOException("学习数据已经关闭。");
        }

        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        lines.add("settings\t" + state.goal + "\t" + state.nextId);
        for (Word word : state.words.values()) {
            lines.add(String.join("\t", "word", Long.toString(word.getId()), word.getDueDate().toString(),
                    word.isMistake() ? "1" : "0", word.getEnglish(), word.getMeaning()));
        }
        for (Map.Entry<LocalDate, Set<Long>> entry : state.studiedByDay.entrySet()) {
            StringJoiner row = new StringJoiner("\t");
            row.add("studied").add(entry.getKey().toString());
            for (long id : entry.getValue()) {
                row.add(Long.toString(id));
            }
            lines.add(row.toString());
        }
        for (CheckIn checkIn : state.checkIns.values()) {
            lines.add("checkin\t" + checkIn.getDate() + "\t" + checkIn.getStudied() + "\t" + checkIn.getGoal());
        }

        Path temporaryFile = Files.createTempFile(directory, "study-data-", ".tmp");
        try {
            // 先写完临时文件再替换，避免只保存了一部分。
            Files.write(temporaryFile, lines, StandardCharsets.UTF_8);
            Files.move(temporaryFile, dataFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Override
    public void close() throws IOException {
        synchronized (StudyFile.class) {
            if (lock.channel().isOpen()) {
                try {
                    lock.channel().close();
                } finally {
                    OPEN_DIRECTORIES.remove(directory);
                }
            }
        }
    }
}
