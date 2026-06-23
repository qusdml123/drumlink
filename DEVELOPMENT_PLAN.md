# DrumLink Development Plan

## 1. Goal

Build DrumLink as a drummer-focused community and matching platform.

The first target is not the full product. The first target is a small verified
vertical slice:

1. Monorepo structure
2. Backend multi-module structure
3. Spring Boot application in `drumlink-api`
4. PostgreSQL Docker Compose setup
5. `GET /api/health`
6. React frontend page that calls `/api/health`
7. Basic README instructions

After this slice is working, continue with Kakao social login, drummer profiles,
posts, search, matching, and deployment.

## Progress Log

### 2026-06-13

Completed:

* Phase 1 repository structure started and backend moved under `backend/`
* Backend Gradle multi-module structure created
* Modules added:
  * `drumlink-api`
  * `drumlink-domain`
  * `drumlink-infra`
  * `drumlink-common`
* `drumlink-api` Spring Boot application added
* `GET /api/health` added
* Minimal security configuration added to allow `/api/health`
* PostgreSQL Docker Compose setup added
* Backend datasource configuration added

Verified:

```bash
cd backend
./gradlew projects
./gradlew clean build
docker compose up -d postgres
./gradlew :drumlink-api:bootRun
curl http://localhost:8080/api/health
```

Observed health response:

```json
{
  "status": "UP"
}
```

Completed:

* Phase 4 frontend bootstrap completed
* Vite React TypeScript app added under `frontend/`
* Vite proxy configured for `/api` to `http://localhost:8080`
* Home screen added with backend health check state
* Frontend dependencies installed
* Frontend production build verified

Verified:

```bash
cd frontend
npm install
npm run build
npm run dev -- --host 0.0.0.0
curl http://localhost:5173/api/health
```

Observed Vite proxy response:

```json
{
  "status": "UP"
}
```

Next phase:

* Phase 5: Common Backend Foundation

Completed:

* Phase 5 common backend foundation completed
* Common API response model added
* Common page response model added
* Common error code and error response model added
* `BusinessException` added
* `BaseTimeEntity` added
* JPA auditing configuration added
* Global exception handler added
* Health API changed to the common `ApiResponse` format
* Frontend health parser updated for the common response format

Verified:

```bash
cd backend
./gradlew clean build

cd ../frontend
npm run build

curl http://localhost:8080/api/health
curl http://localhost:5173/api/health
```

Observed common health response:

```json
{
  "success": true,
  "data": {
    "status": "UP"
  },
  "error": null
}
```

Next phase:

* Phase 6: Domain Model Foundation

Completed:

* Phase 6 domain model foundation completed
* Core domain entities added:
  * `User`
  * `DrummerProfile`
  * `Post`
  * `PerformancePost`
  * `RecruitPost`
  * `Comment`
* Domain enums added:
  * `OAuthProvider`
  * `UserRole`
  * `Genre`
  * `AvailableDay`
  * `PostCategory`
  * `RecruitmentStatus`
* `UserRole` contains only `USER` and `ADMIN`
* `User` changed to Kakao OAuth identity fields instead of password fields
* Domain repository interfaces added
* Spring Data JPA repositories and repository adapters added in `drumlink-infra`
* Explicit JPA entity scan and repository scan configuration added

Verified:

```bash
cd backend
./gradlew clean build
./gradlew :drumlink-api:bootRun
curl http://localhost:8080/api/health
```

Runtime verification:

```text
Found 6 JPA repository interfaces.
```

Next phase:

* Phase 7: Kakao Social Login

### 2026-06-14

Planning update:

* Authentication direction changed from plain OAuth2 session auth to Kakao OAuth2 login with application JWTs.
* JWTs should be delivered through `HttpOnly` cookies.
* Production cookies should use `Secure`; local development can set `JWT_COOKIE_SECURE=false`.
* Real Kakao OAuth and JWT secrets must not be committed to GitHub.
* Public `application.properties` should reference environment variables only.
* Local and server secrets should live in `.env`; `.env.example` should document required keys.
* The first implementation should keep the auth flow simple:
  * User starts at `/oauth2/authorization/kakao`
  * Spring Security handles `/login/oauth2/code/kakao`
  * Backend creates or updates the local `User`
  * Backend issues access and refresh JWT cookies
  * Frontend calls `/api/auth/me` through relative `/api`

