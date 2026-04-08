# Speaker Notes: Pipelines to Production — AI-Accelerated CI/CD for Java

> **Demo repo:** [https://aka.ms/pipelines-to-production](https://aka.ms/pipelines-to-production)

## Session Info

- **Event:** JDConf 2026 — EMEA Livestream
- **Slot:** April 9, 5:00 AM - 5:25 AM PDT (25 min total)
- **Talk:** ~18 min + ~5 min demo + ~2 min Q&A buffer
- **Speaker:** Brian Benz, Principal Cloud Advocate, Microsoft
- **Adjacent session (before):** Java RAG Made Easy with Spring AI and Elasticsearch — Laura Trotta
- **Adjacent session (after):** Closing Remarks — Sandra Ahlgrimm

---

## Demo Repo Quick Reference

The demo uses the `order-service` project in this repository. Key files to know:

| File | What it does | Demo step |
|------|-------------|-----------|
| `src/main/java/.../OrderService.java` | Business logic with 4 intentional vulnerabilities | Steps 1 & 2 |
| `src/test/java/.../OrderServiceTest.java` | 9 pre-written JUnit 5 tests (delete before demo for Step 1 Option A) | Step 1 |
| `.github/workflows/ai-pipeline.yml` | GitHub Actions workflow with Copilot CLI | Step 3 |
| `k8s/deployment.yaml`, `service.yaml`, `hpa.yaml` | AKS manifests | Step 4 |
| `aca/containerapp.yaml` | Azure Container Apps config | Step 4 (bonus) |
| `Dockerfile` | Multi-stage build, Microsoft OpenJDK 21 | Step 3 (docker-build job) |

**Pre-demo checklist:**
1. `mvn clean verify` passes (10 tests, BUILD SUCCESS)
2. `COPILOT_PAT` secret added to the GitHub repo
3. At least one completed Actions run to show in Step 3
4. VS Code open with `OrderService.java`, `pom.xml`, `ai-pipeline.yml`, and Copilot Chat panel

---

## Talk Flow & Timing

### Slide 1 — Title (30 sec)
> "Hi everyone, I'm Brian Benz. I'm going to show you how AI is reshaping Java CI/CD pipelines — and more importantly, how to add these patterns to your own workflows without losing the reliability and security you already have."

### Slide 2 — Agenda (30 sec)
> Quick overview. Don't read every bullet — just say "We'll progress through the pipeline from code to deploy, with a live demo in the middle."

### Slide 3 — The CI/CD Challenge (1.5 min)
> Set up the problem. This resonates with the audience — they live this every day.  
> Emphasize: "These aren't hypothetical problems. Every Java team I talk to has at least three of these."  
> Don't linger — this is the setup, not the payoff.

### Slide 4 — Where AI Fits in the Pipeline (1.5 min)
> Walk left to right through the four stages. This is the visual anchor for the rest of the talk.  
> Key message: "AI assists at every stage — humans approve, AI accelerates."  
> Mention that Savi Grover's talk earlier in the Americas stream covered similar ground from a tooling perspective — this session focuses on practical patterns.

### Slide 5 — AI-Assisted Java Builds (1 min)
> Quick hits. The audience knows Maven/Gradle pain. Focus on dependency updates and Dockerfile generation.  
> Subtle VS Code mention: "This all works inside your editor — no context-switching."  
> Reference: the repo's `Dockerfile` uses a multi-stage build with Microsoft OpenJDK 21 — you can show this as a concrete example of AI-generated Dockerfile patterns.

### Slide 6 — AI-Generated Tests (1.5 min)
> Two-column slide. Left: what AI generates. Right: how it works in practice.  
> Key point: "The loop is important — Copilot generates, runs, fixes, re-runs. It's not just suggesting code, it's validating it."  
> Mention: "In the demo I'll show this live — the repo has a Spring Boot order service at `src/main/java/com/example/orderservice/OrderService.java` and I'll have Copilot generate JUnit 5 tests for it."  
> The repo already includes 9 pre-written tests in `OrderServiceTest.java` as a baseline.

### Slide 7 — Threat-Aware Code Reviews (1 min)
> This connects to Andres Almiray's "Deploying to Production with Confidence" in the APAC stream and the CVE lifecycle talk in Americas.  
> Don't go deep on OWASP — just name the categories. The audience knows them.  
> Key point: "Copilot provides fix suggestions, not just warnings."  
> Reference: `OrderService.java` has 4 intentional vulnerabilities (SQL injection pattern, missing input validation, sensitive data logging, mutable collection exposure) — all marked with `// VULNERABILITY:` comments.

### Slide 8 — Copilot CLI in GitHub Actions [NEW] (2 min)
> This is the freshest content — lean in here.  
> Walk through the code snippet on the left. Explain each flag.  
> Right-side bullets reinforce the capabilities.  
> Key point: "This runs on any Actions runner. It's a CLI tool, not a special action. You install it, authenticate, and prompt it."  
> Reference: the actual workflow is at `.github/workflows/ai-pipeline.yml` in the demo repo. It has two jobs: `build-and-analyze` (build + Copilot CLI analysis) and `docker-build` (builds the image from the repo's `Dockerfile`).  
> Link: docs.github.com/en/copilot/how-tos/copilot-cli/automate-copilot-cli/automate-with-actions

### Slide 9 — Kubernetes Manifest Generation (1 min)
> Quick but important. The audience writes YAML every week.  
> Focus on the Spring Boot actuator probe generation — it's a concrete, relatable example.  
> Subtle AKS mention here.  
> Reference: the repo has pre-generated manifests in `k8s/` (deployment, service, HPA) and `aca/containerapp.yaml` for Azure Container Apps. The probes use `/actuator/health/readiness` and `/actuator/health/liveness` — configured in `application.properties`.

### Slide 10 — Auto-Tuned Deployments (1 min)
> Two-column ACA vs AKS. Don't play favorites — say "use ACA for simplicity, AKS for control."  
> Key point: "AI-assisted sizing means you're not guessing anymore."  
> The repo includes both: `k8s/` for AKS with JVM-tuned resource limits (512Mi, `-XX:MaxRAMPercentage=75.0`) and `aca/containerapp.yaml` for serverless container deployment.

### Slide 11 — DEMO (5 min)
> See `Demo_Script_AI_CICD_Pipeline.md` in this repo for full step-by-step instructions.  
> The demo has 5 steps using the `order-service` project in this repo:
>   1. Generate unit tests for `OrderService.java` with Copilot Agent Mode
>   2. AI security review — Copilot detects the 4 intentional vulnerabilities
>   3. Walk through `.github/workflows/ai-pipeline.yml` and show a completed run
>   4. Show K8s manifests in `k8s/` (or generate live) and `aca/containerapp.yaml`
>   5. Guardrails — `--allow-tool` scoping, PR approval, humans in the loop
>
> Keep energy high. Talk while things are running.  
> If anything fails, narrate what it *would* show and move on. All artifacts exist as pre-generated files in the repo.

### Slide 12 — What the Demo Showed (30 sec)
> Quick recap. Don't repeat the demo — just reinforce the key points.  
> "Minutes instead of hours per iteration."

### Slide 13 — Guardrails (1.5 min)
> This is the trust slide. The audience is skeptical (rightly so). Address it directly.  
> Hit all six guardrails. The `--allow-tool` scoping connects back to the Actions slide — show `.github/workflows/ai-pipeline.yml` line `--allow-tool='shell(cat:*)'` which limits Copilot CLI to only reading files.  
> Key message: "AI proposes, humans approve. Always."

### Slide 14 — Shortening Feedback Loops (1 min)
> Before/After comparison makes the value concrete.  
> Don't belabor it — the visual says everything.

### Slide 15 — Key Takeaways (1 min)
> Read these out. They're the sentences people will remember.  
> #6 is the closer: "Start with one stage, measure the impact, then expand."

### Slide 16 — Resources & Links (30 sec)
> Don't read every link. Say "These slides will be available — all the links are here. The demo repo is at aka.ms/pipelines-to-production."  
> Call out the Copilot CLI + Actions link specifically since it's new.

### Slide 17 — Questions (remaining time)
> Keep the slide up during Q&A.

### Slide 18 — Thank You
> Mention your on-demand session: "Build Secure, Observable, Production-ready Agents with a Control Plane"  
> Hand off to Sandra's closing remarks.

---

## Complementary Sessions to Reference

| Session | Speaker | Stream | Connection |
|---------|---------|--------|------------|
| Intelligent Java Tooling | Savi Grover | Americas | Very similar topic — differentiate by focusing on practical patterns |
| Deploying to Production with Confidence | Andres Almiray | APAC | Supply chain security, SBOMs, SLSA |
| Secrets from Microsoft's Agentic DevOps Transformation | Jenny Ferries | APAC | Agentic DevOps at Microsoft scale |
| From Vulnerability to Victory | Anthony Dahanne | Americas | CVE lifecycle — complements threat-aware reviews |
| Build Secure, Observable, Production-ready Agents | Brian Benz | On-Demand | Your own on-demand session — cross-promote |

---

## Products to Mention (Subtly)

- **VS Code** — "your editor" / "without leaving your editor"
- **GitHub Copilot** — central to the demo, naturally prominent
- **Copilot CLI** — new feature, highlight it honestly
- **GitHub Actions** — natural CI/CD context
- **GitHub Models** — "experiment with models for free at github.com/marketplace/models"
- **Microsoft Foundry** — "model catalog and deployment platform" when discussing model choices
- **Azure Container Apps** — "serverless containers" in deployment section
- **Azure Kubernetes Service** — "enterprise K8s" in deployment section
- **Microsoft Foundry models** — mention in context of model flexibility: "GPT-4.1, o3-mini, or open-source models from the catalog"

**Tone:** Use these as tools in the story, not as product placements. The audience should feel like "oh, that's a useful tool" not "this is a product pitch."
