package studywords;

import java.time.LocalDate;

// 保存当天达标时的词数和目标。
public final class CheckIn {
    private final LocalDate date;
    private final int studied;
    private final int goal;

    CheckIn(LocalDate date, int studied, int goal) {
        this.date = date;
        this.studied = studied;
        this.goal = goal;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getStudied() {
        return studied;
    }

    public int getGoal() {
        return goal;
    }
}
