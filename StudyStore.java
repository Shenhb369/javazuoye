package studywords;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class StudyStore implements AutoCloseable {
    private final StudyFile file;
    private final Clock clock;
    private StudyState state;

    private StudyStore(StudyFile file, Clock clock, StudyState state) {
        this.file = file;
        this.clock = clock;
        this.state = state;
    }

    public static StudyStore open(Path directory) throws IOException {
        return open(directory, Clock.systemDefaultZone());
    }

    public static StudyStore open(Path directory, Clock clock) throws IOException {
        LocalDate firstDay = LocalDate.now(Objects.requireNonNull(clock, "clock"));
        StudyFile file = StudyFile.open(directory);
        try {
            return new StudyStore(file, clock, file.load(firstDay));
        } catch (IOException | RuntimeException exception) {
            try {
                file.close();
            } catch (IOException closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }

    public synchronized List<Word> listWords() {
        return new ArrayList<>(state.words.values());
    }

    public synchronized Word addWord(String english, String meaning) throws IOException {
        if (state.nextId == Long.MAX_VALUE) {
            throw new IOException("词库已用完可用编号。");
        }

        StudyState next = new StudyState(state);
        long id = next.nextId++;
        Word word = createWord(id, english, meaning, LocalDate.now(clock), false);
        next.words.put(id, word);
        commit(next);
        return word;
    }

    public synchronized Word updateWord(long id, String english, String meaning) throws IOException {
        Word existing = findWord(id);
        Word word = createWord(id, english, meaning, existing.getDueDate(), existing.isMistake());
        StudyState next = new StudyState(state);
        next.words.put(id, word);
        commit(next);
        return word;
    }

    public synchronized void deleteWord(long id) throws IOException {
        findWord(id);
        StudyState next = new StudyState(state);
        next.words.remove(id);
        commit(next);
    }

    public synchronized List<Word> getQueue(boolean review) {
        LocalDate today = LocalDate.now(clock);
        List<Word> queue = new ArrayList<>();
        for (Word word : state.words.values()) {
            // 复习页只显示生词，背诵页显示已经到期的词。
            boolean eligible = review ? word.isMistake() : !word.getDueDate().isAfter(today);
            if (eligible) {
                queue.add(word);
            }
        }
        queue.sort(Comparator.comparing(Word::getDueDate).thenComparingLong(Word::getId));
        return queue;
    }

    public synchronized Progress answer(long id, boolean remembered) throws IOException {
        Word word = findWord(id);
        LocalDate today = LocalDate.now(clock);
        StudyState next = new StudyState(state);
        // 答完的词明天再进背诵列表，没记住的词今天还能在生词页练。
        next.words.put(id, new Word(id, word.getEnglish(), word.getMeaning(), today.plusDays(1), !remembered));

        Set<Long> alreadyStudied = next.studiedByDay.get(today);
        // 同一个词每天只计一次。
        Set<Long> studied = alreadyStudied == null ? new LinkedHashSet<>() : new LinkedHashSet<>(alreadyStudied);
        studied.add(id);
        next.studiedByDay.put(today, studied);
        checkInIfAtGoal(next, today);
        commit(next);
        return progressFor(today);
    }

    public synchronized Progress getProgress() {
        return progressFor(LocalDate.now(clock));
    }

    public synchronized Progress setGoal(int goal) throws IOException {
        StudyState.validateGoal(goal);
        LocalDate today = LocalDate.now(clock);
        StudyState next = new StudyState(state);
        next.goal = goal;
        checkInIfAtGoal(next, today);
        commit(next);
        return progressFor(today);
    }

    public synchronized List<CheckIn> getHistory() {
        return new ArrayList<>(state.checkIns.descendingMap().values());
    }

    @Override
    public synchronized void close() throws IOException {
        file.close();
    }

    private Word findWord(long id) {
        Word word = state.words.get(id);
        if (word == null) {
            throw new IllegalArgumentException("找不到这条单词。");
        }
        return word;
    }

    private Word createWord(long id, String english, String meaning, LocalDate dueDate, boolean mistake) {
        String cleanedEnglish = StudyState.cleanText(english, "英文单词");
        String cleanedMeaning = StudyState.cleanText(meaning, "中文释义");
        for (Word existing : state.words.values()) {
            if (existing.getId() != id && existing.getEnglish().equalsIgnoreCase(cleanedEnglish)) {
                throw new IllegalArgumentException("词库中已有这个单词。");
            }
        }
        return new Word(id, cleanedEnglish, cleanedMeaning, dueDate, mistake);
    }

    private void commit(StudyState next) throws IOException {
        // 文件写成功后再更新界面所用的数据。
        file.save(next);
        state = next;
    }

    private static void checkInIfAtGoal(StudyState next, LocalDate date) {
        int studied = next.studiedCount(date);
        if (studied >= next.goal) {
            // 保留今天第一次达标时的词数和目标。
            next.checkIns.putIfAbsent(date, new CheckIn(date, studied, next.goal));
        }
    }

    private Progress progressFor(LocalDate today) {
        boolean checkedIn = state.checkIns.containsKey(today);
        // 今天还没打卡，就从昨天开始往前数连续天数。
        LocalDate first = checkedIn || today.equals(LocalDate.MIN) ? today : today.minusDays(1);
        int streak = 0;
        for (LocalDate day = first; state.checkIns.containsKey(day); day = day.minusDays(1)) {
            streak++;
            if (day.equals(LocalDate.MIN)) {
                break;
            }
        }
        return new Progress(today, state.studiedCount(today), state.goal, streak, checkedIn);
    }
}
