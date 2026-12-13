package com.examscheduler.data;

import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class EnrollmentImporter implements Importer<Course> {
    private final DataValidator validator;
    private final List<Course> courses;

    public EnrollmentImporter(DataValidator validator, List<Course> courses) {
        this.validator = validator == null ? new DataValidator() : validator;
        this.courses = courses == null ? new ArrayList<>() : new ArrayList<>(courses);
    }

    @Override
    public boolean isSupported(File file) {
        return validator.validateFile(file).isEmpty();
    }

    @Override
    public List<ValidationError> validate(File file) {
        return importFile(file).getErrors();
    }

    @Override
    public ImportResult<Course> importFile(File file) {
        List<ValidationError> errors = new ArrayList<>(validator.validateFile(file));
        if (!errors.isEmpty()) {
            return ImportResult.failure(errors);
        }

        String fileName = file.getName();
        if (courses.isEmpty()) {
            errors.add(new ValidationError(fileName, 0, "Import the course file before the registration file."));
            return ImportResult.failure(errors);
        }

        List<CsvFileReader.Line> lines;
        try {
            lines = CsvFileReader.readLines(file);
        } catch (IOException e) {
            errors.add(new ValidationError(fileName, 0, "File could not be read: " + e.getMessage()));
            return ImportResult.failure(errors);
        }

        Map<String, Course> copies = new LinkedHashMap<>();
        for (Course c : courses) {
            copies.put(c.getCourseCode().toUpperCase(Locale.ROOT), new Course(c.getCourseCode(), c.getExamDurationMinutes()));
        }

        Map<String, Student> studentsById = new HashMap<>();
        Map<String, Integer> firstLineOfPair = new HashMap<>();

        boolean firstDataLine = true;
        for (CsvFileReader.Line line : lines) {
            String text = line.getText();
            if (CsvFileReader.isSkippable(text)) {
                continue;
            }

            if (firstDataLine) {
                firstDataLine = false;
                String code = CsvFileReader.splitEnrollment(text)[0];
                if (!validator.isDuplicateCourse(code, courses) && CsvFileReader.looksLikeHeader(text)) {
                    continue;
                }
            }

            List<ValidationError> lineErrors =
                    validator.validateEnrollmentLine(fileName, text, line.getNumber(), courses);
            if (!lineErrors.isEmpty()) {
                errors.addAll(lineErrors);
                continue;
            }

            String[] f = CsvFileReader.splitEnrollment(text);
            Course course = copies.get(f[0].toUpperCase(Locale.ROOT));
            for (int i = 1; i < f.length; i++) {
                String id = f[i];
                String pair = course.getCourseCode() + "|" + id;
                Integer firstLine = firstLineOfPair.get(pair);
                if (firstLine != null) {
                    errors.add(new ValidationError(fileName, line.getNumber(),
                            "Student " + id + " is already registered to " + course.getCourseCode()
                                    + " on line " + firstLine + "."));
                    continue;
                }

                firstLineOfPair.put(pair, line.getNumber());
                course.addStudent(studentsById.computeIfAbsent(id, Student::new));
            }
        }

        if (errors.isEmpty() && studentsById.isEmpty()) {
            errors.add(new ValidationError(fileName, 0, "The file contains no registrations."));
        }

        return new ImportResult<>(new ArrayList<>(copies.values()), errors);
    }
}
