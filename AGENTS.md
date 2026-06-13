# AGENTS.md

## Project Overview

This repository is for **DrumLink**, a drummer-focused community and matching platform.

The service helps:

* Drummers create public profiles.
* Bands or teams find drummers.
* Users promote performances.
* Users post drummer self-PR posts.
* Bands create drummer recruitment posts.
* Bands discover matching drummer profiles based on region, genre, availability, and career level.

This project is a portfolio-grade full-stack side project.
The first goal is to build a working MVP with a clean structure, not to over-engineer the system.

## Product Direction

Build a drummer-centered community and matching service, not just a generic CRUD board.

The most important domain features are:

1. Drummer profile
2. Performance promotion board
3. Drummer self-PR board
4. Band drummer recruitment board
5. Search/filter by region, genre, career, and recruitment status
6. Simple rule-based drummer matching score

The most important differentiator is the **matching feature**, not the board CRUD itself.

## Repository Structure

This project is a monorepo that contains both the React frontend and the Java/Spring Boot backend.

Recommended root structure:

```text
drumlink/
├── AGENTS.md
├── PROJECT_BRIEF.md
├── CODEX_START_PROMPT.md
├── README.md
├── docker-compose.yml
├── .gitignore
│
├── backend/
│   ├── settings.gradle
│   ├── build.gradle
│   ├── gradlew
│   ├── gradlew.bat
│   ├── gradle/
│   ├── drumlink-api/
│   ├── drumlink-domain/
│   ├── drumlink-infra/
│   └── drumlink-common/
│
├── frontend/
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── Dockerfile
│   └── src/
│
└── nginx/
    ├── nginx.conf
    └── conf.d/
        └── default.conf
```

The repository should be managed as **one Git repository**.

Do not create separate Git repositories inside `backend/` or `frontend/`.

Correct:

```text
drumlink/.git
```

Avoid:

```text
drumlink/backend/.git
drumlink/frontend/.git
```

Codex CLI should usually be executed from the project root:

```bash
cd drumlink
codex
```

## Tech Stack

### Backend

Use:

* Java 21
* Spring Boot 3.5.x
* Gradle Groovy DSL
* PostgreSQL
* Spring Data JPA
* Spring Security
* Validation
* Docker
* Docker Compose

Do not use Spring Boot 4.x for the first MVP.

Spring Boot 3.5.x is preferred because:

* It works well with Java 21.
* It is stable.
* It has better ecosystem compatibility.
* It is easier for Codex to generate reliable code.
* It has more examples and troubleshooting resources than Spring Boot 4.x.

### Frontend

Use:

* React
* Vite
* TypeScript
* React Router
* Axios or Fetch API

Optional later:

* TanStack Query
* Tailwind CSS

Do not add Next.js unless explicitly requested.

### Infrastructure

Use:

* AWS EC2
* Nginx
* Docker Compose
* PostgreSQL container

Initial deployment target:

* AWS EC2 `t4g.small`
* Ubuntu ARM64
* One EC2 instance running Nginx, Spring Boot, and PostgreSQL
* Low-memory environment, approximately 2GB RAM

Do not add the following in the MVP unless explicitly requested:

* Redis
* Kafka
* Elasticsearch
* Kubernetes
* AWS RDS
* AWS Load Balancer
* NAT Gateway
* Complex microservices

## Backend Multi-Module Structure

The backend should be a Gradle multi-module project.

Recommended structure:

```text
backend/
├── settings.gradle
├── build.gradle
├── drumlink-api/
├── drumlink-domain/
├── drumlink-infra/
└── drumlink-common/
```

### Module Responsibilities

#### `drumlink-api`

The executable Spring Boot application module.

Responsibilities:

* Main application class
* Controllers
* Application services
* Request DTOs
* Response DTOs
* Spring Security configuration
* Authentication filter/provider
* Web configuration
* Global exception handler
* API response handling

