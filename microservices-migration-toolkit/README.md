# Microservices Migration Toolkit

[![Build](https://github.com/himavarshakalakonda/microservices-migration-toolkit/actions/workflows/build.yml/badge.svg)](https://github.com/himavarshakalakonda/microservices-migration-toolkit/actions)
[![Java](https://img.shields.io/badge/Java-17-blue)](https://openjdk.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

A CLI tool that **analyzes monolithic Java applications** and generates:
- 📊 A detailed **migration report** with service boundary recommendations
- ⚙️  Production-ready **Kubernetes Helm charts** for each detected microservice
- 🏗️  **API Gateway** and namespace scaffolding

Inspired by real-world enterprise migration experience (HCL Technologies — 30% perf improvement, 50% faster release cycles).

---

## Demo

```
$ java -jar migrate.jar ./my-monolith --name ecommerce-app

╔══════════════════════════════════════════╗
║   Microservices Migration Toolkit v1.0   ║
╚══════════════════════════════════════════╝

🔍 Step 1/3 — Scanning Java source files...
   ✅ Found 142 classes
   ✅ Detected 6 service candidates
   ✅ Identified 23 inter-module dependencies

📊 Step 2/3 — Generating migration report...
   ✅ Report saved → MIGRATION_REPORT.md

⚙️  Step 3/3 — Generating Kubernetes Helm charts...
   ✅ Generated 6 service Helm charts

✅ Migration analysis complete!
```

---

## Features

| Feature | Description |
|---------|-------------|
| **Domain Detection** | Identifies service boundaries from package names, class annotations, and naming conventions |
| **Dependency Graph** | Maps cross-module dependencies to highlight tight coupling |
| **Helm Chart Generation** | Produces `Deployment`, `Service`, `HPA`, `ConfigMap`, and `Ingress` YAMLs per service |
| **Migration Issues** | Flags god classes, controller-entity coupling, and other migration blockers |
| **Migration Report** | Generates a markdown report with recommended Strangler Fig migration path |

---

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+

### Build

```bash
git clone https://github.com/himavarshakalakonda/microservices-migration-toolkit.git
cd microservices-migration-toolkit
mvn clean package -DskipTests
```

### Run

```bash
java -jar cli/target/migrate.jar <path-to-your-java-project> \
  --name my-app \
  --output ./migration-output \
  --namespace production
```

### Options

| Option | Default | Description |
|--------|---------|-------------|
| `<project-path>` | required | Path to Java project root |
| `-n, --name` | `my-app` | Application name |
| `-o, --output` | `./migration-output` | Output directory |
| `--namespace` | `default` | Kubernetes namespace |
| `--helm` | `true` | Generate Helm charts |
| `--report` | `true` | Generate migration report |

### Docker

```bash
docker build -t migration-toolkit .
docker run -v /your/project:/project -v $(pwd)/output:/output \
  migration-toolkit /project --name my-app --output /output
```

---

## Output Structure

```
migration-output/
├── MIGRATION_REPORT.md          # Full analysis report
└── helm/
    ├── Chart.yaml               # Umbrella chart
    ├── values.yaml              # Global values
    ├── infra/
    │   ├── namespace.yaml
    │   └── api-gateway.yaml
    └── charts/
        ├── user-service/
        │   ├── Chart.yaml
        │   ├── values.yaml
        │   └── templates/
        │       ├── deployment.yaml
        │       ├── service.yaml
        │       ├── hpa.yaml
        │       ├── configmap.yaml
        │       └── ingress.yaml
        └── order-service/ ...
```

---

## Service Detection

The toolkit detects service candidates by matching domain keywords in class names and packages:

| Service | Keywords |
|---------|----------|
| `user-service` | user, account, profile, auth, login |
| `order-service` | order, cart, checkout, purchase |
| `payment-service` | payment, billing, invoice, charge |
| `product-service` | product, catalog, inventory, item |
| `notification-service` | notification, email, sms, alert |
| `report-service` | report, analytics, dashboard, metric |

---

## Recommended Migration Approach

1. **Strangler Fig Pattern** — Migrate one service at a time, route traffic gradually
2. **API Gateway** — Use NGINX / AWS ALB to route between monolith and new services  
3. **Database per Service** — Each microservice owns its own data store
4. **Event-Driven Async** — Use Kafka for inter-service communication

---

## Tech Stack

- **Java 17** — Core analysis engine
- **picocli** — CLI framework
- **Maven** — Build & multi-module project management
- **Helm / Kubernetes** — Generated deployment manifests
- **GitHub Actions** — CI/CD pipeline

---

## Author

**Himavarsha Kalakonda**  
Full Stack Software Engineer (Java / AI Focus)  
[LinkedIn](https://linkedin.com/in/himavarshakalakonda) · [Email](mailto:himavarshakalakonda045@gmail.com)

---

## License

MIT License — see [LICENSE](LICENSE)
