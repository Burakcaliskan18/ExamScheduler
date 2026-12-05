package com.examscheduler.data;

import com.examscheduler.model.Course;

import java.io.File;
import java.util.List;

public class CourseImporter implements Importer<Course> {
    private DataValidator validator;

    public CourseImporter(DataValidator validator) {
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

    private Course parseLine(String line) {
        return null;
    }
}
