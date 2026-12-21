# Musomi Manager - Comprehensive Current State Audit

**Audit date:** 2026-12-21
**Repository:** `jeiso-n/musomi-manager`
**Audited branch:** `feature/teacher-offline-mark-entry`
**Baseline audit commit:** `6f3a003 feat(desktop): add Musomi branding and Windows app icon` (follow-up commits are recorded in section 2A and GitHub history).
**Initial audit scope:** Read-only repository, build and test assessment. No application source files were modified during that audit; subsequent implementation changes are documented in section 2A.

## 1. Project overview

Musomi Manager is a Java 21 school learning-record system with a Spring Boot REST/backend, a Thymeleaf student web portal, and a JavaFX desktop client for administrators and teachers. The implementation also contains PostgreSQL/Flyway persistence, JWT authentication, role-based endpoints, assessments, marks, PDF reports, and Excel import support.

The repository is substantially developed, but it is not yet a production release. The current verified limitations are:

- Docker is unavailable on the connected Windows computer, so PostgreSQL/Testcontainers integration verification remains blocked.
- The desktop application compiles and its latest clean verification passes 62 tests. The whole-class roster and teacher assignment scope workflows have now been implemented, but their live API/database behavior is not yet verified.
- There is no attendance implementation.
- Legacy `AssessmentStore`/`AssessmentRepository` seed and local JSON code remains in the repository but is not referenced by the live assessment/mark controllers; decide separately whether to archive or remove it.
- The desktop is currently configured for `http://localhost:8080/api/v1`, and no production backend deployment is present in the repository.
- Offline is not a supported application mode; the legacy assessment JSON persistence is not a synchronizing offline workflow.

## 2. Executive summary

| Area | Current state | Confidence |
|---|---|---|
| Backend compile/unit/service tests | Today's targeted service tests: 15/15 pass; full backend clean verify and Docker-backed integration suite remain blocked by unavailable Docker | High for targeted tests; integration unverified |
| Desktop compile/unit tests | Latest clean verify: 62 tests pass, 0 failures/errors/skipped | High |
| Backend REST API | Broad endpoint coverage for admin, teacher, student/portal and reports | High |
| Authentication | JWT desktop/API and form student login implemented | Medium; end-to-end integration not executed |
| Student management | Implemented in backend and desktop | Medium |
| Assessments and marks | Backend and desktop workflows implemented | Medium |
| Reports/PDF | Implemented end-to-end with unit coverage | Medium |
| Student web portal | Implemented across dashboard, marks, results, reports and profile | Medium |
| Attendance | Not implemented | High |
| Windows distribution | Portable app-image script and historical app image existed, but clean verification removed `desktop/target` and no packaged `.exe` or `.zip` remains now | High |

**Overall estimated implementation completion: 70-80%.**

This estimate reflects a large implemented codebase rather than release readiness. The remaining blockers are end-to-end database verification, missing attendance, offline/synchronisation uncertainty, production infrastructure, HTTPS/deployment, and final packaged-client QA.

## 2A. Follow-up development update — 2026-12-21

This section supersedes the earlier baseline statements below wherever they describe the whole-class roster, teacher stream assignment UI, student active-state verification, test counts, or current Git history.

### Completed in this session

- Added `GET /api/v1/teacher/classes/{classId}/students` for teachers with an explicit whole-class assignment. The service checks the authenticated school/teacher assignment, and the query returns only active students scoped by school and class.
- Added whole-class authorization coverage: `TeacherAssignmentServiceTest` now has 12 passing tests, including whole-class access, stream-only denial, different-class denial, and incomplete identity denial.
- Updated the desktop Class Roster controller to use normal error handling now that the whole-class endpoint exists.
- Added class-scope selection to the admin Teacher Assignments screen. Administrators can assign a teacher to the whole class or an active stream; current assignments now display the selected scope. The scope must be selected explicitly, preventing an accidental default whole-class assignment.
- Added a JavaFX FXML contract test for the new stream selector and scope column.
- Added `StudentServiceTest` coverage for changing status to ACTIVE/INACTIVE and deactivating a student. These are service-level tests, not live database integration tests.

### Latest verification in this session

