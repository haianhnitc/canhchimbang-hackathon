package vn.eduone.lesson.service;

import org.springframework.stereotype.Component;
import vn.eduone.lesson.entity.QuizAnswer;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses the raw quiz text the AI flow returns into structured questions.
 *
 * Expected format (repeated per question, one field per line):
 *   #Question: nội dung câu hỏi
 *   #Option: A. Con mèo / B. Con chó / C. Con lợn / D. Con gà
 *   #Answer: A
 *
 * Tolerant of blank lines, extra surrounding whitespace, and lower-case answer
 * letters. A question is emitted once it has both a question text and a valid
 * A–D answer.
 */
@Component
public class QuizTextParser {

    public record ParsedQuestion(String question, String options, QuizAnswer answer) {
    }

    public List<ParsedQuestion> parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return List.of();
        }

        List<ParsedQuestion> result = new ArrayList<>();
        String question = null;
        String options = null;
        QuizAnswer answer = null;

        for (String line : rawText.split("\\r?\\n")) {
            String trimmed = line.strip();
            if (trimmed.isEmpty()) {
                continue;
            }

            if (startsWithField(trimmed, "#Question")) {
                // A new question begins; flush the previous one if it was complete.
                if (question != null && answer != null) {
                    result.add(new ParsedQuestion(question, options, answer));
                }
                question = valueAfterColon(trimmed);
                options = null;
                answer = null;
            } else if (startsWithField(trimmed, "#Option")) {
                options = valueAfterColon(trimmed);
            } else if (startsWithField(trimmed, "#Answer")) {
                answer = parseAnswer(valueAfterColon(trimmed));
            }
            // Unrecognized lines are ignored.
        }

        // Flush the last question.
        if (question != null && answer != null) {
            result.add(new ParsedQuestion(question, options, answer));
        }
        return result;
    }

    private boolean startsWithField(String line, String field) {
        return line.regionMatches(true, 0, field, 0, field.length());
    }

    private String valueAfterColon(String line) {
        int idx = line.indexOf(':');
        return idx >= 0 ? line.substring(idx + 1).strip() : "";
    }

    private QuizAnswer parseAnswer(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        // Take the first letter so "A", "A.", "Đáp án A" all resolve.
        for (char c : value.toUpperCase().toCharArray()) {
            if (c >= 'A' && c <= 'D') {
                return QuizAnswer.valueOf(String.valueOf(c));
            }
        }
        return null;
    }
}
