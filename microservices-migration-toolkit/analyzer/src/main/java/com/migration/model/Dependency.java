package com.migration.model;

public class Dependency {
    private final String fromPackage;
    private final String toPackage;
    private final String className;

    public Dependency(String fromPackage, String toPackage, String className) {
        this.fromPackage = fromPackage;
        this.toPackage   = toPackage;
        this.className   = className;
    }

    public String getFromPackage() { return fromPackage; }
    public String getToPackage()   { return toPackage; }
    public String getClassName()   { return className; }
}
