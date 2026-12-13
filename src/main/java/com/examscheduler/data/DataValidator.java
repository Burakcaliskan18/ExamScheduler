package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DataValidator {
    public static final Set<String> SUPPORTED_EXTENSIONS = Set.of("csv", "txt");

    public List<ValidationError> validateFile(File file) {
        List<ValidationError> errors = new ArrayList<>();
        if (file == null) {
            errors.add(new ValidationError("", 0, "No file selected."));
            return errors;
        }

        String name = file.getName();
        if (!file.exists()) {
            errors.add(new ValidationError(name, 0, "File not found: " + file.getAbsolutePath()));
        } else if (!file.isFile()) {
            errors.add(new ValidationError(name, 0, "Not a file: " + file.getAbsolutePath()));
        } else if (!file.canRead()) {
            errors.add(new ValidationError(name, 0, "File cannot be read (check permissions)."));
        } else if (!hasSupportedExtension(name)) {
            errors.add(new ValidationError(name, 0,
                    "Unsupported file type. Please select a .csv or .txt file."));
        } else if (file.length() == 0) {
            errors.add(new ValidationError(name, 0, "File is empty."));
        }

        return errors;
    }

    public boolean hasSupportedExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return false;
        }

        return SUPPORTED_EXTENSIONS.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    public List<ValidationError> validateClassroomLine(String fileName, String line, int lineNumber) {
        List<ValidationError> errors = new ArrayList<>();
        String[] f = CsvFileReader.splitFields(line);
        if (f.length != 2) {
            errors.add(new ValidationError(fileName, lineNumber,
                    "Expected 2 fields (RoomID;Capacity) but found " + f.length + "."));
            return errors;
        }

        if (f[0].isEmpty()) {
            errors.add(new ValidationError(fileName, lineNumber, "Classroom ID is missing."));
        }

        checkPositive(fileName, lineNumber, f[1], "capacity", "Capacity", errors);
        return errors;
    }

    public List<ValidationError> validateCourseLine(String fileName, String line, int lineNumber) {
        List<ValidationError> errors = new ArrayList<>();
        String[] f = CsvFileReader.splitFields(line);
        if (f.length != 2) {
            errors.add(new ValidationError(fileName, lineNumber,
                    "Expected 2 fields (CourseCode;DurationMinutes) but found " + f.length + "."));
            return errors;
        }

        if (f[0].isEmpty()) {
            errors.add(new ValidationError(fileName, lineNumber, "Course code is missing."));
        }

        checkPositive(fileName, lineNumber, f[1], "exam duration", "Exam duration", errors);
        return errors;
    }

    public List<ValidationError> validateEnrollmentLine(String fileName, String line, int lineNumber,
                                                        List<Course> courses) {
        List<ValidationError> errors = new ArrayList<>();
        String[] f = CsvFileReader.splitEnrollment(line);
        String code = f[0];
        if (code.isEmpty()) {
            errors.add(new ValidationError(fileName, lineNumber, "Course code is missing."));
        } else if (!isDuplicateCourse(code, courses)) {
            errors.add(new ValidationError(fileName, lineNumber,
                    "Unknown course code " + code + " (not in the imported course file)."));
        }

        if (f.length < 2 || (f.length == 2 && f[1].isEmpty())) {
            errors.add(new ValidationError(fileName, lineNumber, "No student IDs listed for course " + code + "."));
            return errors;
        }

        Set<String> seen = new HashSet<>();
        for (int i = 1; i < f.length; i++) {
            String id = f[i];
            if (id.isEmpty()) {
                errors.add(new ValidationError(fileName, lineNumber, "Empty student ID (check for extra commas)."));
            } else if (id.matches(".*\\s.*")) {
                errors.add(new ValidationError(fileName, lineNumber, "Invalid student ID \"" + id + "\" (contains spaces)."));
            } else if (!seen.add(id)) {
                errors.add(new ValidationError(fileName, lineNumber,
                        "Student " + id + " is listed more than once for course " + code + "."));
            }
        }

        return errors;
    }

    public boolean isDuplicateClassroom(String classroomId, List<Classroom> classrooms) {
        if (classroomId == null || classrooms == null) {
            return false;
        }

        for (Classroom c : classrooms) {
            if (c.getClassroomId().equalsIgnoreCase(classroomId.trim())) {
                return true;
            }
        }

        return false;
    }

    public boolean isDuplicateCourse(String courseCode, List<Course> courses) {
        return findCourse(courseCode, courses) != null;
    }

    Course findCourse(String courseCode, List<Course> courses) {
        if (courseCode == null || courses == null) {
            return null;
        }

        for (Course c : courses) {
            if (c.getCourseCode().equalsIgnoreCase(courseCode.trim())) {
                return c;
            }
        }

        return null;
    }

    private void checkPositive(String fileName, int lineNumber, String value, String lower, String upper,
                               List<ValidationError> errors) {
        if (value.isEmpty()) {
            errors.add(new ValidationError(fileName, lineNumber, upper + " is missing."));
        } else if (CsvFileReader.isInteger(value)) {
            if (CsvFileReader.parsePositiveInt(value) == null) {
                errors.add(new ValidationError(fileName, lineNumber,
                        "Invalid " + lower + " (" + value + "): must be a positive whole number."));
            }
        } else {
            errors.add(new ValidationError(fileName, lineNumber,
                    "Invalid " + lower + " \"" + value + "\": must be a positive whole number."));
        }
    }
}
