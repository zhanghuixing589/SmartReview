# Drawing Search Split Pages Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split the normal user HomePage into a screenshot-style app shell with independent knowledge item and drawing intelligent quick search pages, then implement the first usable drawing search workflow.

**Architecture:** The frontend uses Vue Router hash routes under a shared `UserLayout` with a blue top bar and left navigation. Knowledge item management moves into `KnowledgeItemsPage`, while drawing quick search lives in `DrawingSearchPage`. The backend exposes REST endpoints under `/api/drawing-search`, backed by existing `ai_task`, `search_result`, `search_history`, `favorite`, `knowledge_item`, and dictionary tables.

**Tech Stack:** Spring Boot 3, Spring Security, MyBatis-Plus, JUnit/MockMvc, Vue 3, Vue Router, Element Plus, Axios.

---

### Task 1: Backend Drawing Search API

**Files:**
- Create: `src/main/java/org/example/smartreview/module/ai/mapper/AiTaskMapper.java`
- Create: `src/main/java/org/example/smartreview/module/search/mapper/SearchResultMapper.java`
- Create: `src/main/java/org/example/smartreview/module/search/mapper/SearchHistoryMapper.java`
- Create: `src/main/java/org/example/smartreview/module/search/mapper/FavoriteMapper.java`
- Create: `src/main/java/org/example/smartreview/module/search/dto/DrawingSearchRequest.java`
- Create: `src/main/java/org/example/smartreview/module/search/dto/DrawingSearchResponse.java`
- Create: `src/main/java/org/example/smartreview/module/search/dto/DrawingSearchResultItem.java`
- Create: `src/main/java/org/example/smartreview/module/search/dto/SearchHistoryQuery.java`
- Create: `src/main/java/org/example/smartreview/module/search/dto/SearchHistoryItem.java`
- Create: `src/test/java/org/example/smartreview/module/search/DrawingSearchControllerTests.java`
- Modify: `src/main/java/org/example/smartreview/module/search/controller/DrawingSearchController.java`
- Modify: `src/main/java/org/example/smartreview/module/search/service/DrawingSearchService.java`
- Modify: `src/main/java/org/example/smartreview/module/search/service/SearchHistoryService.java`

- [ ] **Step 1: Write failing MockMvc tests**

Cover secured access, prompt template listing, search result creation, history listing, history reuse, favorites listing, and favorite toggle.

- [ ] **Step 2: Run focused backend test and verify failure**

Run: `.\mvnw.cmd -Dtest=DrawingSearchControllerTests test`

Expected: compilation failure because DTOs, mapper interfaces, and controller methods do not exist yet.

- [ ] **Step 3: Implement mappers, DTOs, services, and controller**

Use current user ID from the authenticated principal/JWT-backed user lookup. Search scoring is a deterministic text similarity over drawing title, drawing name, code, project, professional code, keywords, and summary. Persist successful searches as `ai_task`, `search_result`, and `search_history`.

- [ ] **Step 4: Run focused backend test and verify pass**

Run: `.\mvnw.cmd -Dtest=DrawingSearchControllerTests test`

Expected: all drawing search controller tests pass.

### Task 2: Frontend App Shell and Split Pages

**Files:**
- Create: `frontend/src/router.js`
- Create: `frontend/src/layouts/UserLayout.vue`
- Create: `frontend/src/views/KnowledgeItemsPage.vue`
- Create: `frontend/src/views/DrawingSearchPage.vue`
- Modify: `frontend/src/main.js`
- Modify: `frontend/src/App.vue`
- Modify: `frontend/src/api.js`
- Modify: `frontend/src/components/HomePage.vue`

- [ ] **Step 1: Move knowledge item workspace into `KnowledgeItemsPage.vue`**

Preserve existing knowledge management behavior and table/dialog controls while removing module-tab coupling.

- [ ] **Step 2: Add `UserLayout.vue` and Vue Router**

Use hash routes `/drawingSearch` and `/knowledgeBase/items`; render a screenshot-style top bar, left menu, and routed content.

- [ ] **Step 3: Add drawing search frontend API and page**

Implement prompt template dialog, query/reset, favorites dialog, history dialog with reuse, and result cards with star toggle and relevance progress.

- [ ] **Step 4: Run frontend build**

Run: `cd frontend; npm run build`

Expected: Vite build succeeds.

### Task 3: Documentation and Verification

**Files:**
- Modify: `设计方案.md`
- Modify: `问题与解决.md` only if debugging reveals a concrete issue/fix pair.

- [ ] **Step 1: Add design note**

Append a concise design entry describing the split page architecture and drawing search workflow.

- [ ] **Step 2: Run focused backend tests**

Run: `.\mvnw.cmd -Dtest=DrawingSearchControllerTests,KnowledgeItemControllerTests test`

Expected: all selected backend tests pass.

- [ ] **Step 3: Run frontend build**

Run: `cd frontend; npm run build`

Expected: Vite build succeeds with no syntax errors.

- [ ] **Step 4: Review diff**

Run: `git diff -- frontend/src src/main/java/org/example/smartreview/module/search src/main/java/org/example/smartreview/module/ai/mapper docs/superpowers/plans/2026-07-01-drawing-search-split-pages.md 设计方案.md`

Expected: diff is limited to the approved split pages and drawing quick search scope.