- Backend targeted service tests: 15 passed, 0 failures, 0 errors (12 teacher-assignment tests and 3 student status tests).
- Desktop `mvnw.cmd clean verify -B`: BUILD SUCCESS; 62 passed, 0 failures, 0 errors, 0 skipped.
- Docker remains unavailable on the connected Windows computer. PostgreSQL/Testcontainers integration tests and a full backend `clean verify` remain blocked and have not been re-run in this session.
- The earlier 158/163 backend result is historical audit evidence only; it is not the result of today's targeted verification.

### Current Git position

Development is continuing on `feature/teacher-offline-mark-entry`, tracking `origin/feature/teacher-offline-mark-entry`. Five implementation/documentation commits have been pushed during this session before this report refresh; the report refresh and FXML contract test are being included in the next milestone commit.

## 3. Current architecture

### Components

| Component | Responsibility |
|---|---|
| `backend/` | Spring Boot REST API, security, JPA repositories, Flyway migrations, PDF/Excel services, and student Thymeleaf portal |
| `desktop/` | JavaFX 21 client for admins and teachers |
| PostgreSQL | Runtime persistence; local development via Docker Compose |
| `desktop/src/main/resources/fxml/` | JavaFX navigation and screens |
| `backend/src/main/resources/templates/` | Responsive student web pages |
| `docs/`, `README.md` | Requirements, release process and historical audits |
| `.github/workflows/ci.yml` | Backend/desktop Maven build on GitHub Actions |

### Communication

The desktop uses `java.net.http.HttpClient` in `desktop/src/main/java/com/musomi/desktop/api/ApiClient.java`, Jackson JSON, bearer JWT headers, and the API envelope `ApiResponse<T>`. The base URL is from `config.properties` or `-Dmusomi.api.baseUrl`.

The backend exposes `/api/v1/**` REST endpoints and `/student/**` form-login pages. Desktop sessions store the token and expiry only in memory in `Session.java`; they are not persisted across application restarts.

Flyway creates the PostgreSQL schema. JPA entities mirror the schema with `ddl-auto=validate`.

## 4. Technology stack and versions

| Technology | Current version/evidence |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.1 |
| Spring Security | Managed by Spring Boot 4.1.1 |
| Spring Data JPA | Managed by Spring Boot |
| Spring Validation | Managed by Spring Boot |
| Thymeleaf | Managed by Spring Boot |
| PostgreSQL | 16 in CI/Docker configuration |
| Flyway | Spring Boot starter plus `flyway-database-postgresql` |
| JJWT | 0.12.6 |
| Apache POI | 5.2.5 |
| OpenPDF | 2.0.2 |
| JavaFX | 21.0.2 |
| MaterialFX | 11.17.0 |
| Jackson | 2.17.0 |
| Logback | 1.5.6 |
| JUnit Jupiter | 5.10.2 |
| Mockito | 5.12.0 |
| Maven | Backend wrapper 3.9.11; desktop wrapper 3.9.11 |
| GitHub Actions | Ubuntu runner, PostgreSQL 16 service |

The desktop POM compiles with `maven.compiler.release=21`. The backend POM sets `<java.version>21</java.version>`.

## 5. Project structure

Key source areas:

- Backend: `backend/src/main/java/com/musomi/manager/`
- Backend resources: `backend/src/main/resources/`
- Migrations: `backend/src/main/resources/db/migration/`
- Development seed: `backend/src/main/resources/db/dev-seed/`
- Student templates: `backend/src/main/resources/templates/student/`
- Desktop: `desktop/src/main/java/com/musomi/desktop/`
- FXML: `desktop/src/main/resources/fxml/`
- Desktop tests: `desktop/src/test/java/com/musomi/desktop/`
- Backend tests: `backend/src/test/java/com/musomi/manager/`
- Packaging: `desktop/package-windows.ps1`
- CI: `.github/workflows/ci.yml`

Main backend packages:

- `controller.api` and `controller.web`
- `service`
- `repository`
- `entity`
- `dto.request` / `dto.response`
- `mapper`
- `security`
- `exception`

Main desktop packages:

- `api`
- `service`
- `controller`
- `model`
- `config`
- `util`

## 6. Feature implementation matrix

Classification values:

1. Fully implemented and verified
2. Implemented but partially functional
3. UI implemented, backend incomplete
4. Backend implemented, UI incomplete
5. Placeholder/mock
6. Not implemented
7. Implemented but broken

