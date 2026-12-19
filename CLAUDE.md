# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Congressline PCS ("Pcs") is a monolithic congress/event registration and invoicing system for a Hungarian conference organizer. It was originally generated with **JHipster 3.9.1** (the generator config `.yo-rc.json` has since been removed; the generator can no longer regenerate this code) but has since been heavily upgraded in place: Spring Boot is now 4.0.1 on Java 21, and the frontend is still the original JHipster 3.x stack — **AngularJS 1.x + Gulp** (no webpack/vite, no TypeScript) — but Bower was removed; vendor frontend libraries are now plain npm dependencies (see "Frontend architecture" below). Do not suggest migrating the frontend tooling (e.g. to webpack) unless asked.

## Commands

There is no Maven wrapper (`mvnw`) — use the system `mvn` (3.2.5+, Java 21).

- **Run the app (dev profile, default):** `mvn` (default goal is `spring-boot:run`) or `mvn spring-boot:run`
- **Compile:** `mvn compile`
- **Full backend build (compiles + checkstyle + tests):** `mvn verify`
- **Unit tests only:** `mvn test`
- **Run a single test class:** `mvn test -Dtest=ClassName`
- **Integration tests (`*IT`, `*IntTest`, failsafe):** `mvn integration-test`
- **Checkstyle only:** `mvn checkstyle:check` (rules: `checkstyle/checkstyle-rules.xml`, suppressions: `checkstyle/checkstyle-suppressions.xml`). Checkstyle runs automatically during `process-resources` with `failOnViolation=true`, severity `warning` — a build fails on any warning-level violation.
- **Build the prod WAR (bundles frontend via frontend-maven-plugin: node/npm install → gulp build):** `mvn package -Pprod`
- **Frontend only, if Node is already set up locally:** `npm install`, then `gulp serve` (dev, with BrowserSync + livereload) or `gulp build` (prod assets into `target/www`). Node version is pinned in `.nvmrc` (24.22.3, matching `package.json`'s `engines.node: "24.x"`).
- **Lint JS:** `gulp eslint` (or `gulp eslint:fix` to autofix) — rules in `.eslintrc.json` (`eslint-plugin-angular`).
- **Local MariaDB for dev:** `docker compose -f src/main/docker/mariadb.yml up` — dev profile connects to `jdbc:mariadb://localhost:3306/pcs` as `root` with no password.
- **Maven profiles:** `dev` (default, active), `prod`, `no-liquibase` (skip Liquibase on startup), `war` (classic WAR packaging), `IDE` (adds annotation processors explicitly for IDE compilation).

**Tests:** `src/test/java` has a backend suite — Mockito unit tests (`*Test`, mostly `service/`, run by `mvn test`) and Spring Boot integration tests (`*IT`, `web/rest/`, annotated with `@IntegrationTest`, which boots MariaDB via Testcontainers; run by `mvn integration-test`/`mvn verify`). Follow the existing tests' structure when adding new ones, and run `mvn test` after any backend change. Checkstyle also applies to test sources.

## Backend architecture (`src/main/java/hu/congressline/pcs`)

Classic JHipster monolith layering:

- `domain/` — JPA entities (Hibernate). `enumeration/` holds entity enums.
- `repository/` — Spring Data JPA repositories, one per entity.
- `service/` — business logic. Not every entity has one: simple CRUD entities are often hit directly from the REST resource via the repository (e.g. `BankAccountResource` calls `BankAccountRepository` directly), while anything with real logic (reports, invoicing, payments, online registration) goes through a `*Service`.
  - `service/dto/` — DTOs for cases where the raw entity isn't exposed. Notable subpackages:
    - `dto/kh/` — request/response DTOs for the **KH Bank** payment gateway integration (signed API, see `Signable`/`SignBase`).
    - `dto/online/` — DTOs for the public-facing online registration API (used by the external online registration frontend, not the admin AngularJS app).
  - `service/pdf/` — PDF generation (OpenPDF) for invoices, confirmations, online registration documents — headers/footers and contexts per document type.
  - `service/quartz/` — Quartz jobs, e.g. `NavStatusJob` (polls NAV — the Hungarian tax authority online invoicing API) and `PendingBankPaymentStatusJob`.
  - `service/util/` — misc service-layer helpers (e.g. `RegistrationUploadHeader`).
- `web/rest/` — `*Resource` REST controllers under `/api/**`, one per entity/feature, plus report resources (e.g. `FinancialReportResource`, `HotelGeneralReportResource`) that return computed report DTOs rather than entities.
  - `web/rest/util/` — REST helpers like `HeaderUtil` (creates the `X-pcs-alert`/`X-pcs-error`/`X-pcs-params` response headers JHipster uses for client-side notifications).
  - `web/rest/vm/` — view models for payment callbacks etc. (e.g. `StripePaymentResultVM`).
- `security/` — session-based auth, remember-me, `AuthoritiesConstants` (`ROLE_ADMIN`/`ROLE_USER`), `SecurityUtils`.
- `config/` — Spring config: `SecurityConfiguration` (CSRF enabled: cookie `CSRF-TOKEN` / header `X-CSRF-TOKEN`, matching the AngularJS `$http` config — any non-GET call made outside the app, e.g. `curl` or a Playwright `fetch`, including the `POST /api/authentication` login, must send the header with the cookie's value or it gets a bare 401; the SPA is served from the same origin via `SpaWebFilter`; CORS and CSP are configurable via `PcsProperties`), `DatabaseConfiguration`, `LiquibaseConfiguration`, `JacksonConfiguration`, async/audit/locale subpackages.
- `aop/logging/` — logging aspect for service/repository method tracing (enabled via `LoggingAspectConfiguration`).

### Payment and external integrations

Three distinct payment/financial integrations coexist — know which one a given code path touches before changing it:
- **Stripe** (`com.stripe:stripe-java`) — see `OnlinePaymentService`, `StripePaymentResultVM`/`StripePaymentStatusVM`.
- **KH Bank** — Hungarian bank card payment gateway, signed requests/results under `service/dto/kh`.
- **NAV online invoicing** (Hungarian tax authority, mandatory e-invoice reporting) — `NavOnlineService`, configured per-environment under `application.nav.*` in `application-*.yml` (test endpoint in dev: `api-test.onlineszamla.nav.gov.hu`).

### Database migrations

Liquibase changelogs live in `src/main/resources/config/liquibase/changelog/`, named `YYYY-MM-DD-description.xml` and wired into `master.xml`. Follow the existing date-prefixed naming convention for new changelogs. The `dev` profile also loads `faker` context data; `prod` does not.

## Frontend architecture (`src/main/webapp`)

AngularJS 1.x app (`pcsApp` module), structured by the standard JHipster 3.x layout:

- `app/entities/<entity-name>/` — one folder per domain entity, each typically containing `*.controller.js`, `*-dialog.controller.js`, `*-delete-dialog.controller.js`, matching `.html` views, `*.service.js` ($resource-based), and `*.state.js` (ui-router states). Follow this file-per-concern convention when adding a new entity screen rather than merging things into one file.
- `app/services/` — cross-entity Angular services (auth, invoice, confirmation, registration helpers, etc.) that don't belong to a single entity folder.
- `app/account/`, `app/admin/` — account management and admin console screens (JHipster defaults: audits, health, logs, metrics, user management).
- `app/blocks/` — Angular config blocks, HTTP interceptors, error handlers wired at app bootstrap.
- `app/components/` — shared UI building blocks (alerts, form helpers, language switcher).
- `app/layouts/` — navbar/header/footer/content shell and the error page.
- `i18n/` — translation JSON per language: `en`, `es`, `hu`, `pt`. Keep new user-facing strings translated across all four when adding UI text.

Vendor frontend libraries (Angular, UI Router, Bootstrap, ui-select, Summernote, etc.) are plain npm dependencies declared directly in the root `package.json` — there is no `bower.json`/`.bowerrc`/`bower_components/` anymore (removed; see `gulp/config.js`'s `vendorPaths`). Since `node_modules/` lives outside `src/main/webapp/` and isn't directly servable, the `copy:vendor` gulp task mirrors just the needed files into `src/main/webapp/content/vendor/`, and `gulp inject` wires both those and every file under `app/**/*.js` into `index.html` — new entity/admin JS files are auto-discovered by that glob and don't need a manual `index.html` edit, but running `gulp inject` (or `gulp serve`/`gulp build`) is what actually adds their `<script>` tags, so that diff in `index.html` is expected and should be committed alongside new frontend files.

Gulp (`gulpfile.js` + `gulp/*.js`) handles dependency injection into `index.html` (`gulp inject`), Angular constant generation (`gulp ngconstant:*`), HTML template caching, and asset revisioning for prod builds — it is the build system, not webpack/vite.
