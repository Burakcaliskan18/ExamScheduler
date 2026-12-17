package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataImportTest {
    @TempDir
    Path dir;

    private File write(String name, String content) throws IOException {
        Path p = dir.resolve(name);
        Files.writeString(p, content, StandardCharsets.UTF_8);
        return p.toFile();
    }

    private static boolean hasError(ImportResult<?> r, int line, String text) {
        return r.getErrors().stream().anyMatch(e -> e.getLineNumber() == line && e.getMessage().contains(text));
    }

    @Test
    void importsClassroomsWithHeaderCommentsAndBlankLines() throws IOException {
        File f = write("classrooms.csv", "﻿RoomID;Capacity\n# comment\n\nC-101;40\nC-102 ; 35\n");
        ImportResult<Classroom> r = new ClassroomImporter(new DataValidator()).importFile(f);
        assertTrue(r.isSuccessful(), r.getErrorSummary());
        assertEquals(2, r.getItems().size());
        assertEquals("C-102", r.getItems().get(1).getClassroomId());
        assertEquals(35, r.getItems().get(1).getCapacity());
    }

    @Test
    void acceptsCommaSeparatedClassrooms() throws IOException {
        File f = write("rooms.csv", "C-101,40\n");
        assertTrue(new ClassroomImporter(new DataValidator()).importFile(f).isSuccessful());
    }

    @Test
    void reportsClassroomErrorsWithLineNumbers() throws IOException {
        File f = write("classrooms.csv", "C-101;40\nC-102;-5\nC-103;abc\nC-101;30\nC-104\n;20\n");
        ImportResult<Classroom> r = new ClassroomImporter(new DataValidator()).importFile(f);
        assertFalse(r.isSuccessful());
        assertTrue(r.getItems().isEmpty(), "rejected import must not return items");
        assertTrue(hasError(r, 2, "Invalid capacity"));
        assertTrue(hasError(r, 3, "Invalid capacity"));
        assertTrue(hasError(r, 4, "Duplicate classroom ID C-101"));
        assertTrue(hasError(r, 5, "Expected 2 fields"));
        assertTrue(hasError(r, 6, "Classroom ID is missing"));
        assertEquals(5, r.getErrors().size());
    }

    @Test
    void rejectsMissingEmptyAndWrongTypeFiles() throws IOException {
        ClassroomImporter imp = new ClassroomImporter(new DataValidator());
        assertFalse(imp.isSupported(dir.resolve("nope.csv").toFile()));
        assertFalse(imp.isSupported(write("empty.csv", "")));
        assertFalse(imp.isSupported(write("rooms.xlsx", "C-1;1")));
        assertTrue(imp.isSupported(write("rooms.txt", "C-1;1")));
        assertTrue(hasError(imp.importFile(write("only_header.csv", "RoomID;Capacity\n")), 0, "no classrooms"));
    }

    @Test
    void importsCoursesAndReportsDurationAndDuplicateErrors() throws IOException {
        File ok = write("courses.csv", "CourseCode;Duration\nSE302;90\nCS201;60\n");
        ImportResult<Course> r = new CourseImporter(new DataValidator()).importFile(ok);
        assertTrue(r.isSuccessful(), r.getErrorSummary());
        assertEquals(90, r.getItems().get(0).getExamDurationMinutes());

        File bad = write("courses.csv", "SE302;90\nCS201;-30\nse302;60\nMATH;0\n");
        ImportResult<Course> rb = new CourseImporter(new DataValidator()).importFile(bad);
        assertTrue(hasError(rb, 2, "Invalid exam duration (-30)"));
        assertTrue(hasError(rb, 3, "Duplicate course code"));
        assertTrue(hasError(rb, 4, "Invalid exam duration (0)"));
        assertEquals("courses.csv, line 2: Invalid exam duration (-30): must be a positive whole number.",
                rb.getErrors().get(0).toString());
    }

    @Test
    void importsRegistrationsMergesLinesAndSharesStudents() throws IOException {
        List<Course> courses = new CourseImporter(new DataValidator())
                .importFile(write("courses.csv", "SE302;90\nCS201;60\nART;60\n")).getItems();
        File reg = write("reg.csv", "CourseCode;StudentIDs\nSE302;S1,S2,S3\ncs201;S1\nCS201;S4\n");
        ImportResult<Course> r = new EnrollmentImporter(new DataValidator(), courses).importFile(reg);
        assertTrue(r.isSuccessful(), r.getErrorSummary());

        Course se = r.getItems().get(0);
        Course cs = r.getItems().get(1);
        assertEquals(3, se.getStudentCount());
        assertEquals(2, cs.getStudentCount());
        assertEquals(0, r.getItems().get(2).getStudentCount());
        assertSame(se.getStudents().get(0), cs.getStudents().get(0), "same id -> same Student object");
        assertEquals(0, courses.get(0).getStudentCount(), "input course list must not be changed");
    }

    @Test
    void reportsRegistrationErrors() throws IOException {
        List<Course> courses = List.of(new Course("SE302", 90));
        File reg = write("reg.csv", "SE302;S1,S2\nXX999;S1\nSE302;\nSE302;S5,,S6\nSE302;S7,S7\nSE302;S1\nSE302;S 8\n");
        ImportResult<Course> r = new EnrollmentImporter(new DataValidator(), courses).importFile(reg);
        assertFalse(r.isSuccessful());
        assertTrue(hasError(r, 2, "Unknown course code XX999"));
        assertTrue(hasError(r, 3, "No student IDs"));
        assertTrue(hasError(r, 4, "Empty student ID"));
        assertTrue(hasError(r, 5, "listed more than once"));
        assertTrue(hasError(r, 6, "already registered to SE302 on line 1"));
        assertTrue(hasError(r, 7, "contains spaces"));
    }

    @Test
    void registrationsCreateCoursesWhenNoCourseFileIsLoaded() throws IOException {
        EnrollmentImporter importer = new EnrollmentImporter(new DataValidator(), List.of(), null, 75);
        ImportResult<Course> r = importer.importFile(write("reg.csv", "SE302\n['S1', 'S2']\nCS201;S2\n"));
        assertTrue(r.isSuccessful(), r.getErrorSummary());
        assertEquals(2, r.getItems().size());
        assertEquals(75, r.getItems().get(0).getExamDurationMinutes());
        assertEquals(List.of("SE302", "CS201"), importer.getCreatedCourseCodes());

        ImportResult<Course> bad = new EnrollmentImporter(new DataValidator(), List.of())
                .importFile(write("reg2.csv", "SE 302\n['S1']\n"));
        assertTrue(hasError(bad, 1, "contains spaces"));
    }

    @Test
    void classroomAndAttendanceFilesAreEnough() {
        DataImportService service = new DataImportService();
        service.setDefaultExamDurationMinutes(120);
        assertTrue(service.importClassrooms(new File("samples/classrooms.csv")).isSuccessful());
        ImportResult<Course> r = service.importRegistrations(new File("samples/attendance.csv"));
        assertTrue(r.isSuccessful(), r.getErrorSummary());
        DataRepository repo = service.getRepository();
        assertEquals(20, repo.getCourses().size());
        assertEquals(120, repo.getCourses().get(0).getExamDurationMinutes());
        assertEquals(20, service.getCoursesUsingDefaultDuration().size());
        assertFalse(service.isCoursesLoaded());
        assertTrue(service.isReadyToSchedule());

        service.setDefaultExamDurationMinutes(60);
        assertEquals(60, repo.findCourseByCode("CourseCode_05").orElseThrow().getExamDurationMinutes());
    }

    @Test
    void readsWindows1254Files() throws IOException {
        Path p = dir.resolve("rooms.csv");
        Files.write(p, "# Sınıf listesi\nC-101;40\n".getBytes(Charset.forName("windows-1254")));
        ImportResult<Classroom> r = new ClassroomImporter(new DataValidator()).importFile(p.toFile());
        assertTrue(r.isSuccessful(), r.getErrorSummary());
    }

    @Test
    void splitEnrollmentFormats() {
        assertArrayEquals(new String[]{"SE302", "S1", "S2"}, CsvFileReader.splitEnrollment("SE302; S1, S2"));
        assertArrayEquals(new String[]{"SE302", "S1", "S2"}, CsvFileReader.splitEnrollment("SE302,S1,S2"));
    }

    @Test
    void serviceImportReimportAndInvalidation() throws IOException {
        DataImportService service = new DataImportService();
        DataRepository repo = service.getRepository();
        assertTrue(service.importClassrooms(write("rooms.csv", "C-101;40\nC-102;30\n")).isSuccessful());
        assertTrue(service.importCourses(write("courses.csv", "SE302;90\nCS201;60\n")).isSuccessful());
        assertFalse(service.isReadyToSchedule());
        assertTrue(service.importRegistrations(write("reg.csv", "SE302;S1,S2\nCS201;S2\n")).isSuccessful());
        assertTrue(service.isReadyToSchedule());
        assertEquals(2, repo.getStudents().size());
        assertTrue(repo.findStudentById("s1").isPresent());
        assertEquals(2, repo.findCoursesOfStudent("S2").size());

        repo.saveSchedule(List.of(new Exam(repo.getCourses().get(0), 2)));
        assertTrue(repo.hasSchedule());
        assertTrue(service.importClassrooms(write("rooms2.csv", "D-1;100\n")).isSuccessful());
        assertFalse(repo.hasSchedule());
        assertEquals(1, repo.getClassrooms().size());

        repo.saveSchedule(List.of(new Exam(repo.getCourses().get(0), 2)));
        ImportResult<Classroom> bad = service.importClassrooms(write("bad.csv", "X;-1\n"));
        assertTrue(bad.hasErrors());
        assertEquals("D-1", repo.getClassrooms().get(0).getClassroomId());
        assertTrue(repo.hasSchedule());

        assertTrue(service.importCourses(write("courses2.csv", "SE302;120\n")).isSuccessful());
        assertFalse(service.isRegistrationsLoaded());
        assertEquals(List.of("SE302"), service.getCoursesWithoutStudents());
        assertFalse(repo.hasRequiredData());

        service.clearAll();
        assertTrue(repo.isEmpty());
        assertFalse(service.isClassroomsLoaded());
    }

    @Test
    void combinedImportIsAllOrNothing() throws IOException {
        DataImportService service = new DataImportService();
        File courses = write("courses.csv", "SE302;90\n");
        ImportResult<Course> bad = service.importCoursesAndRegistrations(courses, write("reg.csv", "XX;S1\n"));
        assertTrue(bad.hasErrors());
        assertTrue(service.getRepository().getCourses().isEmpty());

        ImportResult<Course> ok = service.importCoursesAndRegistrations(courses, write("reg2.csv", "SE302;S1\n"));
        assertTrue(ok.isSuccessful(), ok.getErrorSummary());
        assertEquals(1, service.getRepository().findCourseByCode("se302").orElseThrow().getStudentCount());
        assertNotNull(service.getRegistrationFile());
    }

    @Test
    void importsInstructorSampleFiles() {
        DataImportService service = new DataImportService();
        DataRepository repo = service.getRepository();
        ImportResult<Classroom> rooms = service.importClassrooms(new File("samples/classrooms.csv"));
        ImportResult<Course> courses = service.importCourses(new File("samples/courses.csv"));
        ImportResult<Student> students = service.importStudents(new File("samples/students.csv"));
        ImportResult<Course> attendance = service.importRegistrations(new File("samples/attendance.csv"));
        assertTrue(rooms.isSuccessful(), rooms.getErrorSummary());
        assertTrue(courses.isSuccessful(), courses.getErrorSummary());
        assertTrue(students.isSuccessful(), students.getErrorSummary());
        assertTrue(attendance.isSuccessful(), attendance.getErrorSummary());

        assertEquals(10, repo.getClassrooms().size());
        assertEquals(40, repo.getClassrooms().get(1).getCapacity());
        assertEquals(20, repo.getCourses().size());
        assertEquals(250, repo.getStudents().size());
        assertEquals(40, repo.findCourseByCode("CourseCode_01").orElseThrow().getStudentCount());
        assertTrue(repo.findCourseByCode("CourseCode_01").orElseThrow().hasStudent("Std_ID_170"));
        assertEquals(20, service.getCoursesUsingDefaultDuration().size());
        assertTrue(service.isReadyToSchedule());
    }

    @Test
    void coursesWithoutDurationUseTheDefault() throws IOException {
        DataImportService service = new DataImportService();
        assertTrue(service.importCourses(write("courses.csv", "ALL OF THE COURSES IN THE SYSTEM\nA1\nB1;60\n")).isSuccessful());
        DataRepository repo = service.getRepository();
        assertEquals(CourseImporter.DEFAULT_EXAM_DURATION_MINUTES, repo.findCourseByCode("A1").orElseThrow().getExamDurationMinutes());
        assertEquals(60, repo.findCourseByCode("B1").orElseThrow().getExamDurationMinutes());

        service.setDefaultExamDurationMinutes(120);
        assertEquals(120, repo.findCourseByCode("A1").orElseThrow().getExamDurationMinutes());
        assertEquals(60, repo.findCourseByCode("B1").orElseThrow().getExamDurationMinutes());
        assertEquals(List.of("A1"), service.getCoursesUsingDefaultDuration());
    }

    @Test
    void readsAttendanceListFormat() throws IOException {
        List<Course> courses = List.of(new Course("C1", 60), new Course("C2", 60));
        File f = write("att.csv", "C1\n['S1', 'S2']\n\nC2\n['S2',\n 'S3']\n");
        ImportResult<Course> r = new EnrollmentImporter(new DataValidator(), courses).importFile(f);
        assertTrue(r.isSuccessful(), r.getErrorSummary());
        assertEquals(2, r.getItems().get(0).getStudentCount());
        assertEquals(2, r.getItems().get(1).getStudentCount());
        assertSame(r.getItems().get(0).getStudents().get(1), r.getItems().get(1).getStudents().get(0));
    }

    @Test
    void reportsAttendanceListErrors() throws IOException {
        List<Course> courses = List.of(new Course("C1", 60), new Course("C2", 60));
        List<Student> known = List.of(new Student("S1"), new Student("S2"));
        File f = write("att.csv", "C1\n['S1', 'S9']\nXX\n['S1']\nC2\nC1\n['S1'\n");
        ImportResult<Course> r = new EnrollmentImporter(new DataValidator(), courses, known).importFile(f);
        assertFalse(r.isSuccessful());
        assertTrue(hasError(r, 2, "Unknown student ID S9"));
        assertTrue(hasError(r, 3, "Unknown course code XX"));
        assertTrue(hasError(r, 5, "No student list found for course C2"));
        assertTrue(hasError(r, 7, "not closed"));
    }

    @Test
    void importsStudentFileAndReportsDuplicates() throws IOException {
        ImportResult<Student> ok = new StudentImporter(new DataValidator())
                .importFile(write("st.csv", "ALL OF THE STUDENTS IN THE SYSTEM\nS1\nS2\n"));
        assertTrue(ok.isSuccessful(), ok.getErrorSummary());
        assertEquals(2, ok.getItems().size());

        ImportResult<Student> bad = new StudentImporter(new DataValidator())
                .importFile(write("st2.csv", "S1\nS1\nS 3\nS4;S5\n"));
        assertTrue(hasError(bad, 2, "Duplicate student ID S1"));
        assertTrue(hasError(bad, 3, "contains spaces"));
        assertTrue(hasError(bad, 4, "one student ID per line"));
    }

    @Test
    void firstRecordWithSpacesIsNotTakenAsHeader() throws IOException {
        ImportResult<Course> reg = new EnrollmentImporter(new DataValidator(), List.of())
                .importFile(write("reg.csv", "CS101; S1, S2, S3\nCS102;S1\n"));
        assertTrue(reg.isSuccessful(), reg.getErrorSummary());
        assertEquals(2, reg.getItems().size());
        assertEquals("CS101", reg.getItems().get(0).getCourseCode());
        assertEquals(3, reg.getItems().get(0).getStudentCount());

        ImportResult<Course> list = new EnrollmentImporter(new DataValidator(), List.of())
                .importFile(write("reg2.csv", "CS101\n['S1', 'S2', 'S3']\n"));
        assertTrue(list.isSuccessful(), list.getErrorSummary());
        assertEquals(3, list.getItems().get(0).getStudentCount());

        ImportResult<Classroom> rooms = new ClassroomImporter(new DataValidator())
                .importFile(write("rooms.csv", "C 101 A; 40\nC-102;30\n"));
        assertTrue(hasError(rooms, 1, "contains spaces"), rooms.getErrorSummary());

        ImportResult<Course> courses = new CourseImporter(new DataValidator())
                .importFile(write("courses.csv", "SE 302 A; 90\nCS101;60\n"));
        assertTrue(hasError(courses, 1, "contains spaces"), courses.getErrorSummary());

        ImportResult<Course> noDuration = new CourseImporter(new DataValidator())
                .importFile(write("courses2.csv", "SE 302 A\nCS101\n"));
        assertTrue(hasError(noDuration, 1, "contains spaces"), noDuration.getErrorSummary());

        ImportResult<Student> students = new StudentImporter(new DataValidator())
                .importFile(write("students.csv", "Std ID 1\nS2\n"));
        assertTrue(hasError(students, 1, "contains spaces"), students.getErrorSummary());
    }

    @Test
    void headerDetection() {
        assertTrue(CsvFileReader.looksLikeHeader("ALL OF THE CLASSROOMS; AND THEIR CAPACITIES IN THE SYSTEM"));
        assertTrue(CsvFileReader.looksLikeHeader("ALL OF THE COURSES IN THE SYSTEM"));
        assertTrue(CsvFileReader.looksLikeHeader("ALL OF THE STUDENTS IN THE SYSTEM"));
        assertTrue(CsvFileReader.looksLikeHeader("RoomID;Capacity"));
        assertTrue(CsvFileReader.looksLikeHeader("CourseCode;StdID1,StdID2"));
        assertTrue(CsvFileReader.looksLikeHeader("Course Code; Students"));
        assertFalse(CsvFileReader.looksLikeHeader("CS101; S1, S2, S3"));
        assertFalse(CsvFileReader.looksLikeHeader("CS101;S1,S2,S3"));
        assertFalse(CsvFileReader.looksLikeHeader("C-101; 40"));
        assertFalse(CsvFileReader.looksLikeHeader("Std_ID_001"));
        assertFalse(CsvFileReader.looksLikeHeader("SE 302 A"));
        assertFalse(CsvFileReader.looksLikeHeader("Std ID 1"));
        assertFalse(CsvFileReader.looksLikeHeader("['Std_ID_001', 'Std_ID_002', 'Std_ID_003']"));
    }

    @Test
    void inputFilesAreNotModified() throws IOException {
        File f = write("rooms.csv", "C-101;40\n");
        long modified = f.lastModified();
        byte[] before = Files.readAllBytes(f.toPath());
        new DataImportService().importClassrooms(f);
        assertArrayEquals(before, Files.readAllBytes(f.toPath()));
        assertEquals(modified, f.lastModified());
    }
}