| Feature | Classification | Evidence | Current assessment |
|---|---|---|---|
| Authentication/login | 2 | `AuthService`, `AuthApiController`, `JwtTokenProvider`, `JwtAuthenticationFilter`, `LoginController`, `AuthServiceTest` | API/password/JWT path is implemented and unit-tested; Docker-backed integration was not executed. Student form login also uses admission number as provisioned username. |
| Administrator dashboard | 2 | `DashboardController`, `/api/v1/admin/*` controllers | Desktop loads live API summary counts, but this was not end-to-end verified. |
| Teacher dashboard | 2 | `DashboardController`, `TeacherClassService`, `/teacher/classes`, `/teacher/assessments` | Live role-specific data loading exists; not end-to-end verified. |
| Student management | 2 | `AdminStudentApiController`, `StudentService`, `StudentsController`, `AddStudentController`, `EditStudentController`, `StudentServiceTest` | CRUD, import, provisioning and reset password exist. ACTIVE/INACTIVE status and deactivation flags now have service-level regression coverage; live database integration remains unverified. |
| Teacher management | 2 | `AdminUserApiController`, `UserService`, `UsersController`, `EditUserController` | CRUD, role assignment and password reset exist. Student/teacher account separation is school-scoped. |
| Class management | 2 | `AdminClassApiController`, `ClassService`, `ClassesController`, `AddClassController`, `EditClassController`, `TeacherClassApiController` | Implemented through backend and desktop. Whole-class and stream-specific teacher roster routes are now present; live database integration remains unverified. |
| Subject management | 2 | `AdminSubjectApiController`, `SubjectService`, `SubjectsController`, topic endpoints | Desktop and API CRUD exist for subjects/topics. |
| Enrollment and assignment | 2 | `Student` current class/stream fields; `AdminAssignmentApiController`; `TeacherAssignmentController`; `TeacherAssignmentService`; `AdminStreamApiController` | Backend assignments exist. Admin desktop now supports whole-class or active-stream assignment selection and displays the assigned scope. Live API/database workflow still requires integration verification. |
| Attendance management | 6 | No attendance entity, migration, controller, service, repository or FXML references found | Not implemented. |
| Marks/examination management | 2 | `TeacherAssessmentApiController`, `AssessmentService`, `TeacherMarkApiController`, `ScoreService`, `AssessmentsController`, `MarkEntryController` | Draft/published assessments and batch mark entry are implemented. Desktop mark entry and assessment workflows call the backend, but full database integration was not executed. |
| Reports/analytics | 2 | `ReportApiController`, `ReportService`, `PdfService`, `ReportPreviewController`, `ReportServiceTest` | Individual reports, class summaries and PDF download are implemented. Analytics are limited to reports/performance; no advanced analytics dashboard. |
| Settings/school configuration | 2 | `AdminSettingsApiController`, `SchoolSettingsService`, `SettingsController`, `SchoolSettingsResponse` | School, academic year, term and grading settings are implemented. Desktop tests cover load/save guards and year/term consistency. |
| Student web portal | 2 | `StudentDashboardWebController`, `StudentMarksWebController`, `StudentResultsWebController`, `StudentReportsWebController`, `StudentProfileWebController`, templates | Dashboard, marks, results, reports and profile exist. Login and integration rely on test execution not performed here. |
| Database persistence | 2 | JPA entities/repositories, 26 migration files, Flyway | Schema and persistence implementation is broad, but Docker-backed migration tests did not run. |
| API integration | 2 | `ApiClient`, backend controllers | Desktop call paths exist and desktop unit tests pass, but no live backend/database verification was completed. |
| Desktop application | 2 | JavaFX screens/controllers, 62 passing tests | Compiles and launches through JavaFX architecture. The teacher roster and admin assignment scope workflows have been updated; legacy unused assessment seed/local-storage classes remain in the repository and require a deliberate cleanup decision. |

## 7. Backend assessment

### REST API

The backend has 30 controller classes with endpoints for authentication, admin resources, teacher assessments/classes/comments/marks, reports and student web pages.

Major endpoint groups:

- `/api/v1/auth/*`
- `/api/v1/admin/academic-years`
- `/api/v1/admin/terms`
- `/api/v1/admin/class-levels`
- `/api/v1/admin/classes`
- `/api/v1/admin/streams`
- `/api/v1/admin/subjects`
- `/api/v1/admin/topics`
- `/api/v1/admin/users`
- `/api/v1/admin/students`
- `/api/v1/admin/students/import`
- `/api/v1/admin/assignments`
- `/api/v1/admin/settings`
- `/api/v1/admin/audit`
- `/api/v1/admin/login-history`
- `/api/v1/admin/report-requests`
- `/api/v1/teacher/classes`
- `/api/v1/teacher/assessments`
- `/api/v1/teacher/assessments/{id}/grid`
- `/api/v1/teacher/scores/{scoreId}`
- `/api/v1/teacher/assessments/{id}/scores/batch`
- `/api/v1/reports/*`

### Service/repository layer

The service and repository layers are extensive and generally follow a conventional Spring architecture. Services use `@Transactional` and school-scoped `CurrentUser` values. Several domain services audit mutations.

Verified strengths:

- Most mutations use `@PreAuthorize` or controller-level role checks.
- School ID and user ID are extracted from JWT claims/session details.
- Passwords use BCrypt.
- User sessions are persisted and JWTs are checked against session records.
- Missing and validation exceptions use a global envelope.
- Assessments, scores and reports have dedicated history/audit data.

Potential/verified backend weaknesses:

- `JwtAuthenticationFilter` requires each JWT to have an associated `UserSession` row. Revocation works, but sessions may accumulate because no cleanup endpoint/job is shown.
- `CustomUserDetailsService` and form login are different from desktop/API login but align with provisioned student usernames.
- `SchoolSettingsService`, `CommentService` and other services contain TODO comments where dedicated validation/not-found codes are desired.
- Generic exception handling hides details and logs a generic internal error, which is suitable to end users but must be paired with operational log correlation.
- The security chain permits `/api/v1/**` only if authenticated, but there are also method-level role checks.
- No API versioning beyond the `/api/v1` path; no CORS configuration or explicit security headers are visible.
- Audit, login history and report storage need retention/deletion policy.
- The report-storage directory is external and requires persistent-volume/backups.
- No attendance transaction model exists.

### Transaction and consistency issues

- Student import confirmation and account provisioning are service operations with explicit transaction boundaries.
- Soft-delete behavior exists for users/students/subjects/topics.
- Assessment publishing, mark save and report generation need database integration verification for all authorization and score edge cases.
- `StudentService.updateStudent` and `StudentRepository` were reported by a previous desktop audit as potentially not updating `isActive`; current source should be directly regression-tested before deactivation is considered complete.

## 8. Desktop application assessment

The JavaFX application compiles 122 source classes and 11 test source classes. The package JAR is built successfully by desktop `clean verify`.

### Navigation

`DesktopApplication` creates a 1280x720 minimum-window app and loads `/fxml/login.fxml`. `MainLayoutController` separates ADMIN and TEACHER navigation. It supports:

- Dashboard
- Admin users
- Admin classes
- Admin subjects
- Admin topics
- Admin students
- Admin settings
- Admin audit log
- Admin teacher assignments
- Admin reports
- Teacher mark entry
- Teacher my classes
- Teacher assessments
- Teacher reports
- Account/profile actions

### API/session behavior

- `AuthService` obtains JWT and establishes `Session`.
- `ApiClient` attaches `Authorization: Bearer <token>`, times out connection attempts after 10 seconds, clears sessions on 401 and routes unauthorized responses to login.
- Session is memory-only and expires with JWT expiry.
- No refresh token or remembered-login implementation exists.
- Network failures are surfaced generically.

### Loading/error/empty states

Several controllers implement loading placeholders and empty states. `ClassRosterController` now calls the whole-class roster endpoint and routes failures through its normal error state. `ReportPreviewController`, `SettingsController`, `AssessmentsController`, `MarkEntryController` and list controllers use TaskRunner background work.

### Confirmed desktop limitations

