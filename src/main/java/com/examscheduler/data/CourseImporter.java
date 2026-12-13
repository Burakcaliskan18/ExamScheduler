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
    private final DataValidator validator;

    public CourseImporter(DataValidator validator) {
        this.validator = validator == null ? new DataValidator() : validator;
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
                if (f.length == 2 && !CsvFileReader.isInteger(f[1]) && CsvFileReader.looksLikeHeader(text)) {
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

        return new ImportResult<>(courses, errors);
    }

    private Course parseLine(String line) {
        String[] f = CsvFileReader.splitFields(line);
        return new Course(f[0], CsvFileReader.parsePositiveInt(f[1]));
    }
}
