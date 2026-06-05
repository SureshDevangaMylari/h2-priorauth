package com.automation.ai;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Loads clinical question → answer mappings from Excel (.xlsx) or CSV.
 *
 * <p>CSV supports two layouts (auto-detected):
 * <ol>
 *   <li><b>Alternating rows</b> — line 1 question, line 2 answer, repeat (no header required)</li>
 *   <li><b>Same-line pairs</b> — {@code question,answer} or {@code section,question,answer}</li>
 * </ol>
 *
 * Excel: columns section (optional), question, answer.
 */
public class ClinicalQALookupService {

    private static final Logger logger = LoggerFactory.getLogger(ClinicalQALookupService.class);
    private static final DataFormatter FORMATTER = new DataFormatter();

    public record QAEntry(String section, String question, String answer) {}

    private final List<QAEntry> entries;

    public ClinicalQALookupService(String lookupPath) throws IOException {
        Path path = Paths.get(lookupPath);
        if (!Files.exists(path)) {
            throw new IOException("Clinical Q/A lookup file not found: " + lookupPath);
        }
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            entries = loadCsv(path);
        } else if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
            entries = loadExcel(path);
        } else {
            throw new IOException("Unsupported lookup format (use .csv, .xlsx, or .xls): " + lookupPath);
        }
        logger.info("Loaded {} clinical Q/A entries from {}", entries.size(), lookupPath);
    }

    public List<QAEntry> getEntries() {
        return List.copyOf(entries);
    }

    /** Finds the answer for a question by matching question text across all rows. */
    public Optional<String> findAnswer(String questionOnScreen) {
        return findEntry(questionOnScreen).map(QAEntry::answer);
    }

    /** Finds the best-matching question/answer row for text read from the screen. */
    public Optional<QAEntry> findEntry(String questionOnScreen) {
        if (questionOnScreen == null || questionOnScreen.isBlank()) {
            return Optional.empty();
        }
        String normQ = normalize(questionOnScreen);

        QAEntry best = null;
        int bestScore = 0;
        for (QAEntry e : entries) {
            int score = questionMatchScore(normQ, normalize(e.question()));
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        if (best == null || bestScore < 50) {
            return Optional.empty();
        }
        return Optional.of(best);
    }

    /**
     * Picks the on-screen radio/checkbox option that best matches the lookup answer text.
     * Handles shortened UI labels (e.g. file: "This study is requested for evaluation of
     * cancer or a tumor." → screen: "Cancer or tumor").
     */
    public static String matchToOption(String lookupAnswer, List<String> options) {
        if (lookupAnswer == null || lookupAnswer.isBlank() || options == null || options.isEmpty()) {
            return lookupAnswer;
        }
        String normA = collapseArticles(normalize(lookupAnswer));
        String corePhrase = collapseArticles(coreAnswerPhrase(lookupAnswer));

        int bestScore = 0;
        String bestScoredOption = null;

        for (String opt : options) {
            if (opt == null || opt.isBlank()) continue;
            String normO = collapseArticles(normalize(opt));
            int score = optionMatchScore(normO, normA, corePhrase);
            if (score > bestScore) {
                bestScore = score;
                bestScoredOption = opt;
            }
        }
        if (bestScoredOption != null && bestScore >= 20) return bestScoredOption;
        return lookupAnswer;
    }

    private static int optionMatchScore(String normO, String normA, String corePhrase) {
        if (normO.equals(normA) || normO.equals(corePhrase)) {
            return 200;
        }
        int score = meaningfulTokenOverlap(normO, normA) * 15;
        score += meaningfulTokenOverlap(normO, corePhrase) * 20;
        if (normA.contains(normO) || normO.contains(normA)) score += 40;
        if (!corePhrase.isBlank() && (corePhrase.contains(normO) || normO.contains(corePhrase))) score += 50;
        return score;
    }
    static String coreAnswerPhrase(String lookupAnswer) {
        String norm = normalize(lookupAnswer);
        for (String prefix : ANSWER_PREFIXES) {
            if (norm.startsWith(prefix)) {
                return norm.substring(prefix.length()).trim();
            }
        }
        return norm;
    }

    private static final String[] ANSWER_PREFIXES = {
            "this study is requested for evaluation of ",
            "this study is being ordered for ",
            "this study is for ",
            "the study is for ",
            "the request is not for ",
            "this is a requests for a ",
            "this is a request for a ",
            "the patient did have ",
            "the patient did not have ",
            "an ercp is not planned nor being considered for this patient",
            "a mrcp or bile duct problem is the reason for this request",
    };

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "this", "that", "is", "are", "was", "were", "for", "of", "to", "in", "on",
            "or", "and", "not", "with", "without", "being", "study", "requested", "ordered", "evaluation",
            "patient", "have", "has", "did", "any", "other", "listed"));

    private static String collapseArticles(String norm) {
        if (norm == null || norm.isBlank()) return "";
        return norm.replaceAll("\\ba\\b", " ").replaceAll("\\s+", " ").trim();
    }

    private static int meaningfulTokenOverlap(String a, String b) {
        if (a.isBlank() || b.isBlank()) return 0;
        String[] ta = a.split(" ");
        String[] tb = b.split(" ");
        int count = 0;
        for (String wa : ta) {
            if (wa.length() < 3 || STOP_WORDS.contains(wa)) continue;
            for (String wb : tb) {
                if (wa.equals(wb)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private static int questionMatchScore(String normScreen, String normExcel) {
        if (normScreen.equals(normExcel)) {
            return 100;
        }
        int score;
        if (normScreen.contains(normExcel) || normExcel.contains(normScreen)) {
            score = 80;
        } else {
            int overlap = tokenOverlap(normScreen, normExcel);
            if (overlap >= 3) {
                score = 50 + Math.min(overlap * 5, 30);
            } else {
                score = overlap * 10;
            }
        }
        score += distinguishingKeywordBonus(normScreen, normExcel);
        return score;
    }

    /** Boost exact matches on words that differentiate similar questions (requested vs ordered). */
    private static int distinguishingKeywordBonus(String normScreen, String normExcel) {
        int bonus = 0;
        bonus += keywordPairBonus(normScreen, normExcel, "requested", "ordered");
        bonus += keywordPairBonus(normScreen, normExcel, "mri", "ct");
        bonus += keywordPairBonus(normScreen, normExcel, "hip", "lumbar");
        bonus += keywordPairBonus(normScreen, normExcel, "thoracic", "lumbar");
        return bonus;
    }

    private static int keywordPairBonus(String a, String b, String kwA, String kwB) {
        boolean aHasA = a.contains(kwA);
        boolean aHasB = a.contains(kwB);
        boolean bHasA = b.contains(kwA);
        boolean bHasB = b.contains(kwB);
        if (aHasA && bHasA) return 25;
        if (aHasB && bHasB) return 25;
        if ((aHasA && bHasB) || (aHasB && bHasA)) return -40;
        return 0;
    }

    private static int tokenOverlap(String a, String b) {
        String[] ta = a.split(" ");
        String[] tb = b.split(" ");
        int count = 0;
        for (String wa : ta) {
            if (wa.length() < 4) continue;
            for (String wb : tb) {
                if (wa.equals(wb)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    static String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static List<QAEntry> loadCsv(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                lines.add(line);
            }
        }
        if (lines.isEmpty()) {
            return List.of();
        }

        int start = isHeaderLine(lines.get(0)) ? 1 : 0;
        if (looksLikePairedRowFormat(lines, start)) {
            return loadCsvPairedRows(lines, start);
        }
        return loadCsvAlternatingRows(lines, start);
    }

    /** Same-line format: question,answer */
    private static List<QAEntry> loadCsvPairedRows(List<String> lines, int start) {
        List<QAEntry> list = new ArrayList<>();
        for (int i = start; i < lines.size(); i++) {
            String[] parts = splitCsvLine(lines.get(i));
            if (parts.length == 2) {
                addIfValid(list, "", parts[0], parts[1]);
            } else if (parts.length >= 3) {
                addIfValid(list, parts[0], parts[1], parts[2]);
            }
        }
        return list;
    }

    /** Alternating rows: line 1 = question, line 2 = answer, repeat. */
    private static List<QAEntry> loadCsvAlternatingRows(List<String> lines, int start) {
        List<QAEntry> list = new ArrayList<>();
        String pendingQuestion = null;
        for (int i = start; i < lines.size(); i++) {
            String text = lineAsSingleValue(lines.get(i));
            if (text.isBlank()) continue;
            if (pendingQuestion == null) {
                pendingQuestion = text;
            } else {
                addIfValid(list, "", pendingQuestion, text);
                pendingQuestion = null;
            }
        }
        return list;
    }

    private static boolean looksLikePairedRowFormat(List<String> lines, int start) {
        int paired = 0;
        int single = 0;
        for (int i = start; i < lines.size(); i++) {
            String[] parts = splitCsvLine(lines.get(i));
            if (parts.length >= 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                paired++;
            } else {
                single++;
            }
        }
        return paired > single;
    }

    /** Returns the full text for one alternating row (handles quoted commas in questions). */
    private static String lineAsSingleValue(String line) {
        String[] parts = splitCsvLine(line);
        if (parts.length == 1) {
            return parts[0].trim();
        }
        if (parts.length >= 2 && parts[1].isBlank()) {
            return parts[0].trim();
        }
        return line.trim();
    }

    private static boolean isHeaderLine(String line) {
        String[] parts = splitCsvLine(line);
        if (parts.length >= 2) {
            return "question".equalsIgnoreCase(parts[0].trim())
                    && "answer".equalsIgnoreCase(parts[1].trim());
        }
        return "question".equalsIgnoreCase(parts[0].trim())
                || "answer".equalsIgnoreCase(parts[0].trim())
                || parts[0].toLowerCase(Locale.ROOT).startsWith("section");
    }

    private static String[] splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString().trim());
        return fields.toArray(new String[0]);
    }

    private static List<QAEntry> loadExcel(Path path) throws IOException {
        List<QAEntry> list = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(path.toFile())) {
            Sheet sheet = wb.getNumberOfSheets() > 0 ? wb.getSheetAt(0) : null;
            if (sheet == null) return list;

            int sectionCol = 0;
            int questionCol = 1;
            int answerCol = 2;
            String currentSection = "";
            boolean headerDone = false;

            for (Row row : sheet) {
                if (row == null) continue;
                String c0 = cell(row, sectionCol);
                String c1 = cell(row, questionCol);
                String c2 = cell(row, answerCol);

                if (!headerDone) {
                    headerDone = true;
                    if (looksLikeHeader(c0, c1, c2)) {
                        questionCol = indexOfHeader(c0, c1, c2, "clinical questions", "question");
                        answerCol = indexOfHeader(c0, c1, c2, "answer");
                        sectionCol = questionCol > 0 ? 0 : (answerCol > 1 ? 0 : 0);
                        if (questionCol < 0) questionCol = 1;
                        if (answerCol < 0) answerCol = 2;
                        continue;
                    }
                }

                if (c0 != null && !c0.isBlank() && (c2 == null || c2.isBlank()) && (c1 == null || c1.isBlank())) {
                    currentSection = c0.trim();
                    continue;
                }
                if (c1 != null && !c1.isBlank() && (c2 == null || c2.isBlank()) && (c0 == null || c0.isBlank())) {
                    currentSection = c1.trim();
                    continue;
                }

                String section = (c0 != null && !c0.isBlank()) ? c0.trim() : currentSection;
                String question = c1 != null ? c1.trim() : "";
                String answer = c2 != null ? c2.trim() : "";
                if (!question.isBlank() && !answer.isBlank()) {
                    addIfValid(list, section, question, answer);
                    if (c0 != null && !c0.isBlank()) {
                        currentSection = c0.trim();
                    }
                }
            }
        }
        return list;
    }

    private static boolean looksLikeHeader(String... cells) {
        for (String c : cells) {
            if (c != null && (c.toLowerCase(Locale.ROOT).contains("question")
                    || c.toLowerCase(Locale.ROOT).contains("answer"))) {
                return true;
            }
        }
        return false;
    }

    private static int indexOfHeader(String c0, String c1, String c2, String... keys) {
        String[] cols = { c0, c1, c2 };
        for (int i = 0; i < cols.length; i++) {
            if (cols[i] == null) continue;
            String low = cols[i].toLowerCase(Locale.ROOT);
            for (String key : keys) {
                if (low.contains(key)) return i;
            }
        }
        return -1;
    }

    private static String cell(Row row, int idx) {
        if (row == null || idx < 0) return "";
        Cell cell = row.getCell(idx);
        if (cell == null) return "";
        return FORMATTER.formatCellValue(cell).trim();
    }

    private static void addIfValid(List<QAEntry> list, String section, String question, String answer) {
        if (question == null || question.isBlank() || answer == null || answer.isBlank()) return;
        list.add(new QAEntry(
                section != null ? section.trim() : "",
                question.trim(),
                answer.trim()));
    }
}
