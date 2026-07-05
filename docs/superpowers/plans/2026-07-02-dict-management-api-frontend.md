# Dict Management API And Frontend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete dictionary management support for query-language templates by covering backend APIs, frontend API access, and built-in `prompt_kc` template data.

**Architecture:** Reuse the existing `SysDictController`/`SysDictService` CRUD and admin dictionary UI. Add a convenience read API by dictionary code, seed active `prompt_kc` items, and test the dictionary item CRUD plus by-code lookup.

**Tech Stack:** Spring Boot 3, MyBatis-Plus, Flyway SQL migrations, Vue 3, Axios, Element Plus, JUnit/MockMvc.

---

### Task 1: Backend Dictionary API Coverage

**Files:**
- Modify: `src/test/java/org/example/smartreview/module/system/SystemModuleControllerTests.java`
- Modify: `src/main/java/org/example/smartreview/module/system/controller/SysDictController.java`
- Test: `src/test/java/org/example/smartreview/module/system/SystemModuleControllerTests.java`

- [x] Add MockMvc coverage for listing dictionary items by `dictTypeId`, creating a dictionary item, updating it, deleting it, and reading enabled items by `dictCode`.
- [x] Implement `GET /api/system/dicts/items/by-type/{dictCode}` by delegating to `SysDictService.listItemsByTypeCode(dictCode)`.
- [x] Run `.\mvnw.cmd -Dtest=SystemModuleControllerTests test`.

### Task 2: Built-In Query Templates

**Files:**
- Create: `src/main/resources/db/migration/V8__seed_prompt_templates.sql`

- [x] Add idempotent `prompt_kc` dictionary items for common drawing quick-search templates.
- [x] Add idempotent `prompt_zy` dictionary items for common professional QA templates.
- [x] Run backend tests that touch drawing template retrieval.

### Task 3: Frontend API Verification

**Files:**
- Modify: `frontend/src/api.js`
- Verify: `frontend/src/components/AdminPanel.vue`
- Verify: `frontend/src/views/DrawingSearchPage.vue`

- [x] Add `dictApi.listItemsByTypeCode(dictCode)` for direct template lookup by dictionary code.
- [x] Keep `DrawingSearchPage.vue` using the domain endpoint `/drawing-search/templates`.
- [x] Run `npm run build` in `frontend`.
