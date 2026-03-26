package com.migration.helm;

import com.migration.model.AnalysisReport;
import com.migration.model.ServiceCandidate;

import java.io.*;
import java.nio.file.Files;

/**
 * Generates production-ready Kubernetes Helm chart scaffolding
 * for each detected microservice candidate.
 */
public class HelmGenerator {

    private final AnalysisReport report;
    private final String appName;
    private final String namespace;

    public HelmGenerator(AnalysisReport report, String appName, String namespace) {
        this.report    = report;
        this.appName   = appName;
        this.namespace = namespace;
    }

    public void generate(File helmDir) throws IOException {
        helmDir.mkdirs();

        // Generate umbrella chart
        writeFile(new File(helmDir, "Chart.yaml"),           buildUmbrellaChart());
        writeFile(new File(helmDir, "values.yaml"),          buildUmbrellaValues());

        // Generate per-service sub-charts
        for (ServiceCandidate svc : report.getServiceCandidates()) {
            File svcDir = new File(helmDir, "charts/" + svc.getName() + "/templates");
            svcDir.mkdirs();

            writeFile(new File(svcDir.getParentFile(), "Chart.yaml"),  buildServiceChart(svc));
            writeFile(new File(svcDir.getParentFile(), "values.yaml"), buildServiceValues(svc));
            writeFile(new File(svcDir, "deployment.yaml"),             buildDeployment(svc));
            writeFile(new File(svcDir, "service.yaml"),                buildService(svc));
            writeFile(new File(svcDir, "hpa.yaml"),                    buildHPA(svc));
            writeFile(new File(svcDir, "configmap.yaml"),              buildConfigMap(svc));

            if (svc.getRestCount() > 0) {
                writeFile(new File(svcDir, "ingress.yaml"), buildIngress(svc));
            }
        }

        // Generate shared infra manifests
        File infraDir = new File(helmDir, "infra");
        infraDir.mkdirs();
        writeFile(new File(infraDir, "namespace.yaml"),    buildNamespace());
        writeFile(new File(infraDir, "api-gateway.yaml"),  buildApiGateway());

        System.out.println("   ✅ Generated " + report.getServiceCandidates().size() + " service Helm charts");
    }

    private String buildUmbrellaChart() {
        return "apiVersion: v2\n" +
               "name: " + appName + "\n" +
               "description: Microservices deployment for " + appName + "\n" +
               "type: application\n" +
               "version: 0.1.0\n" +
               "appVersion: \"1.0.0\"\n" +
               "dependencies:\n" +
               report.getServiceCandidates().stream()
                   .map(s -> "  - name: " + s.getName() + "\n    version: \"0.1.0\"\n    repository: \"file://charts/" + s.getName() + "\"")
                   .reduce("", (a, b) -> a + b + "\n");
    }

    private String buildUmbrellaValues() {
        StringBuilder sb = new StringBuilder();
        sb.append("global:\n");
        sb.append("  namespace: ").append(namespace).append("\n");
        sb.append("  imageRegistry: \"ghcr.io/your-org/\"\n");
        sb.append("  imagePullPolicy: IfNotPresent\n\n");
        for (ServiceCandidate svc : report.getServiceCandidates()) {
            sb.append(svc.getName()).append(":\n");
            sb.append("  enabled: true\n");
            sb.append("  replicaCount: 2\n\n");
        }
        return sb.toString();
    }

    private String buildServiceChart(ServiceCandidate svc) {
        return "apiVersion: v2\n" +
               "name: " + svc.getName() + "\n" +
               "description: Helm chart for " + svc.getName() + "\n" +
               "type: application\n" +
               "version: 0.1.0\n" +
               "appVersion: \"1.0.0\"\n";
    }

    private String buildServiceValues(ServiceCandidate svc) {
        return "replicaCount: 2\n\n" +
               "image:\n" +
               "  repository: ghcr.io/your-org/" + svc.getName() + "\n" +
               "  tag: \"latest\"\n" +
               "  pullPolicy: IfNotPresent\n\n" +
               "service:\n" +
               "  type: ClusterIP\n" +
               "  port: 8080\n\n" +
               "resources:\n" +
               "  limits:\n" +
               "    cpu: 500m\n" +
               "    memory: 512Mi\n" +
               "  requests:\n" +
               "    cpu: 250m\n" +
               "    memory: 256Mi\n\n" +
               "autoscaling:\n" +
               "  enabled: true\n" +
               "  minReplicas: 2\n" +
               "  maxReplicas: 10\n" +
               "  targetCPUUtilizationPercentage: 70\n\n" +
               "env:\n" +
               "  SPRING_PROFILES_ACTIVE: \"kubernetes\"\n" +
               "  SERVER_PORT: \"8080\"\n";
    }

