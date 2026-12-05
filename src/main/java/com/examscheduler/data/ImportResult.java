package com.examscheduler.data;

import java.util.List;

public class ImportResult<T> {
    private List<T> items;
    private List<ValidationError> errors;

    public ImportResult(List<T> items, List<ValidationError> errors) {
    }

    public boolean isSuccessful() {
        return false;
    }

    public List<T> getItems() {
        return null;
    }

    public List<ValidationError> getErrors() {
        return null;
    }

    public boolean hasErrors() {
        return false;
    }

    public void addError(ValidationError error) {
    }
}
