# Demo Script: AI-Accelerated CI/CD Pipeline for Java

> **Repo:** [https://aka.ms/pipelines-to-production](https://aka.ms/pipelines-to-production)

## Overview

This demo walks through an end-to-end CI/CD pipeline for the **order-service** — a Spring Boot 3.5 / Java 21 REST API included in this repo. AI assists at every stage: test generation, threat-aware code review, Copilot CLI build analysis in GitHub Actions, and Kubernetes manifest generation.

**Duration:** ~7 minutes  
**Tools:** VS Code, GitHub Copilot (agent mode), GitHub Actions, Copilot CLI  
**Audience:** Java developers and IT admins at JDConf 2026

---

## Repo Structure

```
pipelines-to-production/
├── src/main/java/com/example/orderservice/
│   ├── OrderServiceApplication.java   ← Spring Boot entry point
│   ├── Order.java                     ← Order model
│   ├── OrderService.java              ← Business logic (has intentional vulnerabilities)
│   └── OrderController.java           ← REST controller (4 endpoints)
├── src/main/resources/
│   └── application.properties         ← Actuator config for K8s probes
├── src/test/java/com/example/orderservice/
│   ├── OrderServiceTest.java          ← 9 JUnit 5 + AssertJ tests
│   └── OrderServiceApplicationTests.java
├── .github/workflows/
│   └── ai-pipeline.yml                ← GitHub Actions + Copilot CLI
├── k8s/
│   ├── deployment.yaml                ← AKS Deployment (2 replicas, probes)
│   ├── service.yaml                   ← ClusterIP Service
│   └── hpa.yaml                       ← HPA (CPU 70%, 2–10 replicas)
├── aca/
│   └── containerapp.yaml              ← Azure Container Apps config
├── Dockerfile                         ← Multi-stage build (Microsoft OpenJDK 21)
├── pom.xml                            ← Maven project file
└── README.md
```

---

## Pre-Demo Setup (Do Before the Session)

### 1. Prerequisites

- **VS Code** with the following extensions installed:
  - [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack)
  - [GitHub Copilot](https://marketplace.visualstudio.com/items?itemName=GitHub.copilot)
  - [GitHub Copilot Chat](https://marketplace.visualstudio.com/items?itemName=GitHub.copilot-chat)
- **Java 21+** installed ([Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/download))
- **Maven 3.9+** installed
- **GitHub account** with Copilot license
- **GitHub CLI** with Copilot CLI extension: `gh extension install github/gh-copilot`

### 2. Clone and Verify the Project

```bash
# Clone the demo repo
git clone https://github.com/bbenz/pipelines-to-production.git
cd pipelines-to-production

# Build and run all tests — confirm 10 tests pass
mvn clean verify

# (Optional) Start the service locally
mvn spring-boot:run

# Test the endpoints
curl http://localhost:8080/api/orders
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Alice","product":"Widget","quantity":3,"totalPrice":29.97}'
curl "http://localhost:8080/api/orders/search?name=alice"
```

### 3. Configure the GitHub Actions Workflow

The workflow is already staged at `.github/workflows/ai-pipeline.yml`. Before the demo:

1. Push the repo to your GitHub account
2. Add a repository secret named `COPILOT_PAT` with a GitHub PAT that has Copilot access
3. Trigger a run (push to `main` or use **Actions → Run workflow**) so you have a completed run to show

### 4. Pre-open Tabs in VS Code

Have these files open before starting the demo:
- `src/main/java/com/example/orderservice/OrderService.java`
- `pom.xml`
- `.github/workflows/ai-pipeline.yml`
- Copilot Chat panel (Ctrl+Shift+I)

### 5. Know the Intentional Vulnerabilities

`OrderService.java` contains **4 intentional security issues** marked with `// VULNERABILITY:` comments. These exist so Copilot has real findings during the security review demo (Step 2):

| Vulnerability | Location | What Copilot Should Flag |
|---------------|----------|-------------------------|
| SQL injection pattern | `searchByCustomerName()` | String concatenation building a query string |
| Missing input validation | `createOrder()` | Negative quantities, null product accepted |
| Sensitive data logging | `createOrder()` | Customer name logged in plaintext |
| Mutable collection exposure | `getAllOrders()` | Returns internal `ArrayList` directly |

---

## Live Demo Script

### Step 1: Generate Unit Tests with Copilot Agent Mode (2 min)

> **Say:** "Let's start where every Java developer starts — writing tests. Except we're going to let AI do the heavy lifting."

**Note:** The repo already contains `src/test/java/com/example/orderservice/OrderServiceTest.java` with 9 passing tests. For this demo, you can either:
- **(Option A)** Delete the test file before the demo and let Copilot regenerate it live
- **(Option B)** Keep the tests and ask Copilot to add more edge cases on top of what exists

**Option A — regenerate from scratch:**

1. Before the demo, delete `OrderServiceTest.java`:
   ```bash
   rm src/test/java/com/example/orderservice/OrderServiceTest.java
   ```

2. **Open Copilot Chat** in agent mode (click the agent icon or type `@workspace`)

3. **Type the prompt:**
   ```
   Analyze src/main/java/com/example/orderservice/OrderService.java
   and generate comprehensive JUnit 5 tests.
   Include edge cases: null inputs, empty collections, boundary values.
   Use AssertJ assertions. Run the tests and fix any failures.
   ```

**Option B — extend existing tests:**

1. **Open Copilot Chat** and type:
   ```
   Look at src/test/java/com/example/orderservice/OrderServiceTest.java
   and src/main/java/com/example/orderservice/OrderService.java.
   Add additional edge case tests: null customerName in search,
   negative quantity in calculateTotal, concurrent order creation.
   Use AssertJ. Run the tests and fix any failures.
   ```

4. **Talk through what's happening:**
   > "Copilot is reading the source code, understanding the method contracts, generating tests, running them, and iterating on any failures. This would take me an hour — it takes about 30 seconds."

5. **Show the generated test file** — highlight:
   - Edge case tests (null handling, empty lists)
   - Parameterized tests if generated
   - The test count and coverage improvement

6. **Run the tests** to prove they pass:
   ```bash
   mvn test
   ```
   Expected: all tests pass (10+ tests depending on what Copilot generated).

> **Transition:** "Tests are green. Now let's see what happens when we submit this code for review."

---

### Step 2: AI-Powered Code Review for Security (1.5 min)

> **Say:** "Every PR should get a security review. Let's see what AI catches that a human might miss."

1. **Open Copilot Chat** and type:
   ```
   Review src/main/java/com/example/orderservice/OrderService.java
   for security issues. Check for OWASP Top 10 vulnerabilities, especially:
   - SQL injection
   - Sensitive data exposure
   - Input validation gaps
   Suggest fixes for any issues found.
   ```

2. **Show the findings.** Copilot should flag all 4 intentional vulnerabilities:
   - `searchByCustomerName()` — SQL injection pattern (string concatenation for query building)
   - `createOrder()` — no input validation (negative quantities, null fields accepted)
   - `createOrder()` — customer name logged in plaintext (sensitive data exposure)
   - `getAllOrders()` — mutable internal list returned directly

3. **Accept a fix** — show how Copilot applies the change inline. Good candidates:
   - Adding `@Valid` annotation and Bean Validation constraints to `Order`
   - Returning `Collections.unmodifiableList()` from `getAllOrders()`
   - Removing customer name from log messages

> **Transition:** "Good — we've caught a real issue before it was merged. Now let's look at what happens in the CI pipeline."

---

### Step 3: Copilot CLI in GitHub Actions (2 min)

> **Say:** "This is brand new — you can now run Copilot CLI directly inside GitHub Actions. Let me show you how that works."

1. **Show the workflow file** — open `.github/workflows/ai-pipeline.yml` in VS Code:
   > "We install Copilot CLI on the runner, authenticate with a PAT, and pass it a prompt. The key flags: `--allow-tool` scopes what it can access, and `--no-ask-user` keeps it non-interactive."

   Walk through the key sections:
   - **Build step:** `mvn clean verify 2>&1 | tee build-output.txt` — captures all output
   - **Install step:** `npm install -g @github/copilot`
   - **AI Analysis step:** the prompt asks Copilot to summarize build status, test failures, deprecation warnings, and dependency issues
   - **Summary step:** `cat build-report.md >> "$GITHUB_STEP_SUMMARY"` — surfaces the report in the Actions UI

2. **Show a completed workflow run** (pre-run this before the demo):
   - Navigate to the GitHub repo **Actions** tab
   - Open the latest run of "AI-Accelerated Pipeline"
   - Show the **AI Build Analysis** step output
   - Show the workflow **Summary** tab with the generated `build-report.md`

3. **Highlight the key benefits:**
   > "It read the build output, identified the warnings, and wrote a human-readable summary — automatically, on every push. No one had to read 500 lines of Maven output."

   The workflow also includes a `docker-build` job that builds the image using the repo's `Dockerfile`.

> **Transition:** "Build is green, tests pass, security reviewed. Now we need to deploy. And that means Kubernetes YAML."

---

### Step 4: AI-Generated Kubernetes Manifests (1.5 min)

> **Say:** "Nobody wants to write Kubernetes YAML from scratch. Let's let AI generate it from our application config."

**Note:** The repo already contains generated manifests in `k8s/` and `aca/`. For the demo you can either show the pre-generated files or ask Copilot to regenerate them live.

**Option A — show pre-generated manifests:**

1. Open `k8s/deployment.yaml`, `k8s/service.yaml`, and `k8s/hpa.yaml` in VS Code
2. Walk through the key details:
   - **deployment.yaml:** 2 replicas, readiness/liveness probes on `/actuator/health/readiness` and `/actuator/health/liveness`, resource limits (512Mi / 500m CPU), `JAVA_OPTS` with `-XX:MaxRAMPercentage=75.0`
   - **service.yaml:** ClusterIP on port 80 → targetPort 8080
   - **hpa.yaml:** CPU-based autoscaling at 70%, 2–10 replicas
3. Optionally show `aca/containerapp.yaml` for the Azure Container Apps alternative

**Option B — generate live with Copilot:**

1. **Open Copilot Chat** and type:
   ```
   Generate Kubernetes manifests for this Spring Boot service:
   - Deployment with 2 replicas
   - Service (ClusterIP)
   - HPA based on CPU (target 70%, min 2, max 10)
   - Readiness probe on /actuator/health/readiness
   - Liveness probe on /actuator/health/liveness
   - Resource limits: 512Mi memory, 500m CPU
   Target: Azure Kubernetes Service (AKS)
   ```

2. **Compare** what Copilot generates with the files already in `k8s/`

3. **Point out what AI got right** that's easy to get wrong manually:
   > "It set the readiness probe on the right actuator path, it sized memory for a typical Spring Boot app, and it included the HPA. That's three common mistakes eliminated."

---

### Step 5: Show the Guardrails (30 sec)

> **Say:** "The critical point: AI proposed all of these changes. But nothing shipped without a human approving it."

- Point to the PR "Approve" button
- Point to the branch protection rules
- Point to the `--allow-tool` scoping in `.github/workflows/ai-pipeline.yml` — Copilot CLI can only run `cat` and `write`, nothing else

> "AI accelerates. Humans approve. That's the pattern."

---

## Deployment Options (Post-Demo / Bonus)

This repo includes deployment configs for two Azure targets. These can be shown as a bonus or referenced during Q&A.

### Deploy to AKS

```bash
# Build and push the Docker image
docker build -t <your-acr>.azurecr.io/order-service:latest .
docker push <your-acr>.azurecr.io/order-service:latest

# Update the image reference in k8s/deployment.yaml, then:
kubectl apply -f k8s/
```

### Deploy to Azure Container Apps

```bash
az containerapp up \
  --name order-service \
  --resource-group <your-rg> \
  --source .
```

Or use the config in `aca/containerapp.yaml` after updating the subscription/resource group placeholders.

---

## Fallback Plan

If live demo fails:
1. Pre-record a 3-minute screencast of the full flow
2. Have screenshots of each step ready as backup slides
3. The following artifacts exist in the repo and can be shown from local files:
   - `src/test/java/com/example/orderservice/OrderServiceTest.java` — pre-generated tests (9 tests, all passing)
   - `k8s/deployment.yaml`, `k8s/service.yaml`, `k8s/hpa.yaml` — pre-generated K8s manifests
   - `aca/containerapp.yaml` — pre-generated ACA config
   - `.github/workflows/ai-pipeline.yml` — the workflow can be walked through without running it

---

## Key Links

| Resource | URL |
|----------|-----|
| **This repo** | https://aka.ms/pipelines-to-production |
| Copilot CLI + GitHub Actions | https://docs.github.com/en/copilot/how-tos/copilot-cli/automate-copilot-cli/automate-with-actions |
| Copilot CLI Reference | https://docs.github.com/en/copilot/reference/copilot-cli-reference/cli-command-reference |
| GitHub Copilot | https://github.com/features/copilot |
| VS Code Extension Pack for Java | https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack |
| Microsoft Build of OpenJDK | https://learn.microsoft.com/java/openjdk/download |
| Azure Kubernetes Service | https://learn.microsoft.com/azure/aks |
| Azure Container Apps | https://learn.microsoft.com/azure/container-apps |
| Microsoft Foundry | https://ai.azure.com |
| GitHub Models | https://github.com/marketplace/models |
| Agentic DevOps Blog | https://azure.microsoft.com/blog/agentic-devops-evolving-software-development |
| Spring Boot Actuator | https://docs.spring.io/spring-boot/reference/actuator/ |