    private String buildDeployment(ServiceCandidate svc) {
        return "apiVersion: apps/v1\n" +
               "kind: Deployment\n" +
               "metadata:\n" +
               "  name: {{ include \"" + svc.getName() + ".fullname\" . }}\n" +
               "  namespace: " + namespace + "\n" +
               "  labels:\n" +
               "    app: " + svc.getName() + "\n" +
               "    version: {{ .Values.image.tag }}\n" +
               "spec:\n" +
               "  replicas: {{ .Values.replicaCount }}\n" +
               "  selector:\n" +
               "    matchLabels:\n" +
               "      app: " + svc.getName() + "\n" +
               "  template:\n" +
               "    metadata:\n" +
               "      labels:\n" +
               "        app: " + svc.getName() + "\n" +
               "    spec:\n" +
               "      containers:\n" +
               "        - name: " + svc.getName() + "\n" +
               "          image: \"{{ .Values.image.repository }}:{{ .Values.image.tag }}\"\n" +
               "          imagePullPolicy: {{ .Values.image.pullPolicy }}\n" +
               "          ports:\n" +
               "            - containerPort: 8080\n" +
               "              protocol: TCP\n" +
               "          envFrom:\n" +
               "            - configMapRef:\n" +
               "                name: " + svc.getName() + "-config\n" +
               "          resources:\n" +
               "            {{- toYaml .Values.resources | nindent 12 }}\n" +
               "          livenessProbe:\n" +
               "            httpGet:\n" +
               "              path: /actuator/health/liveness\n" +
               "              port: 8080\n" +
               "            initialDelaySeconds: 30\n" +
               "            periodSeconds: 15\n" +
               "          readinessProbe:\n" +
               "            httpGet:\n" +
               "              path: /actuator/health/readiness\n" +
               "              port: 8080\n" +
               "            initialDelaySeconds: 20\n" +
               "            periodSeconds: 10\n";
    }

    private String buildService(ServiceCandidate svc) {
        return "apiVersion: v1\n" +
               "kind: Service\n" +
               "metadata:\n" +
               "  name: " + svc.getName() + "\n" +
               "  namespace: " + namespace + "\n" +
               "  labels:\n" +
               "    app: " + svc.getName() + "\n" +
               "spec:\n" +
               "  type: {{ .Values.service.type }}\n" +
               "  ports:\n" +
               "    - port: {{ .Values.service.port }}\n" +
               "      targetPort: 8080\n" +
               "      protocol: TCP\n" +
               "  selector:\n" +
               "    app: " + svc.getName() + "\n";
    }

    private String buildHPA(ServiceCandidate svc) {
        return "apiVersion: autoscaling/v2\n" +
               "kind: HorizontalPodAutoscaler\n" +
               "metadata:\n" +
               "  name: " + svc.getName() + "-hpa\n" +
               "  namespace: " + namespace + "\n" +
               "spec:\n" +
               "  scaleTargetRef:\n" +
               "    apiVersion: apps/v1\n" +
               "    kind: Deployment\n" +
               "    name: " + svc.getName() + "\n" +
               "  minReplicas: {{ .Values.autoscaling.minReplicas }}\n" +
               "  maxReplicas: {{ .Values.autoscaling.maxReplicas }}\n" +
               "  metrics:\n" +
               "    - type: Resource\n" +
               "      resource:\n" +
               "        name: cpu\n" +
               "        target:\n" +
               "          type: Utilization\n" +
               "          averageUtilization: {{ .Values.autoscaling.targetCPUUtilizationPercentage }}\n";
    }

    private String buildConfigMap(ServiceCandidate svc) {
        return "apiVersion: v1\n" +
               "kind: ConfigMap\n" +
               "metadata:\n" +
               "  name: " + svc.getName() + "-config\n" +
               "  namespace: " + namespace + "\n" +
               "data:\n" +
               "  SPRING_PROFILES_ACTIVE: \"kubernetes\"\n" +
               "  SERVER_PORT: \"8080\"\n" +
               "  SERVICE_NAME: \"" + svc.getName() + "\"\n" +
               "  MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE: \"health,info,metrics,prometheus\"\n";
    }

    private String buildIngress(ServiceCandidate svc) {
        String path = "/" + svc.getDomain();
        return "apiVersion: networking.k8s.io/v1\n" +
               "kind: Ingress\n" +
               "metadata:\n" +
               "  name: " + svc.getName() + "-ingress\n" +
               "  namespace: " + namespace + "\n" +
               "  annotations:\n" +
               "    nginx.ingress.kubernetes.io/rewrite-target: /\n" +
               "spec:\n" +
               "  ingressClassName: nginx\n" +
               "  rules:\n" +
               "    - host: api." + appName + ".com\n" +
               "      http:\n" +
               "        paths:\n" +
               "          - path: " + path + "\n" +
               "            pathType: Prefix\n" +
               "            backend:\n" +
               "              service:\n" +
               "                name: " + svc.getName() + "\n" +
               "                port:\n" +
               "                  number: 8080\n";
    }

    private String buildNamespace() {
        return "apiVersion: v1\nkind: Namespace\nmetadata:\n  name: " + namespace + "\n  labels:\n    name: " + namespace + "\n";
    }

    private String buildApiGateway() {
        return "# API Gateway — routes external traffic to microservices\n" +
               "# Deploy an NGINX Ingress Controller or use AWS ALB / Azure Application Gateway\n" +
               "apiVersion: apps/v1\n" +
               "kind: Deployment\n" +
               "metadata:\n" +
               "  name: api-gateway\n" +
               "  namespace: " + namespace + "\n" +
               "spec:\n" +
               "  replicas: 2\n" +
               "  selector:\n" +
               "    matchLabels:\n" +
               "      app: api-gateway\n" +
               "  template:\n" +
               "    metadata:\n" +
               "      labels:\n" +
               "        app: api-gateway\n" +
               "    spec:\n" +
               "      containers:\n" +
               "        - name: nginx\n" +
               "          image: nginx:alpine\n" +
               "          ports:\n" +
               "            - containerPort: 80\n";
    }

    private void writeFile(File file, String content) throws IOException {
        file.getParentFile().mkdirs();
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(content);
        }
    }
}