- `AssessmentStore.java` contains `ASSESSMENTS`, `CLASS_ROSTERS`, `MOCK_STUDENTS`, static seed marks and local JSON persistence. Repository search found no references from the live assessment/mark controllers; treat this as legacy orphaned code pending a separate removal/archival decision.
- `AssessmentRepository` can store data at `~/.musomi/assessments.json`, but is currently only called by the legacy `AssessmentStore` and its tests.
- `MarkEntryController` uses live `/teacher/assessments` and mark-grid/batch endpoints.
- `AssessmentsController` uses live teacher assessment endpoints for create/edit/publish, but `getMyClasses`, `getSubjects`, `getTerms` and topics use admin endpoints permitted for teachers.
- `TeacherMarkAp.java` is an empty placeholder class; mark communication is instead implemented directly in `MarkEntryController` and `ApiClient`.
- `GenerateReportController.java` is empty.
- `AssessmentStore.java` and `AssessmentRepository.java` are not referenced by the live assessment/mark controllers; they are legacy, self-contained local seed/persistence code with their own tests. Their removal or archival should be a separate reviewed cleanup, not an assumption that they currently drive the live workflow.
- `TeacherAssignmentController` now loads active streams for the selected class and sends the selected `streamId`; choosing “Whole class” intentionally sends `null`.
- `ClassRosterController` calls the whole-class route for null stream IDs; the backend now implements that route with explicit whole-class assignment authorization.
- Desktop minimum size 1280x720 may not provide a responsive experience on lower-resolution or scaled Windows displays.
- Mock mode is available via JVM properties and `MockData`, but is not the normal production path.

## 9. Database assessment

### PostgreSQL schema

Migrations cover:

1. schools
2. users
3. academic years
4. terms
5. class levels
6. classes
7. streams
8. user sessions
9. login history
10. students
11. guardians
12. subjects
13. class subjects
14. topics
15. teacher assignments
16. assessments
17. assessment topics
18. scores
19. score history
20. comments
21. report requests
22. generated reports
23. audit log
24. school settings
25. import jobs
V100. topic active flag
V101. report performance snapshots
Development seed V099 and repeatable seed migration

The migration set is consistent with JPA `validate` mode. Key constraints include school/admission uniqueness, unique school usernames, foreign keys, assessment status/type constraints, score range constraints and score uniqueness by assessment/student.

Potential schema weaknesses:

- No attendance tables.
- No explicit backup/restore automation in repository; only operational documentation.
- Generated reports and report subjects support report snapshots, but retention policy is undefined.
- Login history stores IP/user agent fields. Data retention and privacy policy should be defined.
- Audit log and login history growth is unbounded unless cleanup is introduced.
- `ignore-migration-patterns=*:missing` in production weakens strict migration history but is documented for existing dev databases that contain V099.
- PDF storage is local filesystem and not object storage/database-backed.

### Docker

`docker-compose.yml` provides PostgreSQL 16 for local development. It does not provide the backend service or a production deployment topology.

## 10. Security assessment

### Verified controls

- BCrypt password encoding.
- JWT signatures with configurable secret.
- Server-side session row/hash with revocation.
- 8-character minimum password change.
- Account lockout after five failed attempts for 15 minutes.
- Method-level role checks.
- School scoping in login and service operations.
- Student web role restriction to `STUDENT`.
- API 401/403 JSON handling.
- CSRF ignored for stateless `/api/**`, while form login remains session-based.

### Credentials/secrets

Actual credentials are not reproduced in this report. The repository contains development credentials and a default development JWT fallback. These are correctly documented as local-only and production values are environment-driven.

### Security risks

- The production profile requires environment secrets but no startup health/dependency check for HTTPS or secret strength is evident beyond mandatory presence.
- The desktop stores bearer JWT and user data only in memory. No on-disk token persistence was found.
- No desktop certificate-pinning or TLS configuration exists; HTTPS trust relies on the JVM trust store.
- Desktop API base URL is compile-time configuration plus JVM override. It can be set to HTTP.
- No rate limiting, CAPTCHA, distributed lockout or brute-force protection beyond per-user database fields is visible.
- No global CORS policy was found.
- No SQL injection paths were identified in inspected JPA/repository code.
- No backup encryption, key rotation or secret-management integration is implemented.
- Multi-school isolation depends on JWT `schoolId`, repository query scopes and service checks. This appears designed, but integration tests would need to prove cross-school denial.

## 11. Test and build results

### Executed now