This is the only module that should create an executable `bootJar`.

#### `drumlink-domain`

The core business domain module.

Responsibilities:

* Entities
* Enums
* Domain methods
* Repository interfaces
* Core business rules
* Matching score calculation logic

This module should not depend on `drumlink-api` or `drumlink-infra`.

#### `drumlink-infra`

The technical implementation module.

Responsibilities:

* Spring Data JPA repositories
* Repository adapter implementations
* Database persistence implementation
* External service integrations, if added later
* Infrastructure configuration

This module can depend on `drumlink-domain` and `drumlink-common`.

#### `drumlink-common`

The common shared module.

Responsibilities:

* Common exceptions
* Error codes
* Common API response model
* Page response model
* Base time entity
* Shared utilities

Do not put domain-specific logic in `drumlink-common`.

## Backend Module Dependency Direction

Allowed dependency direction:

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

The domain module must stay independent from API and infrastructure details.

## Backend Package Direction

### `drumlink-domain`

Example:

```text
com.drumlink.domain
├── user
│   ├── User.java
│   ├── UserRole.java
│   └── UserRepository.java
├── profile
│   ├── DrummerProfile.java
│   ├── Genre.java
│   ├── AvailableDay.java
│   └── DrummerProfileRepository.java
├── post
│   ├── Post.java
│   ├── PostCategory.java
│   └── PostRepository.java
├── performance
│   ├── PerformancePost.java
│   └── PerformancePostRepository.java
├── recruit
│   ├── RecruitPost.java
│   ├── RecruitmentStatus.java
│   └── RecruitPostRepository.java
├── comment
│   ├── Comment.java
│   └── CommentRepository.java
└── match
    ├── MatchingScoreCalculator.java
    ├── MatchingResult.java
    └── MatchingReason.java
```

### `drumlink-api`

Example:

```text
com.drumlink.api
├── DrumlinkApiApplication.java
├── auth
│   ├── AuthController.java
│   ├── AuthService.java
│   └── dto
├── profile
│   ├── ProfileController.java
│   ├── ProfileService.java
│   └── dto
├── post
│   ├── PostController.java
│   ├── PostService.java
│   └── dto
├── recruit
│   ├── RecruitController.java
│   ├── RecruitService.java
│   └── dto
├── comment
│   ├── CommentController.java
│   ├── CommentService.java
│   └── dto
└── global
    ├── config
    ├── security
    └── exception
```

### `drumlink-infra`

Example:

```text
com.drumlink.infra
├── persistence
│   ├── user
│   │   ├── UserJpaRepository.java
│   │   └── UserRepositoryAdapter.java
│   ├── profile
│   │   ├── DrummerProfileJpaRepository.java
│   │   └── DrummerProfileRepositoryAdapter.java
│   ├── post
│   │   ├── PostJpaRepository.java
│   │   └── PostRepositoryAdapter.java
│   └── recruit
│       ├── RecruitPostJpaRepository.java
│       └── RecruitPostRepositoryAdapter.java
└── config
    └── JpaConfig.java
```

### `drumlink-common`

Example:

```text
com.drumlink.common
├── exception
│   ├── BusinessException.java
│   ├── ErrorCode.java
│   └── ErrorResponse.java
├── response
│   ├── ApiResponse.java
│   └── PageResponse.java
└── entity
    └── BaseTimeEntity.java
```

## MVP Functional Scope

### 1. User

Implement:

* Kakao social login
* Automatic account creation on first Kakao login
* Basic authentication
* Basic user/admin authorization role

User roles:

* USER
* ADMIN

In the initial MVP, `UserRole` must contain only `USER` and `ADMIN`.

Drummer status is determined by whether the user has a `DrummerProfile`.
Band or recruiter status is determined by whether the user has created a
`RecruitPost`, or later by a dedicated `BandProfile` if that feature is added.

