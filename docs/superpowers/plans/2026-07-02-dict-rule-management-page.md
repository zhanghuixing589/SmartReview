# Dict Rule Management Page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the ordinary-user `统计分析与报表 / 字典与规则管理` page with hierarchical business dictionary type management and dictionary item display/editing.

**Architecture:** Extend the existing `sys_dict_type` model with `parent_id` and reuse current dictionary CRUD patterns. Add backend support for parent/child dictionary type operations, then add a Vue route and page that renders the screenshot-inspired two-pane tree/table workflow.

**Tech Stack:** Spring Boot 3, MyBatis-Plus, Flyway, Vue 3, Vue Router, Axios, Element Plus, JUnit/MockMvc, Vite.

---

### Task 1: Hierarchical Dictionary Type Backend

**Files:**
- Modify: `src/main/java/org/example/smartreview/module/system/entity/SysDictType.java`
- Modify: `src/main/java/org/example/smartreview/module/system/dto/DictTypeRequest.java`
- Modify: `src/main/java/org/example/smartreview/module/system/service/SysDictService.java`
- Modify: `src/main/java/org/example/smartreview/module/system/controller/SysDictController.java`
- Create: `src/main/resources/db/migration/V9__add_dict_type_parent.sql`
- Test: `src/test/java/org/example/smartreview/module/system/SystemModuleControllerTests.java`

- [x] Add failing MockMvc coverage for creating a child dictionary type with `parentId`, updating it, and querying by type code/name.
- [x] Add `parentId` to entity/request, include it in create/update copy, and add `POST /api/system/dicts/types/{parentId}/children`.
- [x] Add Flyway migration for `sys_dict_type.parent_id`.
- [x] Run `.\mvnw.cmd -Dtest=SystemModuleControllerTests test`.

### Task 2: User-Side Dictionary And Rule Page

**Files:**
- Modify: `frontend/src/api.js`
- Modify: `frontend/src/router.js`
- Modify: `frontend/src/layouts/UserLayout.vue`
- Create: `frontend/src/views/DictRuleManagementPage.vue`

- [x] Add `dictApi.createChildType(parentId, data)`.
- [x] Add route `/statistics/dict-rules`.
- [x] Enable the `统计分析与报表` submenu and add `字典与规则管理`.
- [x] Build the two-pane page with query form, tree table, pagination, add/add-child/edit/delete dialogs, and selected-type dictionary item panel.

### Task 3: Verification

**Files:**
- Verify backend and frontend build output.

- [x] Run `.\mvnw.cmd -Dtest=SystemModuleControllerTests test`.
- [x] Run `npm run build` in `frontend`.