Completed:

* `.env` added for local-only values
* `.env.example` added for public configuration documentation
* `.env` and `.env.*` added to `.gitignore`
* Kakao OAuth2 client properties changed to environment-variable based configuration
* JWT cookie properties added to environment-variable based configuration
* Kakao OAuth2 scope now requests only `account_email`; nickname is not required consent

Next phase:

* Continue Phase 7 by verifying Kakao OAuth2 login with real Kakao developer console values.

Completed:

* Drummer profile API implementation started
* Added authenticated profile create, update, and my-profile read endpoints
* Added public profile detail and public profile search endpoints
* Public profile search supports region, genre, and minimum career year filters
* Private profile detail is visible only to the owner or ADMIN
* Local JPA DDL mode changed to environment-driven `SPRING_JPA_HIBERNATE_DDL_AUTO`, defaulting to `update` for MVP development

Next phase:

* Add tests for profile service authorization and duplicate-profile behavior
* Verify profile APIs manually after Kakao login or with a test authenticated principal

## 2. Current Repository State

The repository currently has a single Gradle/Spring Boot project at the root.

Current notable files:

```text
drumlink/
├── AGENTS.md
├── PROJECT_BRIEF.md
├── build.gradle
├── settings.gradle
├── compose.yaml
├── gradlew
├── gradle/
└── src/
```

The target architecture is a monorepo:

```text
drumlink/
├── backend/
├── frontend/
├── nginx/
├── docker-compose.yml
├── AGENTS.md
├── PROJECT_BRIEF.md
├── DEVELOPMENT_PLAN.md
└── README.md
```

## 3. Product Scope

### MVP Features

The MVP includes:

* Kakao social login
* Basic user/admin authorization
* Drummer profile create, update, read, and search
* Performance promotion posts
* Drummer self-PR posts
* Band drummer recruitment posts
* Comments
* Search and filters
* LLM/RAG-assisted drummer matching for recruitment posts
* React frontend calling backend APIs through `/api`
* PostgreSQL through Docker Compose
* Nginx reverse proxy configuration for deployment

### Non-MVP Features

Do not implement these unless explicitly requested:

* Real-time chat
* Notifications
* Payment
* Complex image upload pipeline
* Fully automated AI agent actions
* Production-grade vector search cluster
* Elasticsearch
* Redis
* Kafka
* Kubernetes
* AWS RDS
* AWS Load Balancer
* NAT Gateway
* Admin dashboard
* Mobile app

## 4. Role Policy

For the initial MVP, `UserRole` has only two values:

```text
USER
ADMIN
```

`UserRole` is only for authorization level.

Drummer status is determined by whether the user has a `DrummerProfile`.
Band or recruiter status is determined by whether the user has created a
`RecruitPost`, or later by a dedicated `BandProfile` if that feature is added.

Do not add these values to `UserRole`:

```text
DRUMMER
BAND
GENERAL
```

## 5. Authentication Policy

Kakao OAuth2 is the only login method in the MVP.

The local `User` record is created automatically on the first successful Kakao
login. The user table stores Kakao identity data:

* `provider`
* `providerId`
* `email`
* `nickname`

Do not implement local email/password signup or login in the MVP.
Do not store user passwords for Kakao accounts.

Spring Security OAuth2 endpoints:

```http
GET /oauth2/authorization/kakao
GET /login/oauth2/code/kakao
```

Application-owned auth APIs:

```http
GET /api/auth/me
POST /api/auth/logout
```

## 6. Backend Architecture

The backend should be a Java 21, Spring Boot 3.5.x, Gradle multi-module project.

Target structure:

