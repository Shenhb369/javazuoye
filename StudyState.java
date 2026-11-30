package studywords;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class StudyState {
    static final int DEFAULT_GOAL = 10;
    static final int MAXIMUM_GOAL = 999;

    int goal = DEFAULT_GOAL;
    long nextId = 1;
    final Map<Long, Word> words = new LinkedHashMap<>();
    final Map<LocalDate, Set<Long>> studiedByDay = new TreeMap<>();
    final TreeMap<LocalDate, CheckIn> checkIns = new TreeMap<>();

    StudyState() {
    }

    StudyState(StudyState previous) {
        goal = previous.goal;
        nextId = previous.nextId;
        words.putAll(previous.words);
        studiedByDay.putAll(previous.studiedByDay);
        checkIns.putAll(previous.checkIns);
    }

    int studiedCount(LocalDate date) {
        Set<Long> studied = studiedByDay.get(date);
        return studied == null ? 0 : studied.size();
    }

    static String cleanText(String value, String field) {
        if (value != null) {
            String cleaned = value.trim();
            if (!cleaned.isEmpty() && cleaned.chars().noneMatch(Character::isISOControl)) {
                return cleaned;
            }
        }
        throw new IllegalArgumentException(field + "不能为空或包含控制字符。");
    }

    static void validateGoal(int goal) {
        if (goal < 1 || goal > MAXIMUM_GOAL) {
            throw new IllegalArgumentException("每日目标须在 1 到 " + MAXIMUM_GOAL + " 之间。");
        }
    }
}
