---
name: arch-delivery
description: How FestPage code gets from a branch to production — PR checks that gate merges, per-app CI pipelines, image tags committed back to main, ArgoCD deployment, SealedSecrets, Cloudflare in front, and Renovate. Use when changing workflows, Dockerfiles, Helm charts or secrets, preparing a PR, or when a deploy/pipeline fails.
---

# FestPage — Delivery

## Flow

```
branch → PR ──(PR checks must pass)──→ merge to main
  → ci-<app>.yml (only for paths of that app): typecheck + tests → tag <app>-vX.Y.Z → build & push ghcr.io/eduardolivenza/festpage/<app>
  → "Update image tag" job commits helm/<app>/values.yaml image.tag to main ("ci: update … [skip ci]")
    (each attempt starts from the latest main, so concurrent merges never conflict; it never replaces a newer tag with an older one)
  → ArgoCD (homelab repo, ApplicationSet fest-descans) syncs helm/<app> → K3s namespace fest-descans
```

Claude cannot push to main or touch the cluster: work on a branch, push it, give the PR link (`gh` is not installed), and give Edu copy-pasteable `kubectl` commands for verification.

## PR checks (`.github/workflows/pr-checks.yml`): the merge gate

- **Checks**: version pins (`scripts/check-versions.mjs`), `pnpm install --frozen-lockfile`, typecheck, all tests, build web/admin, the **Phone layout** check (`pnpm e2e`: Playwright in the runner's Chrome at 360 px, API mocked; report uploaded as an artifact on failure; see `arch-mobile`), and the api's `./gradlew build` (JDK 25; includes the embedded-PostgreSQL tests).
- **Checks** also runs `helm lint` + `helm template` on every chart in `helm/`.
- **Image (api|web|admin)**: Docker build without push. The api job also starts the production Postgres image with the chart's init script and settings (app user not a superuser), starts the server (it applies the migrations on startup) with a 512m memory cap, calls `/health/readiness`, `/health` (includes the DB), `/api/products` and checks an admin route answers 401 without a token.
- They run on every PR without path filters, so the required checks always report. Intended ruleset on `main` (configured in GitHub settings, not in the repo): PR required, these checks required, branch up to date, GitHub Actions in the bypass list (for the tag-bump commits).
- Never merge with red or pending checks; never "fix" a check by weakening it without saying so.

## Docker images

web/admin: multi-stage (`base` → `deps` → `builder` → `runner`), `node:<pinned>-alpine`, non-root `appuser`, `--mount=type=cache` pnpm store at `/pnpm/store`, Next standalone `server.js`.
api: `eclipse-temurin:<pinned>-jdk-alpine` builder (`./gradlew bootJar`, Gradle cache mount, no tests) → `-jre-alpine` runner with the extracted jar in `/app` (`app.jar` + `lib/`), non-root `appuser`, JVM flags in `CMD` sized for the 512Mi limit (heap 60%, SerialGC). Migrations run inside the app on startup (no initContainer). Probes: startup/liveness `/health/liveness`, readiness `/health/readiness` (Actuator). Measured: ~300Mi RSS, ~9s start on one fast core (on the server the first start took >3 min at a 500m CPU limit: the chart allows 2 CPUs and a 10-minute `startupProbe`).
Cross-stage `COPY --from=` sources must be **absolute**. Test files, `vitest.config.*` and the api's `build/`, `.gradle/`, `src/test` are excluded via `.dockerignore`.

## Runtime config

| Variable | Where it comes from |
|---|---|
| `NEXT_PUBLIC_API_URL`, `NEXT_PUBLIC_TURNSTILE_SITE_KEY` | **build args** in `ci-web.yml`/`ci-admin.yml` (repo variables override defaults) |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | api chart; password from Secret `fest-descans-api` key `password` |
| `JWT_SECRET` (≥ 32 bytes or the api won't start) | api chart, from Secret `fest-descans-api` |
| `TURNSTILE_SECRET_KEY` | optional Secret `fest-descans-api-turnstile` |
| `MAIL_WORKER_URL` | `helm/api/values.yaml` `mailWorker.url` (`https://mailer.festdescans.com`) |
| `MAIL_WORKER_TOKEN` | optional Secret `fest-descans-api-mail-worker` (`templates/sealed-mail-worker.yaml`); without it contact messages are not emailed |
| `WEB_URL`, `ADMIN_URL` (CORS) | `helm/api/values.yaml` `cors.*` |
| `MEDIA_DIR` (`/data/media`), `MEDIA_PUBLIC_URL` | api chart; `values.yaml` `media.publicUrl` (`https://api.festdescans.com/media`) |

Product pictures live on the PVC `fest-descans-api-media` (`templates/media-pvc.yaml`, local-path, `helm.sh/resource-policy: keep`), mounted at `/data/media` (pod `fsGroup: 1001` = the image's `appuser`). They are **not** in the `pg_dump`: back them up with `kubectl exec -n fest-descans deploy/fest-descans-api -- tar -C /data/media -cf - . > ~/fest-descans-media-$(date +%F).tar` (restore: same with `tar -xf -` and `kubectl exec -i … < file`).

## Rollout strategy

Probes are deliberately tolerant (2026-12-01: during a deploy the node swapped, I/O wait 97 %, the api took 412 s to start and 1 s probe timeouts made liveness restart healthy pods): `timeoutSeconds` 10 (liveness 15), web/admin have a 5-minute `startupProbe`, liveness restarts only after ~5 minutes without an answer, the api's startup budget is 15 minutes. Don't tighten them while the server is on the HDD.

web, admin and api use `strategy: Recreate` (old pod stopped before the new one starts): rolling updates of all three apps at once (CI releases them within a minute) needed ~500–700 MB extra RAM and froze the 3.2 GB HDD server in swap (the api's second JVM was the biggest part, 2026-12-01). Cost: a few seconds of downtime for web/admin and a few minutes without api (products don't load) per deploy. Switching an existing Deployment to Recreate needs a one-time `kubectl patch` removing `spec.strategy.rollingUpdate`, or ArgoCD fails with `ComparisonError … rollingUpdate: Forbidden`. Real fix: SSD + RAM (homelab skill `homelab-context`).

## Secrets

Only **SealedSecrets** are committed, in `helm/api/templates/sealed-*.yaml` (`fest-descans-api`, `ghcr-credentials` used by all three apps, `fest-descans-api-turnstile`, `fest-descans-api-mail-worker` (token for the mail Worker, optional)). Never ask Edu to paste a plaintext secret into the chat; give Edu the one-line `kubectl create secret … --dry-run=client -o yaml | kubeseal -o yaml` command (no trailing spaces after `\`, leading space to keep it out of bash history) and commit the sealed output Edu pastes back. `ghcr-credentials` uses a classic PAT with only `read:packages` and expires: an `ErrImagePull … 403` means it must be rotated. Details: homelab skill `homelab-secrets`.

## Edge (Cloudflare)

Tunnel routes in the homelab repo (`components/cloudflared/values.yaml`): `festdescans.com`→web:3000, `admin.`→admin:3002, `api.`→api:3001. Cloudflare provides TLS (Always HTTPS, min TLS 1.2, HSTS), Web Analytics and Turnstile. Traefik is disabled and the charts have no Ingress: cloudflared talks to the Services directly. A new hostname is a tunnel route in homelab, not an Ingress.

## Mail Worker (`apps/mail-worker`)

A Cloudflare Worker, **not** in the cluster (ArgoCD doesn't deploy it). `deploy-mail-worker.yml` runs `wrangler deploy` on pushes to main touching `apps/mail-worker/**` (and `workflow_dispatch`), with repo secrets `CLOUDFLARE_API_TOKEN` ("Edit Cloudflare Workers" template, scoped to the account + festdescans.com zone) and `CLOUDFLARE_ACCOUNT_ID`; by hand: `pnpm --filter @festpage/mail-worker run deploy`. No version tag or image: the deploy is the Worker. Hostname `mailer.festdescans.com` (custom domain, DNS record created by wrangler). Its `API_TOKEN` secret (`wrangler secret put API_TOKEN`) must equal the api's `MAIL_WORKER_TOKEN`. Setup and rotation: `apps/mail-worker/README.md`.

## Renovate

`renovate.json`: npm, Maven and Gradle-wrapper updates wait 3 days (pnpm 12 rejects packages < 1 day old); security PRs (`vulnerabilityAlerts`) wait 1 day, because Renovate's default skips the wait for them and their CI would fail the install. Spring Boot's plugin and BOM share one catalog version. `eclipse-temurin` images stay on Java 25 (LTS); the embedded test PostgreSQL never gets a major (it follows production). **Majors need approval on the Dependency Dashboard**. Merge Renovate PRs one at a time; with "branch up to date" required, Renovate rebases the next one.

## After a deploy

```bash
kubectl -n fest-descans get pods -o custom-columns=NAME:.metadata.name,IMAGE:.spec.containers[0].image,STATUS:.status.phase
kubectl -n fest-descans logs deploy/fest-descans-api | grep -i flyway   # "... No migration necessary." or "Successfully applied N migrations"
```
`/health/liveness` and `/health/readiness` do not touch the DB (`/health` does), so also check a real endpoint (`curl -s https://api.festdescans.com/api/products | head -c 200`) and the admin login.