```text
backend/
├── settings.gradle
├── build.gradle
├── gradlew
├── gradlew.bat
├── gradle/
├── drumlink-api/
├── drumlink-domain/
├── drumlink-infra/
└── drumlink-common/
```

### Module Responsibilities

`drumlink-api`:

* Spring Boot executable application
* Controllers
* Application services
* Request and response DTOs
* Security configuration
* Global exception handler
* API response handling

`drumlink-domain`:

* Entities
* Enums
* Domain methods
* Repository interfaces
* Deterministic matching primitives and fallback scoring logic

`drumlink-infra`:

* Spring Data JPA repositories
* Repository adapter implementations
* Database persistence implementation
* Infrastructure configuration

`drumlink-common`:

* Common exceptions
* Error codes
* Common API response model
* Page response model
* Base time entity
* Shared utilities

### Dependency Direction

Allowed:

```text
drumlink-api
 ├── drumlink-domain
 ├── drumlink-infra
 └── drumlink-common

drumlink-infra
 ├── drumlink-domain
 └── drumlink-common

drumlink-domain
 └── drumlink-common

drumlink-common
 └── no dependency
```

Avoid:

```text
drumlink-domain -> drumlink-api
drumlink-domain -> drumlink-infra
drumlink-common -> drumlink-domain
drumlink-infra -> drumlink-api
```

## 7. API Direction

All backend APIs must start with `/api`.

OAuth2 authorization and callback endpoints are Spring Security endpoints and
are the exception to this API path rule.

Initial APIs:

```http
GET /api/health
```

MVP APIs:

```http
GET /oauth2/authorization/kakao
GET /login/oauth2/code/kakao
GET /api/auth/me
POST /api/auth/logout

POST /api/profiles/me
PUT /api/profiles/me
GET /api/profiles/me
GET /api/profiles/{profileId}
GET /api/profiles/search

POST /api/posts
GET /api/posts
GET /api/posts/{postId}
PUT /api/posts/{postId}
DELETE /api/posts/{postId}

GET /api/recruits/{recruitPostId}/matches

POST /api/posts/{postId}/comments
GET /api/posts/{postId}/comments
DELETE /api/comments/{commentId}
```

## 8. Frontend Architecture

The frontend should be a React, Vite, TypeScript application.

Target structure:

```text
frontend/
├── package.json
├── vite.config.ts
├── tsconfig.json
├── Dockerfile
└── src/
```

Initial frontend goal:

* Render a simple home page
* Call `GET /api/health`
* Display backend health result
* Use Vite proxy to forward `/api` requests to `localhost:8080`

Frontend API calls should use relative paths:

```ts
fetch('/api/health')
```

Do not hard-code backend host URLs in application code.

## 9. Database Direction

Use PostgreSQL with JPA.

Recommended tables:

* `users`
* `drummer_profiles`
* `posts`
* `performance_posts`
* `recruit_posts`
* `comments`

Use:

* `created_at` and `updated_at` consistently
* Enum values stored as strings
* Explicit indexes for frequently filtered columns
* One consistent ID strategy

Recommended indexes:

* `posts(category)`
* `posts(region)`
* `posts(created_at)`
* `drummer_profiles(region)`
* `recruit_posts(recruitment_status)`

## 10. LLM/RAG Matching Direction

The matching feature is the main differentiator of DrumLink.

The original MVP plan used only a rule-based score. The updated direction is to
build an LLM/RAG-assisted matching feature, starting with a local proof of
concept on a MacBook M4 Pro 24GB.

AI stack:

```text
Python FastAPI sidecar
Provider-agnostic LLM client, starting with Gemini API
Default Gemini model: gemini-3.5-flash
LangGraph for workflow orchestration
Local vector store for RAG, such as Chroma or SQLite-backed storage
```

The first implementation should not let the LLM perform unrestricted search.
Use deterministic backend filtering first, then let the LLM evaluate a small
candidate set.

Recommended matching flow:

```text
Recruit post
  -> Structured DB prefilter
  -> Candidate drummer profiles
  -> Retrieve relevant profile/recruit text context
  -> LangGraph scoring workflow
  -> JSON schema validation
  -> Deterministic fallback score if AI fails
  -> Sorted match results
```

Structured prefilter signals:

```text
Public profile only
Region
Genre
Available day
Career years
Recruitment status
```

The deterministic fallback score should remain simple:

```text
Region match: +30
Genre match: +30
Available day match: +20
Career condition satisfied: +20
```

RAG should focus on unstructured text fields:

* Drummer profile introduction
* Drummer self-PR post content
* Recruitment post content
* Band description fields when added later
* Performance or portfolio links metadata when added later

LLM output must be constrained to a validated JSON structure.

Each result should include:

* Profile id
* Nickname
* Region
* Genres
* Career years
* Matching score
* Matching reasons
* AI confidence or explanation quality indicator, if practical
* Fallback flag when deterministic scoring was used

For the MVP portfolio version:

* Spring Boot remains the primary backend.
* The AI matching workflow can live in a separate local Python service.
* Spring Boot calls the AI service over HTTP for match generation.
* If the AI service is unavailable, Spring Boot returns deterministic fallback
  matches.
* Do not run a local LLM on the initial 2GB EC2 deployment target.
* Keep the Gemini API key in environment variables only.
* Keep LLM calls behind a provider interface so local LLM providers such as
  Ollama can be added later without changing RAG or LangGraph workflow code.
* On the initial one-EC2 deployment, keep the AI matching service internal and
  let Spring Boot call it through `http://localhost:8090` or the equivalent
  container network address.
* In Docker Compose, use `http://matching-ai-service:8090` from the backend
  container and do not publish the Python AI service port externally.

The deterministic fallback score belongs in `drumlink-domain`.
The LangGraph/RAG orchestration belongs in the Python AI matching service.

## 11. Development Phases

### Phase 1: Repository Structure

Goal: Convert the current root Spring Boot project into the target monorepo.

Tasks:

* Create `backend/`
* Move Gradle wrapper and backend Gradle files under `backend/`
* Create backend modules:
  * `drumlink-api`
  * `drumlink-domain`
  * `drumlink-infra`
  * `drumlink-common`
* Configure Gradle multi-module build
* Ensure only `drumlink-api` creates an executable `bootJar`
* Keep one Git repository at the project root

Expected verification:

```bash
cd backend
./gradlew projects
./gradlew clean build
```

Suggested commit:

```text
feat: add backend multi-module structure
```

### Phase 2: Health Check Backend

Goal: Run the Spring Boot API module and expose a basic health endpoint.

Tasks:

* Add `DrumlinkApiApplication`
* Add `HealthController`
* Expose `GET /api/health`
* Return a small JSON response
* Add a minimal controller test if practical

Expected verification:

```bash
cd backend
./gradlew :drumlink-api:bootRun
curl http://localhost:8080/api/health
```

Suggested commit:

```text
feat: add health check api
```

### Phase 3: PostgreSQL Local Setup

Goal: Run PostgreSQL locally through Docker Compose and connect the backend.

Tasks:

* Create or update root `docker-compose.yml`
* Configure PostgreSQL service
* Add backend datasource settings
* Keep memory settings conservative
* Verify backend starts with PostgreSQL available

Expected verification:

```bash
docker compose up -d
cd backend
./gradlew :drumlink-api:bootRun
```

Suggested commit:

```text
chore: add postgres docker compose setup
```

### Phase 4: Frontend Bootstrap

Goal: Create the React frontend and call the backend health endpoint.

Tasks:

* Create Vite React TypeScript app in `frontend/`
* Configure Vite proxy for `/api`
* Build a simple home page
* Call `GET /api/health`
* Display loading, success, and error states

Expected verification:

```bash
cd frontend
npm install
npm run dev
npm run build
```

Suggested commit:

```text
feat: add frontend health check page
```

### Phase 5: Common Backend Foundation

Goal: Add shared backend primitives before feature implementation.

