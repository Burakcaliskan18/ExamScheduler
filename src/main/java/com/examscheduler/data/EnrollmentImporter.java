package com.examscheduler.data;

import com.examscheduler.model.Course;

import java.io.File;
import java.util.List;

public class EnrollmentImporter implements Importer<Course> {
    private DataValidator validator;
    private List<Course> courses;

    public EnrollmentImporter(DataValidator validator, List<Course> courses) {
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
    public ImportResult<Course> importFile(File file) {
        return null;
    }

    private void parseLine(String line) {
    }
}