| Check | Result |
|---|---|
| Backend `mvnw.cmd clean verify -B` | Not run in this follow-up session because Docker was unavailable; previous audit's 158/163 result is historical only |
| Backend targeted `StudentServiceTest` + `TeacherAssignmentServiceTest` | 15 pass, 0 failures, 0 errors, 0 skipped |
| Backend Docker/Testcontainers tests | Still blocked because Docker daemon is unavailable; no new application assertion failures observed in today's targeted tests |
| Desktop `mvnw.cmd clean verify -B` (latest run) | **BUILD SUCCESS** |
| Desktop tests (latest run) | 62 pass, 0 failures, 0 errors, 0 skipped |
| Desktop compilation | 122 main classes and 12 test classes compiled |
| Desktop warning | Deprecated API usage in `ReportPreviewController`; JDK dynamic agent-loading warning from Mockito |
| Backend warning | Testcontainers/JUnit Docker environment messages |

The five backend Testcontainers-dependent errors were:

- `MusomiManagerApplicationTests`
- `ProductionMigrationIsolationTest`
- `AssessmentIntegrationTest`
- `AuthIntegrationTest`
- `StudentIntegrationTest`

All service/controller/security tests that could run passed, including `JwtTokenProviderTest`, `AdminUserApiControllerTest`, report, assessment, student, auth and settings-related unit/service tests.

### Not executed

- Live PostgreSQL integration against a running Docker daemon
- Live desktop-to-backend end-to-end login
- Packaged `.exe` runtime test
- Production HTTPS/API test
- Windows installer test
- Actual PDF download from a running backend
- Real Excel import confirmation against PostgreSQL
- Cross-school authorization tests

### Historical build evidence

The repository contained historical test reports and historical packaged artifacts before the audit's clean builds. Those results are not a substitute for current execution. The `clean verify` operations removed `desktop/target` and `backend/target`; no packaged `.exe` or `.zip` remains in the workspace now.

## 12. GitHub status

- Current branch: `feature/teacher-offline-mark-entry`
- Tracking: `origin/feature/teacher-offline-mark-entry`
- Working tree: clean at audit time
- Latest commit: `6f3a003 feat(desktop): add Musomi branding and Windows app icon`
- Latest commit date: 2026-11-10 16:32:46 +0300
- Feature branch/upstream: same commit; no local/remote divergence
- Main local branch: `39436e0`
- `origin/main`: `39436e0`
- Local feature branch: one commit ahead of local `main`
- Remote branches listed include main and feature/preview branches
- Git remote: `https://github.com/jeiso-n/musomi-manager.git`
- No uncommitted or untracked application files existed at audit time

GitHub Actions workflow exists for pushes and pull requests to `main`; it runs backend and desktop `clean verify` against PostgreSQL 16. It should still be considered unverified against a live GitHub runner in this audit.

## 13. Packaging and deployment status

`desktop/package-windows.ps1` creates an app-image named `MusomiManager` with a bundled Java runtime using JDK 21 and `jpackage`, then ZIPs it as `MusomiManager-1.0.0-Windows-x64.zip`.

Verified:

- The script is present and internally validates JDK 21 and `jpackage`.
- `--module-path` includes JavaFX and required modules.
- The script has an `ApiBaseUrl` parameter and JVM override support.
- The desktop POM builds a normal JAR successfully.
- Historical `desktop/target/release-image/MusomiManager/MusomiManager.exe` and ZIP existed before this audit's clean build.

Not verified or not present:

- No Windows executable or ZIP currently remains after clean verification.
- The script was not executed now.
- Bundled Java runtime packaging was not retested.
- Installation-independent behavior was not tested on a clean Windows school PC.
- No MSI, signed executable, updater or anti-malware signing process exists.
- No production backend URL or deployment pipeline exists in the repository.
- Default `config.properties` still points to `http://localhost:8080/api/v1`.
- HTTPS, production domain, reverse proxy and PostgreSQL hosting are not defined.
- Authentication uses a normal network API and cannot work without backend availability.
- No offline marks database/sync service exists. Local assessment JSON is not a complete offline mode.

Required infrastructure:

- Production PostgreSQL
- Spring Boot backend host
- Persistent report storage
- HTTPS/domain and TLS certificates
- Secure environment variables
- Database backup/restore
- Packaged desktop built with the real API URL
- Monitoring/log access

## 14. Known bugs and outstanding issues

### Verified problems

