package com.fiscaloracle.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Local answer deck. The question is never entered, stored or used as input. */
final class RegisterAnswers {
    private final AppLanguage language;
    private final List<Answer> answers = new ArrayList<>();

    static final class Answer {
        final String id;
        final String text;
        final boolean gentle;

        private Answer(String id, String verdict, String punchline, boolean gentle) {
            this.id = id;
            this.text = verdict + ". " + punchline;
            this.gentle = gentle;
        }
    }

    RegisterAnswers(AppLanguage language, JSONArray data) {
        this.language = language;
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject row = data.optJSONObject(i);
            if (row == null || !(row.opt("gentle") instanceof Boolean)
                    || !(row.opt("id") instanceof String) || !(row.opt("text") instanceof String)) continue;
            String verdict;
            switch (row.optString("verdict")) {
                case "yes": verdict = "ДА"; break;
                case "no": verdict = "НЕТ"; break;
                case "later": verdict = "ПОЗЖЕ"; break;
                default: continue;
            }
            String id = row.optString("id").trim();
            String text = row.optString("text").trim();
            if (id.isEmpty() || text.isEmpty() || text.contains("\n") || text.contains("\r") || !seen.add(id)) continue;
            answers.add(new Answer(id, language.text(verdict), text, row.optBoolean("gentle")));
        }
    }

    Answer pick(Random random, boolean support, String previousId) {
        List<Answer> pool = new ArrayList<>();
        for (Answer answer : answers) {
            if ((!support || answer.gentle) && !answer.id.equals(previousId)) pool.add(answer);
        }
        if (pool.isEmpty()) {
            // Missing or damaged assets must never relax support mode or repeat the last answer.
            pool.add(new Answer("backup-yes", language.text("ДА"), language.text("Улыбка уже в пакете."), true));
            pool.add(new Answer("backup-no", language.text("НЕТ"),
                    language.text("Касса сняла с тебя одну лишнюю заботу."), true));
            pool.add(new Answer("backup-later", language.text("ПОЗЖЕ"), language.text("Касса бережёт твоё место."), true));
            for (int i = 0; i < pool.size(); i++) {
                if (pool.get(i).id.equals(previousId)) {
                    pool.remove(i);
                    break;
                }
            }
        }
        return pool.get(random.nextInt(pool.size()));
    }
}