Tasks:

* Add common API response model
* Add common error code model
* Add global exception handling
* Add `BaseTimeEntity`
* Add validation dependency usage
* Add basic security configuration

Expected verification:

```bash
cd backend
./gradlew clean build
```

Suggested commit:

```text
chore: add backend common foundation
```

### Phase 6: Domain Model Foundation

Goal: Add core domain entities and enums.

Tasks:

* Add `User`
* Add `UserRole` with only `USER` and `ADMIN`
* Add `DrummerProfile`
* Add `Post`
* Add `PerformancePost`
* Add `RecruitPost`
* Add `Comment`
* Add repository interfaces in `drumlink-domain`
* Add JPA persistence adapters in `drumlink-infra`

Expected verification:

```bash
cd backend
./gradlew clean build
```

Suggested commit:

```text
feat: add core domain model
```

### Phase 7: Kakao Social Login

Goal: Implement Kakao OAuth2 login and authenticated user lookup.

Tasks:

* Add Spring Security OAuth2 client support
* Add Kakao provider configuration
* Start login through `/oauth2/authorization/kakao`
* Handle Kakao callback through `/login/oauth2/code/kakao`
* Create a local `User` automatically on first Kakao login
* Store Kakao `provider` and `providerId`
* Do not store local passwords for Kakao users
* Add authenticated user lookup through `GET /api/auth/me`
* Add logout API
* Choose OAuth2 session or application token after callback and keep it consistent
* Protect write APIs

Expected verification:

```bash
open http://localhost:8080/oauth2/authorization/kakao
curl http://localhost:8080/api/auth/me
```

Suggested commit:

```text
feat: add kakao login
```

### Phase 8: Drummer Profile

Goal: Let users create and manage public drummer profiles.

Tasks:

* Create profile
* Update own profile
* Read own profile
* Read public profile by id
* Search public profiles
* Filter by region, genre, and career

Expected verification:

```bash
GET /api/profiles/me
GET /api/profiles/search
```

Suggested commit:

```text
feat: add drummer profile api
```

### Phase 9: Posts and Comments

Goal: Implement board functionality for MVP categories.

Tasks:

* Create common post API
* Support categories:
  * `PERFORMANCE`
  * `DRUMMER_PR`
  * `RECRUIT`
* Add performance post fields
* Add recruit post fields
* Add post list and detail APIs
* Add post update and delete with owner/admin authorization
* Add comments

Expected verification:

```bash
GET /api/posts
GET /api/posts/{postId}
GET /api/posts/{postId}/comments
```

Suggested commit:

```text
feat: add posts and comments
```

### Phase 10: Search and Matching

Goal: Implement the main differentiator of DrumLink using a hybrid matching
architecture: deterministic backend filtering plus provider-agnostic LLM/RAG
scoring, starting with Gemini API.

Tasks:

* Add profile filters
* Add post filters
* Add recruitment status filter
* Add deterministic fallback matching logic in `drumlink-domain`
* Add matching reasons for fallback scoring
* Create a local AI matching service, for example `matching-ai-service/`
* Add an LLM provider abstraction for Gemini first and local LLM providers later
* Configure Gemini API access through environment variables
* Use `gemini-3.5-flash` as the first default model unless changed later
* Add a FastAPI endpoint for AI-assisted recruitment matching
* Add LangGraph workflow nodes:
  * load recruitment post context
  * load candidate profile context
  * retrieve relevant text snippets
  * score candidates with the LLM
  * validate JSON output
  * fallback to deterministic score on failure
* Add local vector storage for RAG over profile and post text
* Add Spring Boot integration client for the AI matching service
* Add `GET /api/recruits/{recruitPostId}/matches`
* Require authentication for match recommendation results, even when recruit
  post reads are public
* Return deterministic fallback results when the AI service is unavailable
* Add tests for fallback matching logic
* Add contract/sample tests for the AI matching JSON response

Expected verification:

```bash
cd matching-ai-service
python -m pytest
uvicorn app.main:app --reload

cd backend
./gradlew test
GET /api/recruits/{recruitPostId}/matches
```

Suggested commit:

```text
feat: add llm rag drummer matching poc
```

### Phase 11: Frontend MVP Screens

Goal: Build usable screens for the main MVP workflows.

Tasks:

* Home page
* Signup page
* Login page
* Drummer profile create/edit page
* Drummer profile detail page
* Post list page
* Post detail page
* Post create/edit page
* Recruitment match result page

Expected verification:

```bash
cd frontend
npm run build
```

Suggested commit:

```text
feat: add frontend mvp screens
```

### Phase 12: Nginx and Production Compose

Goal: Prepare single-EC2 deployment.

Tasks:

* Add Nginx config
* Serve React static build through Nginx
* Proxy `/api/*` to Spring Boot
* Add backend Dockerfile
* Add frontend Dockerfile if needed for build stage
* Add production-oriented Docker Compose
* Add JVM memory options

Current implementation note:

* Docker Compose runs `nginx`, `frontend`, `backend`, `matching-ai-service`, and `postgres` on one host.
* A single `docker-compose.yml` is used. By default it starts local development Nginx plus dependencies, and `--profile app` starts containerized `frontend` and `backend`.
* Only `nginx` is externally published by default.
* The default Nginx config listens on HTTP `80` so the stack can start without a certificate.
* `backend`, `matching-ai-service`, `postgres`, and `frontend` communicate through the internal Compose network.
* Spring Boot calls the AI matching service with `http://matching-ai-service:8090` in Docker Compose.
* Before real production use, add a domain-based HTTPS server block, open `443:443`, issue/renew Let's Encrypt certificates, and run backend with `BACKEND_SPRING_PROFILES_ACTIVE=prod`.

Expected verification:

```bash
NGINX_FRONTEND_UPSTREAM=frontend:80 NGINX_BACKEND_UPSTREAM=backend:8080 docker compose --profile app up -d --build
docker compose logs -f
```

Suggested commit:

```text
chore: add nginx reverse proxy
```

### Phase 13: README and Final Verification

Goal: Make the project runnable and reviewable as a portfolio project.

Tasks:

* Add setup instructions
* Add local development instructions
* Add Docker Compose instructions
* Add API summary
* Add architecture summary
* Add deployment notes
* Run backend build
* Run backend tests
* Run frontend build
* Run Docker Compose

Expected verification:

```bash
cd backend
./gradlew clean build

cd ../frontend
npm run build

cd ..
docker compose up -d --build
```

Suggested commit:

```text
docs: add setup and run instructions
```

## 12. Completion Criteria

The MVP is complete when:

1. A user can log in with Kakao.
2. A user can create and update a drummer profile.
3. Users can create and view performance, PR, and recruitment posts.
4. Users can search and filter profiles and posts.
5. A recruitment post can return recommended drummer profiles with scores.
6. The frontend calls backend APIs through `/api`.
7. The app runs with PostgreSQL using Docker Compose.
8. Nginx reverse proxy configuration exists for deployment.
9. Basic README setup and run instructions exist.
10. Backend build and tests pass.
11. Frontend build passes.

## 13. Working Rules

Follow these rules during implementation:

* Keep the first implementation simple and working.
* Prefer readable code over over-engineering.
* Use DTOs for API request and response.
* Do not expose JPA entities directly in API responses.
* Add validation annotations to request DTOs.
* Use transaction boundaries in service classes.
* Keep controllers thin.
* Keep deterministic fallback scoring in the domain module.
* Keep LLM/RAG orchestration in the AI matching service.
* Use a consistent API response format.
* Add global exception handling.
* Kakao OAuth2 login is used for MVP authentication.
* Local password signup/login is not implemented in the MVP.
* User passwords are not stored for Kakao accounts.
* Only the owner or admin can update or delete protected resources.
* Public read APIs can be open.
* Add meaningful tests for service logic and matching logic.
* Avoid premature optimization.
