# DrumLink Project Brief

## 1. Project Name

Working name: **DrumLink**

Alternative names:

* DrummerLink
* BeatMate
* SessionDrum
* BandPulse

Use `DrumLink` as the default name until changed.

## 2. One-Line Summary

A drummer-centered community and matching platform where drummers create profiles, bands recruit drummers, and users promote performances.

## 3. Problem

Band recruitment is often scattered across social media, small communities, and message boards.

Drummers who want to join bands need a place to show:

* Playing style
* Region
* Career
* Preferred genres
* Available days
* Performance videos or social links

Bands need a simple way to find drummers who match their conditions.

## 4. Target Users

### Drummers

* Want to introduce themselves.
* Want to find band opportunities.
* Want to show videos, preferred genres, region, and availability.
* Want to promote their playing profile.

### Bands / Recruiters

* Want to recruit drummers.
* Want to filter candidates by region, genre, career, and available days.
* Want to promote recruitment posts.

### General Users

* Want to browse performance information.
* Want to read community posts.
* Want to discover local bands or drummers.

## 5. Product Direction

DrumLink should not be just a generic board service.

The main direction is:

```text
A drummer-focused profile, board, search, and matching platform.
```

The matching feature should become the core differentiator.

## 6. MVP Features

### User Account

* Kakao social login
* Automatic account creation on first Kakao login
* Basic member information
* Basic account role for user/admin authorization

User roles:

* USER
* ADMIN

In the initial MVP, `UserRole` is only for authorization level.

Drummer status is determined by whether the user has a `DrummerProfile`.
Band or recruiter status is determined by whether the user has created a
`RecruitPost`, or later by a dedicated `BandProfile` if that feature is added.

Do not model drummer, band, or general user type as `UserRole` values.

Kakao OAuth2 is the only login method in the MVP. The backend should create a
local user automatically after the first successful Kakao login. Do not
implement local email/password signup or login for the MVP.

### Drummer Profile

* Region
* Career years
* Preferred genres
* Available days
* Introduction
* YouTube URL
* Instagram URL
* Public/private status

### Boards

* Performance promotion board
* Drummer self-PR board
* Band drummer recruitment board

### Search

* Search by category
* Search by region
* Search by genre
* Search by career
* Search by recruitment status

### Matching

For each recruitment post, recommend matching drummer profiles.

Initial score rule:

* Region match: +30
* Genre match: +30
* Available day match: +20
* Career condition satisfied: +20

The result should include:

* Profile id
* Nickname
* Region
* Genres
* Career years
* Matching score
* Matching reasons

## 7. Non-MVP Features

Do not implement these in the first MVP unless explicitly requested:

* Real-time chat
* Notifications
* Payment
* Complex image upload pipeline
* AI recommendation
* Vector search
* Admin dashboard
* Mobile app
* Elasticsearch
* Redis
* Kafka
* Kubernetes
* AWS RDS
* AWS Load Balancer
* NAT Gateway

## 8. Recommended Database Tables

### users

* id
* email
* provider
* provider_id
* nickname
* role
* created_at
* updated_at

### drummer_profiles

* id
* user_id
* region
* career_years
* genres
* introduction
* youtube_url
* instagram_url
* available_days
* is_public
* created_at
* updated_at

### posts

* id
* user_id
* category
* title
* content
* region
* view_count
* created_at
* updated_at

### performance_posts

* id
* post_id
* performance_date
* venue
* ticket_price
* poster_image_url

### recruit_posts

* id
* post_id
* band_name
* genre
* region
* required_career_years
* practice_day
* contact_method
* recruitment_status

### comments

* id
* post_id
* user_id
* content
* created_at

## 9. API Draft

### Health

```http
GET /api/health
```

### Auth

```http
GET /oauth2/authorization/kakao
GET /login/oauth2/code/kakao
GET /api/auth/me
POST /api/auth/logout
```

The OAuth2 authorization and callback paths are handled by Spring Security.
Application-owned auth APIs should still use the `/api` prefix.

### Drummer Profiles

```http
POST /api/profiles/me
PUT /api/profiles/me
GET /api/profiles/me
GET /api/profiles/{profileId}
GET /api/profiles/search
```

### Posts

```http
POST /api/posts
GET /api/posts
GET /api/posts/{postId}
PUT /api/posts/{postId}
DELETE /api/posts/{postId}
```

