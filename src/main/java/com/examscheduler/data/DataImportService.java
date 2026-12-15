package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DataImportService {
    private final DataRepository repository;
    private final DataValidator validator;
    private File classroomFile;
    private File courseFile;
    private File studentFile;
    private File registrationFile;
    private int defaultExamDurationMinutes = CourseImporter.DEFAULT_EXAM_DURATION_MINUTES;
    private List<String> coursesUsingDefaultDuration = new ArrayList<>();

    public DataImportService() {
        this(new DataRepository(), new DataValidator());
    }

    public DataImportService(DataRepository repository, DataValidator validator) {
        this.repository = repository == null ? new DataRepository() : repository;
        this.validator = validator == null ? new DataValidator() : validator;
    }

    public DataRepository getRepository() {
        return repository;
    }

    public ImportResult<Classroom> importClassrooms(File file) {
        ImportResult<Classroom> result = new ClassroomImporter(validator).importFile(file);
        if (result.isSuccessful()) {
            repository.replaceClassrooms(result.getItems());
            classroomFile = file;
        }

        return result;
    }

    public ImportResult<Course> importCourses(File file) {
        CourseImporter importer = new CourseImporter(validator, defaultExamDurationMinutes);
        ImportResult<Course> result = importer.importFile(file);
        if (result.isSuccessful()) {
            repository.replaceCourses(result.getItems());
            coursesUsingDefaultDuration = importer.getCoursesUsingDefaultDuration();
            courseFile = file;
            registrationFile = null;
        }

        return result;
    }

    public ImportResult<Student> importStudents(File file) {
        ImportResult<Student> result = new StudentImporter(validator).importFile(file);
        if (result.isSuccessful()) {
            repository.replaceStudents(result.getItems());
            studentFile = file;
            if (registrationFile != null) {
                repository.replaceCourses(withoutStudents(repository.getCourses()));
                registrationFile = null;
            }
        }

        return result;
    }

    public ImportResult<Course> importRegistrations(File file) {
        List<Course> knownCourses = courseFile == null ? new ArrayList<>() : repository.getCourses();
        EnrollmentImporter importer = new EnrollmentImporter(validator, knownCourses, importedStudents(),
                defaultExamDurationMinutes);
        ImportResult<Course> result = importer.importFile(file);
        if (result.isSuccessful()) {
            repository.replaceCourses(result.getItems());
            if (courseFile == null) {
                coursesUsingDefaultDuration = importer.getCreatedCourseCodes();
            }

            registrationFile = file;
        }

        return result;
    }

    public ImportResult<Course> importCoursesAndRegistrations(File courseFile, File registrationFile) {
        CourseImporter importer = new CourseImporter(validator, defaultExamDurationMinutes);
        ImportResult<Course> courses = importer.importFile(courseFile);
        if (courses.hasErrors()) {
            return courses;
        }

        ImportResult<Course> registrations =
                new EnrollmentImporter(validator, courses.getItems(), importedStudents()).importFile(registrationFile);
        if (registrations.isSuccessful()) {
            repository.replaceCourses(registrations.getItems());
            coursesUsingDefaultDuration = importer.getCoursesUsingDefaultDuration();
            this.courseFile = courseFile;
            this.registrationFile = registrationFile;
        }

        return registrations;
    }

    public void setDefaultExamDurationMinutes(int minutes) {
        if (minutes <= 0) {
            throw new IllegalArgumentException("Default exam duration must be positive: " + minutes);
        }

        defaultExamDurationMinutes = minutes;
        for (String code : coursesUsingDefaultDuration) {
            repository.findCourseByCode(code).ifPresent(c -> c.setExamDurationMinutes(minutes));
        }

        repository.invalidateSchedule();
    }

    public int getDefaultExamDurationMinutes() {
        return defaultExamDurationMinutes;
    }

    public List<String> getCoursesUsingDefaultDuration() {
        return new ArrayList<>(coursesUsingDefaultDuration);
    }

    public void clearAll() {
        repository.clear();
        classroomFile = null;
        courseFile = null;
        studentFile = null;
        registrationFile = null;
        coursesUsingDefaultDuration = new ArrayList<>();
    }

    public boolean isClassroomsLoaded() {
        return classroomFile != null;
    }

    public boolean isCoursesLoaded() {
        return courseFile != null;
    }

    public boolean isStudentsLoaded() {
        return studentFile != null;
    }

    public boolean isRegistrationsLoaded() {
        return registrationFile != null;
    }

    public boolean isReadyToSchedule() {
        return isClassroomsLoaded() && isRegistrationsLoaded() && repository.hasRequiredData();
    }

    public List<String> getCoursesWithoutStudents() {
        List<String> codes = new ArrayList<>();
        for (Course c : repository.getCourses()) {
            if (c.getStudentCount() == 0) {
                codes.add(c.getCourseCode());
            }
        }

        return codes;
    }

    public File getClassroomFile() {
        return classroomFile;
    }

    public File getCourseFile() {
        return courseFile;
    }

    public File getStudentFile() {
        return studentFile;
    }

    public File getRegistrationFile() {
        return registrationFile;
    }

    private List<Student> importedStudents() {
        return studentFile == null ? null : repository.getStudents();
    }

    private static List<Course> withoutStudents(List<Course> courses) {
        List<Course> copies = new ArrayList<>();
        for (Course c : courses) {
            copies.add(new Course(c.getCourseCode(), c.getExamDurationMinutes()));
        }

        return copies;
    }
}
