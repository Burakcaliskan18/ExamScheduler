package com.examscheduler.data;

import com.examscheduler.model.Course;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CourseImporter implements Importer<Course> {
    public static final int DEFAULT_EXAM_DURATION_MINUTES = 90;

    private final DataValidator validator;
    private final int defaultDurationMinutes;
    private final List<String> coursesUsingDefaultDuration = new ArrayList<>();

    public CourseImporter(DataValidator validator) {
        this(validator, DEFAULT_EXAM_DURATION_MINUTES);
    }

    public CourseImporter(DataValidator validator, int defaultDurationMinutes) {
        if (defaultDurationMinutes <= 0) {
            throw new IllegalArgumentException("Default exam duration must be positive: " + defaultDurationMinutes);
        }

        this.validator = validator == null ? new DataValidator() : validator;
        this.defaultDurationMinutes = defaultDurationMinutes;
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
        coursesUsingDefaultDuration.clear();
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

        List<Course> courses = new ArrayList<>();
        Map<String, Integer> firstLineOfCode = new HashMap<>();
        boolean firstDataLine = true;
        for (CsvFileReader.Line line : lines) {
            String text = line.getText();
            if (CsvFileReader.isSkippable(text)) {
                continue;
            }

            if (firstDataLine) {
                firstDataLine = false;
                String[] f = CsvFileReader.splitFields(text);
                boolean noNumber = f.length == 1 || !CsvFileReader.isInteger(f[f.length - 1]);
                if (noNumber && CsvFileReader.looksLikeHeader(text)) {
                    continue;
                }
            }

            List<ValidationError> lineErrors = validator.validateCourseLine(fileName, text, line.getNumber());
            if (!lineErrors.isEmpty()) {
                errors.addAll(lineErrors);
                continue;
            }

            Course course = parseLine(text);
            String key = course.getCourseCode().toUpperCase(Locale.ROOT);
            Integer firstLine = firstLineOfCode.get(key);
            if (firstLine != null) {
                errors.add(new ValidationError(fileName, line.getNumber(),
                        "Duplicate course code " + course.getCourseCode() + " (first defined on line " + firstLine + ")."));
                continue;
            }

            firstLineOfCode.put(key, line.getNumber());
            courses.add(course);
        }

        if (errors.isEmpty() && courses.isEmpty()) {
            errors.add(new ValidationError(fileName, 0, "The file contains no courses."));
        }

        if (!errors.isEmpty()) {
            coursesUsingDefaultDuration.clear();
        }

        return new ImportResult<>(courses, errors);
    }

    public List<String> getCoursesUsingDefaultDuration() {
        return new ArrayList<>(coursesUsingDefaultDuration);
    }

    private Course parseLine(String line) {
        String[] f = CsvFileReader.splitFields(line);
        if (f.length == 1) {
            coursesUsingDefaultDuration.add(f[0]);
            return new Course(f[0], defaultDurationMinutes);
        }

        return new Course(f[0], CsvFileReader.parsePositiveInt(f[1]));
    }
}