### Matching

```http
GET /api/recruits/{recruitPostId}/matches
```

### Comments

```http
POST /api/posts/{postId}/comments
GET /api/posts/{postId}/comments
DELETE /api/comments/{commentId}
```

## 10. Monorepo Plan

The project should be managed as a single repository containing both frontend and backend.

Repository structure:

```text
drumlink/
├── backend/
├── frontend/
├── nginx/
├── docker-compose.yml
├── AGENTS.md
├── PROJECT_BRIEF.md
├── CODEX_START_PROMPT.md
└── README.md
```

### Backend

The backend is a Java 21, Spring Boot 3.5.x multi-module application.

Responsibilities:

* Authentication
* User management
* Drummer profile APIs
* Post APIs
* Comment APIs
* Recruitment matching APIs
* Database access

Backend modules:

```text
backend/
├── drumlink-api
├── drumlink-domain
├── drumlink-infra
└── drumlink-common
```

Module responsibilities:

```text
drumlink-api
- executable Spring Boot application
- controllers
- services
- API DTOs
- security
- global exception handling

drumlink-domain
- entities
- enums
- repository interfaces
- domain rules
- matching score logic

drumlink-infra
- Spring Data JPA repositories
- repository adapter implementations
- DB persistence implementation
- external integrations

drumlink-common
- common response
- common exception
- error code
- base entity
- utilities
```

### Frontend

The frontend is a React application.

Responsibilities:

* User interface
* Routing
* Calling backend APIs
* Login state handling
* Rendering profile, post, and match result screens

Frontend stack:

* React
* Vite
* TypeScript
* React Router
* Axios or Fetch API

### Nginx

Nginx is responsible for:

* Serving the built React frontend
* Reverse proxying `/api` requests to Spring Boot
* Handling HTTP/HTTPS entrypoint

Production routing:

```text
/      -> React
/api/* -> Spring Boot
```

### Local Development

Local development can use separate processes:

```text
React Vite dev server: localhost:5173
Spring Boot backend:   localhost:8080
PostgreSQL:            localhost:5432
```

The frontend should call APIs using relative paths beginning with `/api`.

Example:

```ts
fetch('/api/posts')
```

Vite should proxy `/api` to `localhost:8080` during development.

### Deployment

On AWS EC2, use Docker Compose from the repository root.

The production deployment should run:

* PostgreSQL container
* Spring Boot backend container
* Nginx container serving React static files and proxying API requests

Avoid using a separate frontend server in production.

## 11. Infrastructure Plan

Initial deployment should be low-cost.

Use:

* AWS EC2 t4g.small
* Ubuntu ARM64
* Docker Compose
* Nginx
* Spring Boot
* PostgreSQL

Avoid:

* RDS
* Load Balancer
* NAT Gateway
* Kubernetes

Initial topology:

```text
User
  -> Nginx
  -> React static frontend
  -> /api requests proxied to Spring Boot
  -> PostgreSQL
```

## 12. Cost Strategy

The goal is to keep AWS costs as low as possible.

Guidelines:

* Use one EC2 instance.
* Keep PostgreSQL inside EC2 for MVP.
* Use EBS minimally.
* Avoid NAT Gateway and Load Balancer.
* Use AWS Budgets.
* Minimize CloudWatch logs.
* Do not keep unused snapshots or resources.
* Image upload can be skipped or handled later with S3.

## 13. Portfolio Emphasis

This project should demonstrate:

* Java 21 backend development
* Spring Boot 3.5.x development
* Gradle multi-module architecture
* PostgreSQL schema design
* Authentication and authorization
* REST API design
* Search/filter implementation
* Rule-based matching logic
* React frontend development
* Docker Compose deployment
* Nginx reverse proxy
* Low-cost AWS deployment strategy

The most important differentiator is the matching feature, not the board CRUD itself.

## 14. First Development Goal

The first development goal is not to implement all features.

The first goal should be a small verified vertical slice:

1. Monorepo structure
2. Backend multi-module structure
3. Spring Boot application in `drumlink-api`
4. PostgreSQL Docker Compose setup
5. `GET /api/health`
6. React frontend page that calls `/api/health`
7. Basic README instructions

After this is working, proceed to:

1. Domain entities
2. Kakao social login
3. Drummer profile
4. Posts
5. Search
6. Matching
7. Nginx deployment
