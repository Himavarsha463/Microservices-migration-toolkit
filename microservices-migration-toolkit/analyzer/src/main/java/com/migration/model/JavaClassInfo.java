package com.migration.model;

import java.util.Set;

public class JavaClassInfo {
    private final String className;
    private final String packageName;
    private final String filePath;
    private final Set<String> imports;
    private final Set<String> annotations;

    public JavaClassInfo(String className, String packageName, String filePath,
                         Set<String> imports, Set<String> annotations) {
        this.className   = className;
        this.packageName = packageName;
        this.filePath    = filePath;
        this.imports     = imports;
        this.annotations = annotations;
    }

    public String getClassName()   { return className; }
    public String getPackageName() { return packageName; }
    public String getFilePath()    { return filePath; }
    public Set<String> getImports()     { return imports; }
    public Set<String> getAnnotations() { return annotations; }
}
