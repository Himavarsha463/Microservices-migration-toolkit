package com.migration.analyzer;

import com.migration.model.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;

/**
 * Analyzes a monolithic Java project and identifies microservice candidates
 * based on package structure, class relationships, and domain patterns.
 */
public class MonolithAnalyzer {

    private final File projectRoot;
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^package\\s+([\\w.]+);");
    private static final Pattern IMPORT_PATTERN  = Pattern.compile("^import\\s+([\\w.]+);");
    private static final Pattern CLASS_PATTERN   = Pattern.compile("(class|interface|enum)\\s+(\\w+)");
    private static final Pattern REST_PATTERN    = Pattern.compile("@(RestController|Controller|RequestMapping|GetMapping|PostMapping)");
    private static final Pattern ENTITY_PATTERN  = Pattern.compile("@(Entity|Table|Document|Repository)");
    private static final Pattern SERVICE_PATTERN = Pattern.compile("@(Service|Component|Bean)");

    // Domain keyword groups for service candidate detection
    private static final Map<String, List<String>> DOMAIN_KEYWORDS = new LinkedHashMap<>();
    static {
        DOMAIN_KEYWORDS.put("user-service",     Arrays.asList("user", "account", "profile", "auth", "login", "registration"));
        DOMAIN_KEYWORDS.put("order-service",    Arrays.asList("order", "cart", "checkout", "purchase", "transaction"));
        DOMAIN_KEYWORDS.put("payment-service",  Arrays.asList("payment", "billing", "invoice", "charge", "refund"));
        DOMAIN_KEYWORDS.put("product-service",  Arrays.asList("product", "catalog", "inventory", "item", "stock"));
        DOMAIN_KEYWORDS.put("notification-service", Arrays.asList("notification", "email", "sms", "alert", "message"));
        DOMAIN_KEYWORDS.put("report-service",   Arrays.asList("report", "analytics", "dashboard", "metric", "stats"));
        DOMAIN_KEYWORDS.put("config-service",   Arrays.asList("config", "setting", "property", "environment"));
    }

    public MonolithAnalyzer(File projectRoot) {
        this.projectRoot = projectRoot;
    }

    public AnalysisReport analyze() throws IOException {
        List<JavaClassInfo> classes = new ArrayList<>();

        // Walk all .java files
        Files.walk(projectRoot.toPath())
            .filter(p -> p.toString().endsWith(".java"))
            .forEach(path -> {
                try {
                    JavaClassInfo info = parseJavaFile(path.toFile());
                    if (info != null) classes.add(info);
                } catch (IOException e) {
                    System.err.println("   ⚠️  Could not parse: " + path);
                }
            });

        List<ServiceCandidate> candidates = detectServiceCandidates(classes);
        List<Dependency> dependencies = buildDependencyGraph(classes);
        List<MigrationIssue> issues = detectMigrationIssues(classes);

        return new AnalysisReport(classes, candidates, dependencies, issues);
    }

    private JavaClassInfo parseJavaFile(File file) throws IOException {
        String content = new String(Files.readAllBytes(file.toPath()));
        String[] lines = content.split("\n");

        String packageName = "";
        String className = "";
        Set<String> imports = new HashSet<>();
        Set<String> annotations = new HashSet<>();

        for (String line : lines) {
            line = line.trim();
            Matcher pkgM = PACKAGE_PATTERN.matcher(line);
            if (pkgM.find()) packageName = pkgM.group(1);

            Matcher impM = IMPORT_PATTERN.matcher(line);
            if (impM.find()) imports.add(impM.group(1));

            Matcher clsM = CLASS_PATTERN.matcher(line);
            if (clsM.find() && className.isEmpty()) className = clsM.group(2);

            if (REST_PATTERN.matcher(line).find())    annotations.add("REST");
            if (ENTITY_PATTERN.matcher(line).find())  annotations.add("ENTITY");
            if (SERVICE_PATTERN.matcher(line).find()) annotations.add("SERVICE");
        }

        if (className.isEmpty()) return null;
        return new JavaClassInfo(className, packageName, file.getPath(), imports, annotations);
    }

    private List<ServiceCandidate> detectServiceCandidates(List<JavaClassInfo> classes) {
        Map<String, ServiceCandidate> candidateMap = new LinkedHashMap<>();

        for (JavaClassInfo cls : classes) {
            String combined = (cls.getClassName() + " " + cls.getPackageName()).toLowerCase();
            for (Map.Entry<String, List<String>> entry : DOMAIN_KEYWORDS.entrySet()) {
                for (String keyword : entry.getValue()) {
                    if (combined.contains(keyword)) {
                        candidateMap.computeIfAbsent(entry.getKey(),
                            k -> new ServiceCandidate(k, entry.getValue().get(0)))
                            .addClass(cls);
                        break;
                    }
                }
            }
        }

        // Classes not matched → suggest a generic "core-service"
        Set<String> matchedClasses = candidateMap.values().stream()
            .flatMap(c -> c.getClasses().stream())
            .map(JavaClassInfo::getClassName)
            .collect(Collectors.toSet());

        List<JavaClassInfo> unmatched = classes.stream()
            .filter(c -> !matchedClasses.contains(c.getClassName()))
            .collect(Collectors.toList());

        if (!unmatched.isEmpty()) {
            ServiceCandidate core = new ServiceCandidate("core-service", "core");
            unmatched.forEach(core::addClass);
            candidateMap.put("core-service", core);
        }

        return new ArrayList<>(candidateMap.values());
    }

    private List<Dependency> buildDependencyGraph(List<JavaClassInfo> classes) {
        List<Dependency> deps = new ArrayList<>();
        Map<String, String> classToPackage = new HashMap<>();
        classes.forEach(c -> classToPackage.put(c.getClassName(), c.getPackageName()));

        for (JavaClassInfo cls : classes) {
            for (String imp : cls.getImports()) {
                String importedClass = imp.substring(imp.lastIndexOf('.') + 1);
                if (classToPackage.containsKey(importedClass) &&
                    !classToPackage.get(importedClass).equals(cls.getPackageName())) {
                    deps.add(new Dependency(cls.getPackageName(), classToPackage.get(importedClass), importedClass));
                }
            }
        }
        return deps;
    }

    private List<MigrationIssue> detectMigrationIssues(List<JavaClassInfo> classes) {
        List<MigrationIssue> issues = new ArrayList<>();
        for (JavaClassInfo cls : classes) {
            // Detect shared state (static fields often indicate shared state)
            // Detect tight DB coupling (JPA entities referenced by controllers)
            if (cls.getAnnotations().contains("REST") && cls.getAnnotations().contains("ENTITY")) {
                issues.add(new MigrationIssue(cls.getClassName(),
                    "HIGH", "Controller directly uses JPA entity — extract a DTO layer before splitting"));
            }
            // Detect large classes (proxy by import count)
            if (cls.getImports().size() > 20) {
                issues.add(new MigrationIssue(cls.getClassName(),
                    "MEDIUM", "High import count (" + cls.getImports().size() + ") — likely a god class, consider splitting"));
            }
        }
        return issues;
    }
}