| Severity | Issue | Affected module | Evidence | Prerequisites/dependency | Recommended resolution |
|---|---|---|---|---|---|
| High | Docker unavailable in audit environment prevents 5 backend integration tests and migration verification | Backend/tests | Clean Maven run: 5 Docker/Testcontainers errors | Docker Desktop or a configured PostgreSQL/Testcontainers environment | Run integration suite on Docker-capable CI/host and fail CI only on real test failures |
| Resolved in this session | Whole-class teacher roster unavailable | Desktop/backend | Added `GET /teacher/classes/{classId}/students`; whole-class assignment authorization and school-scoped active-student query are covered by service tests | Live PostgreSQL integration remains pending | Run the route against Docker-backed PostgreSQL and verify positive/negative teacher access |
| Low | Unused legacy desktop assessment seed/local persistence code remains | Desktop | `AssessmentStore` static mock rosters/marks; `AssessmentRepository` stores `~/.musomi/assessments.json`; neither is referenced by live assessment/mark controllers | Confirm no external reflection or extension depends on these classes | Archive or remove the orphaned classes and their isolated tests in a separate reviewed cleanup |
| High | No attendance feature | Full product | No entity/migration/controller/desktop FXML | School policy/attendance UX | Add schema/API/desktop scope only after completing marks stability |
| Partially verified | Student deactivation/active-state behavior | Backend | New `StudentServiceTest` verifies ACTIVE/INACTIVE transitions and deactivation update both status and `isActive` | Live database integration | Keep the service regression tests and verify persistence through PostgreSQL integration tests |
| Resolved in this session | Stream assignment UI sends no stream | Desktop/backend | Admin UI now fetches `/admin/streams?classId=...`, offers whole-class and active-stream options, and sends the selected stream ID | Desktop clean verification passed; live API test pending | Verify with a running backend and a class containing multiple active streams |
| Medium | Local development API URL | Desktop packaging | `config.properties` is localhost | Production build/process | Build with real HTTPS API URL; add environment/config override validation |
| Medium | No release package currently present | Desktop | Clean build removed `target` | JDK 21 packaging script, real backend URL | Rebuild and perform clean-Windows install/runtime validation |
| Medium | Mock mode can run with no server | Desktop | `ApiClient` delegates to `MockData` when `musomi.mock=true` | Prevent release packaging with mock mode | Remove mock mode from production build or enforce explicit development-only status |
| Medium | Local PDF storage without automated backup | Backend/infrastructure | `musomi.reports.storage-dir`, production `REPORT_STORAGE_DIR` | Persistent volume, backup system | Provision persistent storage and backups; document restore procedure |
| Medium | JWT/session cleanup retention undefined | Backend/database | `UserSessionRepository`, login history, audit log | Retention policy/jobs | Add scheduled cleanup and retention configuration |
| Low | Deprecated desktop API usage warning | Desktop | `ReportPreviewController` build warning | JDK/JavaFX update | Replace deprecated JavaFX API |
| Low | Empty placeholder desktop classes | Desktop | `TeacherMarkAp.java`, `GenerateReportController.java` | Cleanup/replacement | Remove or implement placeholders; remove dead code |

### Suspected problems (not yet verified)

| Severity | Issue | Rationale |
|---|---|---|
| High | Cross-school API isolation can regress without integration coverage | Services use JWT school ID, but only live Testcontainers validation can prove all endpoints |
| Medium | Report/storage concurrency or orphaned report handling | PDF and database report generation may need concurrency and partial-failure testing |
| Medium | Desktop UX is not fully responsive below 1280x720 | Minimum window size may exclude small or scaled displays |
| Medium | Session/logout edge cases after server restart | JWT secret stability and session persistence depend on production configuration |
| Medium | PostgreSQL migration reuse from dev databases | Production ignores missing dev migrations, potentially hiding migration drift |

## 15. Technical debt

1. Legacy local assessment store and mock roster coexist with live backend assessment/mark APIs.
2. `TeacherMarkAp.java` and `GenerateReportController.java` are empty placeholders.
3. The current report is historically staged and has been stale compared with source; this new report supersedes it as of audit date.
4. Mock mode is broad and can bypass the API.
5. Desktop API models and controllers are duplicated/partially inconsistent (records, legacy classes, direct ApiClient calls).
6. Testcontainers integration suite is strong in source but unavailable locally.
7. Packaging script performs a clean verify, deleting prior target artifacts before rebuilding; no signed installer or distribution pipeline exists.
8. Report storage is filesystem-backed rather than backed by managed object storage.
9. No database cleanup policy for login history, audit log or expired user sessions.
10. No explicit API contract test suite outside integration tests.
11. Some TODO comments remain for dedicated error codes.

