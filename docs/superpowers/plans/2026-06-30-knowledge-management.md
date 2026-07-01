# Knowledge Management Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the first usable knowledge base management slice on the normal user HomePage.

**Architecture:** Backend endpoints wrap the existing `knowledge_item` table through MyBatis-Plus service methods and return the same `Result<PageResult<T>>` shape used by system modules. Frontend keeps the existing Vue single-page shell and swaps the old generic cards for module switching plus a knowledge item management workspace.

**Tech Stack:** Spring Boot 3, Spring Security, MyBatis-Plus, JUnit/MockMvc, Vue 3, Element Plus, Axios.

---

### Task 1: Backend Knowledge Item API

**Files:**
- Create: `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgeItemRequest.java`
- Modify: `src/main/java/org/example/smartreview/module/knowledge/controller/KnowledgeItemController.java`
- Modify: `src/main/java/org/example/smartreview/module/knowledge/service/KnowledgeItemService.java`
- Test: `src/test/java/org/example/smartreview/module/knowledge/KnowledgeItemControllerTests.java`

- [ ] **Step 1: Write the failing controller test**

Add tests for unauthorized access, paginated query, create, update, and delete under `/api/knowledge/items`.

- [ ] **Step 2: Run the backend test and verify it fails**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests test`

Expected before implementation: compilation or context failure because the controller/service methods do not exist yet.

- [ ] **Step 3: Implement DTO, service, and controller**

Add request validation, paginated query filters, CRUD methods, and missing item errors.

- [ ] **Step 4: Run the backend test and verify it passes**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests test`

Expected after implementation: build success with the new test class passing.

### Task 2: HomePage Knowledge Workspace

**Files:**
- Modify: `frontend/src/api.js`
- Modify: `frontend/src/components/HomePage.vue`

- [ ] **Step 1: Add frontend API client methods**

Add `knowledgeApi.list`, `detail`, `create`, `update`, and `remove` methods under `/knowledge/items`.

- [ ] **Step 2: Replace HomePage UI**

Rewrite `HomePage.vue` with two module entries and the knowledge item management table/dialog.

- [ ] **Step 3: Run frontend build**

Run: `cd frontend; npm run build`

Expected: Vite build exits successfully.

### Task 3: Full Verification

**Files:**
- Verify only; no additional files expected.

- [ ] **Step 1: Run focused backend tests**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests test`

- [ ] **Step 2: Run frontend build**

Run: `cd frontend; npm run build`

- [ ] **Step 3: Review changed files**

Run: `git diff -- frontend/src/api.js frontend/src/components/HomePage.vue src/main/java/org/example/smartreview/module/knowledge src/test/java/org/example/smartreview/module/knowledge docs/superpowers`

Confirm the diff only covers the approved knowledge management scope.
