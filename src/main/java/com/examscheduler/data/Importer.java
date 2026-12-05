package com.examscheduler.data;

import java.io.File;
import java.util.List;

public interface Importer<T> {
    boolean isSupported(File file);
    List<ValidationError> validate(File file);
    ImportResult<T> importFile(File file);
}