Do not add `DRUMMER`, `BAND`, or `GENERAL` to `UserRole`.

Kakao OAuth2 is the only login method in the MVP. Create or update the local
`User` after successful Kakao login. Do not implement local email/password
signup or login in the MVP.

Fields:

* id
* email
* provider
* providerId
* nickname
* role
* createdAt
* updatedAt

### 2. Drummer Profile

Implement:

* Create profile
* Update profile
* Read profile
* Public/private setting
* Search public profiles

Profile fields:

* id
* userId
* region
* careerYears
* genres
* introduction
* youtubeUrl
* instagramUrl
* availableDays
* isPublic
* createdAt
* updatedAt

### 3. Posts

Use a common `posts` table for shared board data.

Post categories:

* PERFORMANCE
* DRUMMER_PR
* RECRUIT

Common fields:

* id
* userId
* category
* title
* content
* region
* viewCount
* createdAt
* updatedAt

### 4. Performance Promotion Post

Additional fields:

* postId
* performanceDate
* venue
* ticketPrice
* posterImageUrl

For the first MVP, image upload can be skipped. Accept an external image URL or keep the field nullable.

### 5. Recruitment Post

Additional fields:

* postId
* bandName
* genre
* region
* requiredCareerYears
* practiceDay
* contactMethod
* recruitmentStatus

Recruitment status:

* OPEN
* CLOSED

### 6. Comments

Implement simple comments:

* Create comment
* Delete own comment
* List comments by post

Fields:

* id
* postId
* userId
* content
* createdAt

### 7. Search and Matching

Implement basic filters:

* Region
* Genre
* Career years
* Recruitment status
* Post category

Implement rule-based drummer recommendation for recruitment posts.

Example scoring:

* Region match: +30
* Genre match: +30
* Available day match: +20
* Career condition satisfied: +20

Return matching drummer profiles sorted by score descending.

Do not use AI or vector search in the MVP.

## API Design Direction

Use REST APIs.

Backend API paths should start with `/api`.

### Auth

* GET `/oauth2/authorization/kakao`
* GET `/login/oauth2/code/kakao`
* GET `/api/auth/me`
* POST `/api/auth/logout`

The OAuth2 authorization and callback paths are Spring Security endpoints.
Application-owned auth APIs should still use `/api`.

### Health

* GET `/api/health`

### Profiles

* POST `/api/profiles/me`
* PUT `/api/profiles/me`
* GET `/api/profiles/me`
* GET `/api/profiles/{profileId}`
* GET `/api/profiles/search`

### Posts

* POST `/api/posts`
* GET `/api/posts`
* GET `/api/posts/{postId}`
* PUT `/api/posts/{postId}`
* DELETE `/api/posts/{postId}`

### Recruitment Matching

* GET `/api/recruits/{recruitPostId}/matches`

### Comments

* POST `/api/posts/{postId}/comments`
* GET `/api/posts/{postId}/comments`
* DELETE `/api/comments/{commentId}`

## Frontend MVP Scope

Create initial routes and pages for:

1. Home page
2. Sign up page
3. Login page
4. Drummer profile create/edit page
5. Drummer profile detail page
6. Post list page
7. Post detail page
8. Post create/edit page
9. Recruitment match result page

Keep the UI simple. Prioritize working flows over visual polish.

## Frontend API Calling Rule

The frontend should call backend APIs using relative paths.

Correct:

```ts
fetch('/api/posts')
axios.get('/api/profiles')
```

Avoid:

```ts
fetch('http://localhost:8080/api/posts')
axios.get('https://api.example.com/api/posts')
```

During local development, configure Vite proxy so that `/api` requests go to the backend.

Example:

