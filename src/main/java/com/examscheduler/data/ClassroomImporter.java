package com.examscheduler.data;

import com.examscheduler.model.Classroom;

import java.io.File;
import java.util.List;

public class ClassroomImporter implements Importer<Classroom> {
    private DataValidator validator;

    public ClassroomImporter(DataValidator validator) {
    }

    @Override
    public boolean isSupported(File file) {
        return false;
    }

    @Override
    public List<ValidationError> validate(File file) {
        return null;
    }

    @Override
    public ImportResult<Classroom> importFile(File file) {
        return null;
    }

    private Classroom parseLine(String line) {
        return null;
    }
}
