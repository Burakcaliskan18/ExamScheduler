package com.examscheduler.data;

public class ValidationError {
    private final String fileName;
    private final int lineNumber;
    private final String message;

    public ValidationError(String fileName, int lineNumber, String message) {
        this.fileName = fileName == null ? "" : fileName;
        this.lineNumber = Math.max(0, lineNumber);
        this.message = message == null ? "" : message;
    }

    public String getFileName() {
        return fileName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        if (lineNumber > 0) {
            return fileName + ", line " + lineNumber + ": " + message;
        }

        return fileName + ": " + message;
    }
}
