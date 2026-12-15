package com.examscheduler.data;

import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class EnrollmentImporter implements Importer<Course> {
    private final DataValidator validator;
    private final List<Course> courses;
    private final Map<String, Student> knownStudents;
    private final boolean createCourses;
    private final int defaultDurationMinutes;
    private final List<String> createdCourseCodes = new ArrayList<>();

    public EnrollmentImporter(DataValidator validator, List<Course> courses) {
        this(validator, courses, null);
    }

    public EnrollmentImporter(DataValidator validator, List<Course> courses, List<Student> students) {
        this(validator, courses, students, CourseImporter.DEFAULT_EXAM_DURATION_MINUTES);
    }

    public EnrollmentImporter(DataValidator validator, List<Course> courses, List<Student> students,
                              int defaultDurationMinutes) {
        if (defaultDurationMinutes <= 0) {
            throw new IllegalArgumentException("Default exam duration must be positive: " + defaultDurationMinutes);
        }

        this.validator = validator == null ? new DataValidator() : validator;
        this.courses = courses == null ? new ArrayList<>() : new ArrayList<>(courses);
        this.createCourses = this.courses.isEmpty();
        this.defaultDurationMinutes = defaultDurationMinutes;
        if (students == null || students.isEmpty()) {
            this.knownStudents = null;
        } else {
            this.knownStudents = new HashMap<>();
            for (Student s : students) {
                knownStudents.put(s.getStudentId().toUpperCase(Locale.ROOT), s);
            }
        }
    }

    @Override
    public boolean isSupported(File file) {
        return validator.validateFile(file).isEmpty();
    }

    @Override
    public List<ValidationError> validate(File file) {
        return importFile(file).getErrors();
    }

    public List<String> getCreatedCourseCodes() {
        return new ArrayList<>(createdCourseCodes);
    }

    @Override
    public ImportResult<Course> importFile(File file) {
        createdCourseCodes.clear();
        List<ValidationError> errors = new ArrayList<>(validator.validateFile(file));
        if (!errors.isEmpty()) {
            return ImportResult.failure(errors);
        }

        String fileName = file.getName();
        List<CsvFileReader.Line> lines;
        try {
            lines = CsvFileReader.readLines(file);
        } catch (IOException e) {
            errors.add(new ValidationError(fileName, 0, "File could not be read: " + e.getMessage()));
            return ImportResult.failure(errors);
        }

        Parser parser = new Parser(fileName, errors);
        boolean firstDataLine = true;
        for (CsvFileReader.Line line : lines) {
            String text = line.getText();
            if (CsvFileReader.isSkippable(text) && !parser.isInsideList()) {
                continue;
            }

            if (firstDataLine) {
                firstDataLine = false;
                String code = CsvFileReader.splitEnrollment(text)[0];
                if (!CsvFileReader.isStudentListStart(text) && !validator.isDuplicateCourse(code, courses)
                        && CsvFileReader.looksLikeHeader(text)) {
                    continue;
                }
            }

            parser.accept(text, line.getNumber());
        }

        parser.finish();
        if (errors.isEmpty() && parser.registrationCount() == 0) {
            errors.add(new ValidationError(fileName, 0, "The file contains no registrations."));
        }

        if (!errors.isEmpty()) {
            createdCourseCodes.clear();
        }

        return new ImportResult<>(parser.result(), errors);
    }

    private final class Parser {
        private final String fileName;
        private final List<ValidationError> errors;
        private final Map<String, Course> copies = new LinkedHashMap<>();
        private final Map<String, Student> createdStudents = new HashMap<>();
        private final Map<String, Integer> firstLineOfPair = new HashMap<>();
        private String pendingCode;
        private int pendingLine;
        private StringBuilder listBuffer;
        private int listLine;
        private int registrations;

        Parser(String fileName, List<ValidationError> errors) {
            this.fileName = fileName;
            this.errors = errors;
            for (Course c : courses) {
                copies.put(c.getCourseCode().toUpperCase(Locale.ROOT),
                        new Course(c.getCourseCode(), c.getExamDurationMinutes()));
            }
        }

        boolean isInsideList() {
            return listBuffer != null;
        }

        void accept(String text, int lineNumber) {
            if (listBuffer != null) {
                listBuffer.append(' ').append(text.trim());
                if (CsvFileReader.isStudentListEnd(text)) {
                    closeList();
                }

                return;
            }

            if (CsvFileReader.isStudentListStart(text)) {
                listBuffer = new StringBuilder(text.trim());
                listLine = lineNumber;
                if (CsvFileReader.isStudentListEnd(text)) {
                    closeList();
                }

                return;
            }

            reportMissingList();
            if (text.indexOf(';') >= 0 || text.indexOf(',') >= 0) {
                String[] f = CsvFileReader.splitEnrollment(text);
                register(f[0], Arrays.asList(f).subList(1, f.length), lineNumber, lineNumber);
            } else {
                pendingCode = text.trim();
                pendingLine = lineNumber;
            }
        }

        void finish() {
            if (listBuffer != null) {
                errors.add(new ValidationError(fileName, listLine, "Student list is not closed with ']'."));
                listBuffer = null;
            }

            reportMissingList();
        }

        int registrationCount() {
            return registrations;
        }

        List<Course> result() {
            return new ArrayList<>(copies.values());
        }

        private void closeList() {
            List<String> ids = CsvFileReader.parseStudentList(listBuffer.toString());
            listBuffer = null;
            if (pendingCode == null) {
                errors.add(new ValidationError(fileName, listLine,
                        "Student list has no course code on the line above it."));
                return;
            }

            register(pendingCode, ids, pendingLine, listLine);
            pendingCode = null;
        }

        private void reportMissingList() {
            if (pendingCode != null) {
                errors.add(new ValidationError(fileName, pendingLine,
                        "No student list found for course " + pendingCode + "."));
                pendingCode = null;
            }
        }

        private void register(String code, List<String> ids, int codeLine, int idsLine) {
            List<ValidationError> lineErrors = new ArrayList<>(createCourses
                    ? validator.validateCourseCode(fileName, codeLine, code)
                    : validator.validateCourseReference(fileName, codeLine, code, courses));
            Set<String> known = knownStudents == null ? null : knownStudents.keySet();
            lineErrors.addAll(validator.validateStudentIds(fileName, idsLine, code, ids, known));
            if (!lineErrors.isEmpty()) {
                errors.addAll(lineErrors);
                return;
            }

            Course course = copies.get(code.toUpperCase(Locale.ROOT));
            if (course == null) {
                course = new Course(code, defaultDurationMinutes);
                copies.put(code.toUpperCase(Locale.ROOT), course);
                createdCourseCodes.add(course.getCourseCode());
            }

            for (String id : ids) {
                String key = id.toUpperCase(Locale.ROOT);
                String pair = course.getCourseCode().toUpperCase(Locale.ROOT) + "|" + key;
                Integer firstLine = firstLineOfPair.get(pair);
                if (firstLine != null) {
                    errors.add(new ValidationError(fileName, idsLine,
                            "Student " + id + " is already registered to " + course.getCourseCode()
                                    + " on line " + firstLine + "."));
                    continue;
                }

                firstLineOfPair.put(pair, idsLine);
                course.addStudent(studentFor(id, key));
                registrations++;
            }
        }

        private Student studentFor(String id, String key) {
            if (knownStudents != null) {
                return knownStudents.get(key);
            }

            return createdStudents.computeIfAbsent(key, k -> new Student(id));
        }
    }
}
