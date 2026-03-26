package com.migration.model;

public class MigrationIssue {
    private final String className;
    private final String severity;
    private final String description;

    public MigrationIssue(String className, String severity, String description) {
        this.className   = className;
        this.severity    = severity;
        this.description = description;
    }

    public String getClassName()   { return className; }
    public String getSeverity()    { return severity; }
    public String getDescription() { return description; }
}
