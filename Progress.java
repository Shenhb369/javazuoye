package studywords;

import java.time.LocalDate;

public final class Progress {
    private final LocalDate date;
    private final int studied;
    private final int goal;
    private final int streak;
    private final boolean checkedIn;

    Progress(LocalDate date, int studied, int goal, int streak, boolean checkedIn) {
        this.date = date;
        this.studied = studied;
        this.goal = goal;
        this.streak = streak;
        this.checkedIn = checkedIn;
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

    public int getStreak() {
        return streak;
    }

    public boolean isCheckedIn() {
        return checkedIn;
    }
}
