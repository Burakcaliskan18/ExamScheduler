package com.examscheduler.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ImportResult<T> {
    private final List<T> items;
    private final List<ValidationError> errors;

    public ImportResult(List<T> items, List<ValidationError> errors) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        this.errors = errors == null ? new ArrayList<>() : new ArrayList<>(errors);
    }

    public static <T> ImportResult<T> failure(List<ValidationError> errors) {
        return new ImportResult<>(null, errors);
    }

    public boolean isSuccessful() {
        return errors.isEmpty();
    }

    public List<T> getItems() {
        return isSuccessful() ? Collections.unmodifiableList(items) : Collections.emptyList();
    }

    public List<ValidationError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public void addError(ValidationError error) {
        if (error != null) {
            errors.add(error);
        }
    }

    public String getErrorSummary() {
        StringBuilder sb = new StringBuilder();
        for (ValidationError e : errors) {
            if (sb.length() > 0) {
                sb.append(System.lineSeparator());
            }

            sb.append(e);
        }

        return sb.toString();
    }
}
