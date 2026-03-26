package com.migration.cli;

import com.migration.analyzer.MonolithAnalyzer;
import com.migration.helm.HelmGenerator;
import com.migration.model.AnalysisReport;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.File;
import java.util.concurrent.Callable;

@Command(
    name = "migrate",
    mixinStandardHelpOptions = true,
    version = "1.0.0",
    description = "Microservices Migration Toolkit - Analyze and decompose monolithic Java applications"
)
public class MigrationCLI implements Callable<Integer> {

    @Parameters(index = "0", description = "Path to the Java project root directory")
    private File projectPath;

    @Option(names = {"-o", "--output"}, description = "Output directory for generated files", defaultValue = "./migration-output")
    private File outputDir;

    @Option(names = {"-n", "--name"}, description = "Application name", defaultValue = "my-app")
    private String appName;

    @Option(names = {"--helm"}, description = "Generate Helm charts", defaultValue = "true")
    private boolean generateHelm;

    @Option(names = {"--report"}, description = "Generate migration report", defaultValue = "true")
    private boolean generateReport;

    @Option(names = {"--namespace"}, description = "Kubernetes namespace", defaultValue = "default")
    private String namespace;

    public static void main(String[] args) {
        int exitCode = new CommandLine(new MigrationCLI()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() throws Exception {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   Microservices Migration Toolkit v1.0   ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println();

        if (!projectPath.exists() || !projectPath.isDirectory()) {
            System.err.println("❌ Project path not found: " + projectPath.getAbsolutePath());
            return 1;
        }

        outputDir.mkdirs();
        System.out.println("📁 Analyzing project: " + projectPath.getAbsolutePath());
        System.out.println("📦 App name: " + appName);
        System.out.println("🔧 Output: " + outputDir.getAbsolutePath());
        System.out.println();

        // Step 1: Analyze the monolith
        System.out.println("🔍 Step 1/3 — Scanning Java source files...");
        MonolithAnalyzer analyzer = new MonolithAnalyzer(projectPath);
        AnalysisReport report = analyzer.analyze();

        System.out.println("   ✅ Found " + report.getTotalClasses() + " classes");
        System.out.println("   ✅ Detected " + report.getServiceCandidates().size() + " service candidates");
        System.out.println("   ✅ Identified " + report.getDependencies().size() + " inter-module dependencies");
        System.out.println();

        // Step 2: Generate report
        if (generateReport) {
            System.out.println("📊 Step 2/3 — Generating migration report...");
            report.exportMarkdown(new File(outputDir, "MIGRATION_REPORT.md"), appName);
            System.out.println("   ✅ Report saved → MIGRATION_REPORT.md");
            System.out.println();
        }

        // Step 3: Generate Helm charts
        if (generateHelm) {
            System.out.println("⚙️  Step 3/3 — Generating Kubernetes Helm charts...");
            HelmGenerator helmGen = new HelmGenerator(report, appName, namespace);
            helmGen.generate(new File(outputDir, "helm"));
            System.out.println("   ✅ Helm charts saved → helm/");
            System.out.println();
        }

        System.out.println("════════════════════════════════════════════");
        System.out.println("✅ Migration analysis complete!");
        System.out.println("📂 Output directory: " + outputDir.getAbsolutePath());
        System.out.println();
        System.out.println("Next steps:");
        System.out.println("  1. Review MIGRATION_REPORT.md for service boundaries");
        System.out.println("  2. cd helm/ && helm install " + appName + " .");
        System.out.println("  3. Apply Kubernetes manifests: kubectl apply -f helm/templates/");
        return 0;
    }
}
