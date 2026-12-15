package com.examscheduler.data;

import com.examscheduler.model.Student;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StudentImporter implements Importer<Student> {
    private final DataValidator validator;

    public StudentImporter(DataValidator validator) {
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
    public ImportResult<Student> importFile(File file) {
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

        List<Student> students = new ArrayList<>();
        Map<String, Integer> firstLineOfId = new HashMap<>();
        boolean firstDataLine = true;
        for (CsvFileReader.Line line : lines) {
            String text = line.getText();
            if (CsvFileReader.isSkippable(text)) {
                continue;
            }

            if (firstDataLine) {
                firstDataLine = false;
                if (CsvFileReader.looksLikeHeader(text)) {
                    continue;
                }
            }

            List<ValidationError> lineErrors = validator.validateStudentLine(fileName, text, line.getNumber());
            if (!lineErrors.isEmpty()) {
                errors.addAll(lineErrors);
                continue;
            }

            Student student = new Student(CsvFileReader.unquote(text));
            String key = student.getStudentId().toUpperCase(Locale.ROOT);
            Integer firstLine = firstLineOfId.get(key);
            if (firstLine != null) {
                errors.add(new ValidationError(fileName, line.getNumber(),
                        "Duplicate student ID " + student.getStudentId() + " (first defined on line " + firstLine + ")."));
                continue;
            }

            firstLineOfId.put(key, line.getNumber());
            students.add(student);
        }

        if (errors.isEmpty() && students.isEmpty()) {
            errors.add(new ValidationError(fileName, 0, "The file contains no students."));
        }

        return new ImportResult<>(students, errors);
    }
}
