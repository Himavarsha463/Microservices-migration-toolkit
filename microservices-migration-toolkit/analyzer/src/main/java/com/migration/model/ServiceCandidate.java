package com.migration.model;

import java.util.ArrayList;
import java.util.List;

public class ServiceCandidate {
    private final String name;
    private final String domain;
    private final List<JavaClassInfo> classes = new ArrayList<>();

    public ServiceCandidate(String name, String domain) {
        this.name   = name;
        this.domain = domain;
    }

    public void addClass(JavaClassInfo cls) { classes.add(cls); }

    public String getName()   { return name; }
    public String getDomain() { return domain; }
    public List<JavaClassInfo> getClasses() { return classes; }

    public int getRestCount()    { return (int) classes.stream().filter(c -> c.getAnnotations().contains("REST")).count(); }
    public int getEntityCount()  { return (int) classes.stream().filter(c -> c.getAnnotations().contains("ENTITY")).count(); }
    public int getServiceCount() { return (int) classes.stream().filter(c -> c.getAnnotations().contains("SERVICE")).count(); }
}
