package studywords;

import java.time.LocalDate;

public final class Word {
    private final long id;
    private final String english;
    private final String meaning;
    private final LocalDate dueDate;
    private final boolean mistake;

    Word(long id, String english, String meaning, LocalDate dueDate, boolean mistake) {
        this.id = id;
        this.english = english;
        this.meaning = meaning;
        this.dueDate = dueDate;
        this.mistake = mistake;
    }

    public long getId() {
        return id;
    }

    public String getEnglish() {
        return english;
    }

    public String getMeaning() {
        return meaning;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isMistake() {
        return mistake;
    }
}
