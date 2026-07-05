# Professional QA History Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show professional QA history for the current drawing on the drawing detail page.

**Architecture:** Reuse the existing `drawing_qa_record` table as the history source. Add a read-only history endpoint scoped by current user and current drawing, then render those records in the professional QA tab.

**Tech Stack:** Spring Boot, MyBatis-Plus, Vue 3, Element Plus.

---

### Task 1: Backend History API

**Files:**
- Create: `src/main/java/org/example/smartreview/module/search/dto/DrawingQaHistoryItem.java`
- Modify: `src/main/java/org/example/smartreview/module/search/service/DrawingSearchService.java`
- Modify: `src/main/java/org/example/smartreview/module/search/controller/DrawingSearchController.java`
- Test: `src/test/java/org/example/smartreview/module/search/DrawingSearchControllerTests.java`
- Test: `src/test/java/org/example/smartreview/module/search/DrawingSearchServiceTests.java`

- [x] Write failing controller test for `GET /api/drawing-search/items/{knowledgeItemId}/qa/history`.
- [x] Write failing service test for mapping `drawing_qa_record` rows to history DTOs.
- [x] Add DTO and service method.
- [x] Add controller route.
- [x] Run backend tests.

### Task 2: Drawing Detail UI

**Files:**
- Modify: `frontend/src/api.js`
- Modify: `frontend/src/views/DrawingDetailPage.vue`

- [x] Add `drawingSearchApi.qaHistory(knowledgeItemId)`.
- [x] Load history when the detail page mounts.
- [x] Refresh history after a QA task reaches success or failed.
- [x] Render history inside the professional QA tab with question, answer/status, time, and location jump links.
- [x] Run frontend build.