```ts
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

## Production Routing

In production, Nginx should serve the built React frontend and proxy API requests to the Spring Boot backend.

Routing rule:

```text
/      -> React frontend static files
/api/* -> Spring Boot backend
```

Spring Boot should expose APIs under `/api`.

## Deployment Assumption

Initial deployment target:

* One AWS EC2 `t4g.small` instance
* Ubuntu ARM64
* Docker Compose
* Nginx reverse proxy
* Spring Boot application container
* PostgreSQL container
* No RDS in the first version
* No Load Balancer in the first version
* No NAT Gateway

Expected production-like topology:

```text
User
  -> HTTPS 443
  -> Nginx
  -> React static frontend
  -> /api requests proxied to Spring Boot
  -> PostgreSQL
```

## Memory Constraints

The application should be designed for a low-cost 2GB RAM EC2 instance.

Recommended JVM setting for Docker deployment:

```yaml
JAVA_TOOL_OPTIONS: "-Xms256m -Xmx512m"
```

PostgreSQL should be configured conservatively in the MVP:

```conf
max_connections = 20
shared_buffers = 128MB
work_mem = 4MB
maintenance_work_mem = 64MB
```

Avoid memory-heavy background jobs, unnecessary caches, and large in-memory collections.

## Database Design Direction

Use PostgreSQL with JPA.

Recommended high-level tables:

* users
* drummer_profiles
* posts
* performance_posts
* recruit_posts
* comments

Use `created_at` and `updated_at` consistently.

Prefer:

* Long id or UUID, but keep one consistent strategy.
* Enum values stored as strings.
* Explicit indexes for frequently filtered columns.

Recommended indexes:

* posts(category)
* posts(region)
* posts(created_at)
* drummer_profiles(region)
* recruit_posts(recruitment_status)

## Engineering Rules

* Keep the first implementation simple and working.
* Prefer readable code over over-engineering.
* Use DTOs for request and response.
* Do not expose JPA entities directly in API responses.
* Add validation annotations to request DTOs.
* Use transaction boundaries in service classes.
* Keep controllers thin.
* Put business rules in services or domain methods.
* Put matching score logic in the domain module.
* Use consistent API response format.
* Add global exception handling.
* Write meaningful test cases for service logic and matching logic.
* Avoid premature optimization.

## Security Rules

* Use Kakao OAuth2 login for the MVP.
* Do not implement local password signup/login in the MVP.
* Do not store user passwords for Kakao accounts.
* Create or update the local `User` record from Kakao provider data.
* Protect profile modification and post modification endpoints.
* Only the owner or admin can update/delete their own content.
* Public read APIs can be open.
* Authentication can use OAuth2 session or an application token after Kakao callback, but choose one and keep it consistent.

## Testing and Verification

Before considering a task complete:

* The backend project builds successfully.
* Tests pass.
* The backend app starts locally.
* The frontend app starts locally.
* Docker Compose starts successfully when applicable.
* Main API flows are manually testable.

Useful commands may include:

```bash
# backend
cd backend
./gradlew clean build
./gradlew test
./gradlew bootRun

# frontend
cd frontend
npm install
npm run dev
npm run build

# root
docker compose up -d --build
docker compose logs -f
```

If these commands are not yet available, create the needed project structure first.

## Git / Commit Rules

Use small commits by feature.

Suggested commit messages:

* feat: add backend multi-module structure
* feat: add health check api
* feat: add kakao login
* feat: add drummer profile
* feat: add recruitment post
* feat: add drummer matching score
* chore: add docker compose
* chore: add nginx reverse proxy
* test: add matching service tests
* refactor: simplify post creation flow

## MVP Completion Criteria

The MVP is considered complete when:

1. A user can log in with Kakao.
2. A drummer can create and update a profile.
3. Users can create and view performance, PR, and recruitment posts.
4. Users can search/filter profiles and posts.
5. A recruitment post can return recommended drummer profiles with scores.
6. The frontend can call backend APIs through `/api`.
7. The app runs with PostgreSQL using Docker Compose.
8. Nginx reverse proxy configuration exists for deployment.
9. Basic README setup and run instructions exist.
