# System Module Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a minimum usable system administration module with authenticated backend APIs and a Vue management UI.

**Architecture:** The backend uses Spring Boot, Spring Security JWT, MyBatis-Plus mapper/service layers, and small DTO classes for request/response contracts. The frontend is a Vue 3 + Vite + Element Plus admin app under `frontend/`, using Axios with a stored bearer token.

**Tech Stack:** Java 17, Spring Boot 3, MyBatis-Plus, PostgreSQL/H2 tests, Vue 3, Vite, Element Plus, Axios.

---

### Task 1: Backend System API Contracts

**Files:**
- Create: `src/test/java/org/example/smartreview/module/system/SystemModuleControllerTests.java`
- Create: `src/main/java/org/example/smartreview/module/system/dto/*.java`
- Create: `src/main/java/org/example/smartreview/module/system/mapper/*.java`
- Create: `src/main/java/org/example/smartreview/module/system/service/*.java`
- Create: `src/main/java/org/example/smartreview/module/system/controller/*.java`

- [ ] Write MVC tests for login, user CRUD, role CRUD, menu CRUD, and dictionary CRUD.
- [ ] Run `.\mvnw.cmd -Dtest=SystemModuleControllerTests test` and confirm the missing controllers fail.
- [ ] Implement minimal mapper, service, DTO, and controller code.
- [ ] Re-run `.\mvnw.cmd -Dtest=SystemModuleControllerTests test` and confirm it passes.

### Task 2: Auth and Seed Data

**Files:**
- Modify: `src/main/java/org/example/smartreview/common/config/SecurityConfig.java`
- Create: `src/main/resources/db/migration/V4__seed_system_admin.sql`

- [ ] Add a password encoder bean and use it for login/register flows.
- [ ] Seed an `admin` role and `admin` user with default password `admin123`.
- [ ] Keep `/api/auth/login` and `/api/auth/register` public; keep system APIs authenticated.

### Task 3: Vue Admin Frontend

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.js`
- Create: `frontend/index.html`
- Create: `frontend/src/**`

- [ ] Scaffold Vue 3 + Element Plus + Axios.
- [ ] Add login page, token storage, Axios interceptor, and protected dashboard layout.
- [ ] Add pages for users, roles, menus, and dictionaries with list/create/edit/status/delete flows.
- [ ] Run `npm install` and `npm run build` in `frontend/`.

### Task 4: Final Verification

**Files:**
- All changed backend and frontend files.

- [ ] Run `.\mvnw.cmd test`.
- [ ] Run `npm run build` from `frontend/`.
- [ ] Report exact verification results and any remaining caveats.
