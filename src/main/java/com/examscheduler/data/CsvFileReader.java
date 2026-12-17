package com.examscheduler.data;

import java.io.File;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class CsvFileReader {
    public static final String COMMENT_PREFIX = "#";

    private static final Charset[] FALLBACK_CHARSETS = {
            StandardCharsets.UTF_8,
            Charset.forName("windows-1254"),
            StandardCharsets.ISO_8859_1
    };

    private static final Set<String> HEADER_WORDS = Set.of(
            "id", "roomid", "classroomid", "classroom", "classrooms", "room", "capacity", "capacities",
            "course", "courses", "coursecode", "code", "duration", "durationminutes",
            "student", "students", "studentid", "studentids", "attendance",
            "kapasite", "ders", "dersler", "süre", "sure", "öğrenci", "ogrenci", "sınıf", "sinif", "derslik");

    private CsvFileReader() {
    }

    public static final class Line {
        private final int number;
        private final String text;

        Line(int number, String text) {
            this.number = number;
            this.text = text;
        }

        public int getNumber() {
            return number;
        }

        public String getText() {
            return text;
        }
    }

    public static List<Line> readLines(File file) throws IOException {
        IOException lastError = null;
        for (Charset charset : FALLBACK_CHARSETS) {
            try {
                List<String> raw = Files.readAllLines(file.toPath(), charset);
                List<Line> lines = new ArrayList<>(raw.size());
                for (int i = 0; i < raw.size(); i++) {
                    String text = raw.get(i);
                    if (i == 0 && !text.isEmpty() && text.charAt(0) == '﻿') {
                        text = text.substring(1);
                    }

                    lines.add(new Line(i + 1, text));
                }

                return lines;
            } catch (CharacterCodingException e) {
                lastError = e;
            }
        }

        throw lastError;
    }

    public static boolean isSkippable(String line) {
        String t = line == null ? "" : line.trim();
        return t.isEmpty() || t.startsWith(COMMENT_PREFIX);
    }

    public static String[] splitFields(String line) {
        String separator = line.indexOf(';') >= 0 ? ";" : ",";
        String[] parts = line.split(separator, -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }

        return parts;
    }

    public static String[] splitEnrollment(String line) {
        int semicolon = line.indexOf(';');
        if (semicolon < 0) {
            return splitFields(line);
        }

        String code = line.substring(0, semicolon).trim();
        List<String> ids = parseStudentList(line.substring(semicolon + 1));
        String[] result = new String[ids.size() + 1];
        result[0] = code;
        for (int i = 0; i < ids.size(); i++) {
            result[i + 1] = ids.get(i);
        }

        return result;
    }

    public static boolean isStudentListStart(String line) {
        return line != null && line.trim().startsWith("[");
    }

    public static boolean isStudentListEnd(String line) {
        return line != null && line.trim().endsWith("]");
    }

    public static List<String> parseStudentList(String text) {
        String t = text.trim();
        if (t.startsWith("[")) {
            t = t.substring(1);
        }

        if (t.endsWith("]")) {
            t = t.substring(0, t.length() - 1);
        }

        List<String> ids = new ArrayList<>();
        if (t.trim().isEmpty()) {
            return ids;
        }

        for (String part : t.split("[,;]", -1)) {
            ids.add(unquote(part));
        }

        return ids;
    }

    public static String unquote(String text) {
        String t = text.trim();
        if (t.length() >= 2) {
            char first = t.charAt(0);
            char last = t.charAt(t.length() - 1);
            if ((first == '\'' || first == '"') && first == last) {
                return t.substring(1, t.length() - 1).trim();
            }
        }

        return t;
    }

    public static Integer parsePositiveInt(String text) {
        if (text == null || !text.trim().matches("\\+?\\d+")) {
            return null;
        }

        try {
            int value = Integer.parseInt(text.trim().replace("+", ""));
            return value > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean isInteger(String text) {
        return text != null && text.trim().matches("[+-]?\\d+");
    }

    public static boolean looksLikeHeader(String line) {
        String t = line.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || isStudentListStart(t)) {
            return false;
        }

        String first = t.split("[;,]", 2)[0].trim();
        if (first.isEmpty() || first.chars().anyMatch(Character::isDigit)) {
            return false;
        }

        for (String token : first.split("\\s+")) {
            if (HEADER_WORDS.contains(token)) {
                return true;
            }
        }

        return false;
    }
}
