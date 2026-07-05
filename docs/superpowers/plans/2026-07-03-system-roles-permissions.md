# System Roles Permissions Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Seed the seven project roles, bind them to business menus, return current-user permissions, and filter the front-end navigation by those permissions.

**Architecture:** Keep `sys_user.role_code` as the current primary role while using `sys_role`, `sys_menu`, and `sys_role_menu` as the permission source. Add a migration for role/menu seed data, a small DTO for `/api/auth/me`, and permission-aware menu rendering in `UserLayout.vue`.

**Tech Stack:** Spring Boot, MyBatis Plus, Flyway SQL migrations, Vue 3, Element Plus.

---

### Task 1: Seed Roles And Menu Permissions

**Files:**
- Test: `src/test/java/org/example/smartreview/DatabaseMigrationScriptTests.java`
- Create: `src/main/resources/db/migration/V10__seed_project_roles_and_permissions.sql`

- [ ] **Step 1: Write the failing migration test**

Add a test asserting that the V10 migration exists and contains all seven role codes plus key menu permission bindings.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\mvnw.cmd -Dtest=DatabaseMigrationScriptTests#projectRolePermissionMigrationSeedsSevenRoles test`
Expected: fail because `V10__seed_project_roles_and_permissions.sql` does not exist.

- [ ] **Step 3: Add the migration**

Seed roles: `admin`, `business_admin`, `knowledge_admin`, `drawing_search_user`, `document_reviewer`, `rule_maintainer`, `readonly_auditor`. Seed menus for welcome, drawing search, document review, knowledge base, rules/statistics, workflow, audit, and system management. Bind all menus to admin, broad business menus to business admin, focused menus to specialist roles, and read-only menus to readonly auditor.

- [ ] **Step 4: Run migration test**

Run: `.\mvnw.cmd -Dtest=DatabaseMigrationScriptTests#projectRolePermissionMigrationSeedsSevenRoles test`
Expected: pass.

### Task 2: Return Current User Permissions

**Files:**
- Test: `src/test/java/org/example/smartreview/module/system/SystemModuleControllerTests.java`
- Create: `src/main/java/org/example/smartreview/module/system/dto/CurrentUserResponse.java`
- Modify: `src/main/java/org/example/smartreview/module/system/service/SysUserService.java`
- Modify: `src/main/java/org/example/smartreview/module/system/controller/AuthController.java`

- [ ] **Step 1: Write failing controller test**

Extend `/api/auth/me` expectations so a mocked user with role `document_reviewer` returns `roleCode`, `permissionCodes`, and menu records.

- [ ] **Step 2: Run the failing test**

Run: `.\mvnw.cmd -Dtest=SystemModuleControllerTests#authenticatedUserCanGetCurrentUserWithPermissions test`
Expected: fail because `/api/auth/me` still returns `SysUser`.

- [ ] **Step 3: Implement DTO and service method**

Add `CurrentUserResponse`, inject role/menu mappers into `SysUserService`, and build permissions from active role menus. Keep a fallback system permission for `admin`.

- [ ] **Step 4: Run controller test**

Run: `.\mvnw.cmd -Dtest=SystemModuleControllerTests#authenticatedUserCanGetCurrentUserWithPermissions test`
Expected: pass.

### Task 3: Filter Front-End Navigation

**Files:**
- Modify: `frontend/src/layouts/UserLayout.vue`
- Modify: `frontend/src/router.js`

- [ ] **Step 1: Make document review routable**

Enable `/documentReview` as a placeholder route if the concrete page is not implemented yet, so the granted menu is visible and clickable.

- [ ] **Step 2: Add permission-aware menu config**

Render menu items from a config array using `userInfo.permissionCodes`; always allow admin.

- [ ] **Step 3: Build front-end**

Run: `cd frontend; npm run build`
Expected: pass.

### Task 4: Full Verification

- [ ] Run backend focused tests:

`.\mvnw.cmd -Dtest=DatabaseMigrationScriptTests,SystemModuleControllerTests test`

- [ ] Run front-end build:

`cd frontend; npm run build`

- [ ] Summarize changed files and any remaining gaps.
