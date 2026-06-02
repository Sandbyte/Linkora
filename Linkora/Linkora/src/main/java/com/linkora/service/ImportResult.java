package com.linkora.service;

import java.util.List;

public class ImportResult {
    public final int imported;
    public final int skipped;
    public final List<String> skippedNames;

    public ImportResult(int imported, int skipped, List<String> skippedNames) {
        this.imported = imported;
        this.skipped = skipped;
        this.skippedNames = skippedNames;
    }
}
