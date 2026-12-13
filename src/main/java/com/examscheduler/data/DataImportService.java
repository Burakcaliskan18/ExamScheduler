package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DataImportService {
    private final DataRepository repository;
    private final DataValidator validator;
    private File classroomFile;
    private File courseFile;
    private File registrationFile;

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
        ImportResult<Course> result = new CourseImporter(validator).importFile(file);
        if (result.isSuccessful()) {
            repository.replaceCourses(result.getItems());
            courseFile = file;
            registrationFile = null;
        }

        return result;
    }

    public ImportResult<Course> importRegistrations(File file) {
        ImportResult<Course> result = new EnrollmentImporter(validator, repository.getCourses()).importFile(file);
        if (result.isSuccessful()) {
            repository.replaceCourses(result.getItems());
            registrationFile = file;
        }

        return result;
    }

    public ImportResult<Course> importCoursesAndRegistrations(File courseFile, File registrationFile) {
        ImportResult<Course> courses = new CourseImporter(validator).importFile(courseFile);
        if (courses.hasErrors()) {
            return courses;
        }

        ImportResult<Course> registrations =
                new EnrollmentImporter(validator, courses.getItems()).importFile(registrationFile);
        if (registrations.isSuccessful()) {
            repository.replaceCourses(registrations.getItems());
            this.courseFile = courseFile;
            this.registrationFile = registrationFile;
        }

        return registrations;
    }

    public void clearAll() {
        repository.clear();
        classroomFile = null;
        courseFile = null;
        registrationFile = null;
    }

    public boolean isClassroomsLoaded() {
        return classroomFile != null;
    }

    public boolean isCoursesLoaded() {
        return courseFile != null;
    }

    public boolean isRegistrationsLoaded() {
        return registrationFile != null;
    }

    public boolean isReadyToSchedule() {
        return isClassroomsLoaded() && isCoursesLoaded() && isRegistrationsLoaded() && repository.hasRequiredData();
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

    public File getRegistrationFile() {
        return registrationFile;
    }
}