## 16. Prioritized development roadmap

### Phase 1: Critical bugs and stability

**Tasks**

- Restore Docker/Testcontainers and run the five integration classes.
- Run Docker-backed integration tests for the new whole-class roster endpoint and student status transitions.
- Confirm the live assessment/mark workflows are server-authoritative; separately decide whether to archive/remove the unused legacy `AssessmentStore` and local JSON persistence classes.
- Add end-to-end tests for student deactivation persistence and password provisioning.

**Acceptance criteria**

- Backend `clean verify` passes on Docker-capable runner.
- Whole-class and stream-specific roster calls both return the correct school-scoped active students.
- No mock seed appears in normal runtime.

### Phase 2: Complete incomplete features

**Tasks**

- Verify stream selection in teacher assignments against a live backend and multi-stream class.
- Complete/deprecate empty desktop classes.
- Decide and implement attendance scope.
- Complete missing loading/empty/error polish across desktop screens.
- Complete or remove guardian UI/API paths if outside V1 scope.

**Acceptance criteria**

- Every navigation item has a live backend-backed implementation or is explicitly removed.
- Attendance is end-to-end implemented only if included in product scope.

### Phase 3: Backend and desktop integration

**Tasks**

- Add cross-school and cross-role integration tests.
- Standardize API calls and response models.
- Verify assessment create/edit/publish/grid/batch-mark flows against PostgreSQL.
- Verify report generation/PDF download and student portal flows.
- Add end-to-end desktop smoke tests where automation is practical.

**Acceptance criteria**

- Authenticated role flows pass on a live PostgreSQL instance.
- Unauthorized cross-school requests return 403/404 consistently.
- Report and mark flows have no missing-record or null-score defects.

### Phase 4: Security and data integrity

**Tasks**

- Use HTTPS and managed secrets in production.
- Define JWT secret rotation and session cleanup.
- Add audit/login retention and backup policy.
- Add database constraints for any missing domain invariants.
- Review report storage permissions and PDF access control.

**Acceptance criteria**

- No default or development credential works in production.
- Password and session operations pass security tests.
- Backups restore database and PDF storage successfully.

### Phase 5: Production infrastructure and deployment

**Tasks**

- Deploy Spring Boot and PostgreSQL behind HTTPS.
- Provision persistent report storage and backups.
- Configure production environment variables.
- Build desktop ZIP with real production API URL.
- Set up monitoring, logs and recovery procedures.

**Acceptance criteria**

- A clean Windows PC with no Java/Maven/Docker opens the packaged app and logs in.
- Backend health, database and PDF storage survive restart.
- Only the intended public endpoint is reachable.

### Phase 6: Final QA and release

**Tasks**

- Run full backend/desktop test suites.
- Install and smoke-test the packaged Windows app.
- Test admin, teacher and student flows.
- Create release evidence, restore drill and rollback plan.
- Sign/package if required by school deployment policy.

**Acceptance criteria**

- Maven builds pass.
- No Critical/High open defects.
- Desktop login, CRUD, marks, reports and student portal work against production.
- Restore drill and backup verification are complete.

**Dependencies:** Phase 1 must establish stable test/build results. Phase 2 depends on stable API behavior. Phase 3 proves integration. Phase 4 establishes security/data controls. Phase 5 requires infrastructure decisions. Phase 6 is the release gate.

## 17. Immediate next recommended task

First restore a Docker/PostgreSQL-capable test environment and run `backend/mvnw.cmd clean verify -B`. This is the highest-value next step because it will verify migrations and the integration suite and turn the current "158 pass/5 Docker errors" result into a definitive backend build status.

## 18. Overall project completion assessment

**Estimated completion: 70-80%.**

The project has a substantial, coherent implementation, broad REST coverage, a functioning desktop architecture and a mature student web portal. The codebase is close to a pilot-quality core operations system, but it is not yet release-ready.

The critical release gates are Docker-backed integration validation, verification of the newly implemented whole-class roster and stream-assignment flows, a deliberate decision on unused legacy assessment seed/local-storage code, production backend infrastructure, real Windows packaged-app testing and a full backup/security/restore review.
