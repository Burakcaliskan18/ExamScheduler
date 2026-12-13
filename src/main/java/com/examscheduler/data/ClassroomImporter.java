package com.examscheduler.data;

import com.examscheduler.model.Classroom;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClassroomImporter implements Importer<Classroom> {
    private final DataValidator validator;

    public ClassroomImporter(DataValidator validator) {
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
    public ImportResult<Classroom> importFile(File file) {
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

        List<Classroom> classrooms = new ArrayList<>();
        Map<String, Integer> firstLineOfId = new HashMap<>();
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

            List<ValidationError> lineErrors = validator.validateClassroomLine(fileName, text, line.getNumber());
            if (!lineErrors.isEmpty()) {
                errors.addAll(lineErrors);
                continue;
            }

            Classroom classroom = parseLine(text);
            String key = classroom.getClassroomId().toUpperCase(Locale.ROOT);
            Integer firstLine = firstLineOfId.get(key);
            if (firstLine != null) {
                errors.add(new ValidationError(fileName, line.getNumber(),
                        "Duplicate classroom ID " + classroom.getClassroomId() + " (first defined on line " + firstLine + ")."));
                continue;
            }

            firstLineOfId.put(key, line.getNumber());
            classrooms.add(classroom);
        }

        if (errors.isEmpty() && classrooms.isEmpty()) {
            errors.add(new ValidationError(fileName, 0, "The file contains no classrooms."));
        }

        return new ImportResult<>(classrooms, errors);
    }

    private Classroom parseLine(String line) {
        String[] f = CsvFileReader.splitFields(line);
        return new Classroom(f[0], CsvFileReader.parsePositiveInt(f[1]));
    }
}
