# Knowledge Management HomePage Design

## Context

`HomePage.vue` is the normal user landing page. It currently shows generic SmartReview cards and has garbled Chinese text. The product requirement document defines two high-priority user modules for this stage: knowledge base management and drawing intelligent quick search. Knowledge base management includes knowledge item CRUD, filtering by type/file/time, listing key metadata, deleting selected entries, exporting query results, batch importing metadata, batch importing files, previewing, editing item information, deleting, and downloading.

## Approved Scope

Implement the first usable slice of the knowledge base management module:

- Replace the `HomePage` cards with two module entries: `知识库管理` and `图纸智能快查`.
- Make `知识库管理` open a `知识条目管理` workspace in the same page.
- Implement knowledge item metadata CRUD through backend APIs.
- Keep export, batch metadata import, batch file import, preview, and download visible as disabled or message-backed affordances until the file/task subsystems are ready.
- Leave `图纸智能快查` as a clearly labeled module entry placeholder for a later dedicated workflow.

## Backend Design

Use the existing `knowledge_item` table and `KnowledgeItem` entity.

Add a `KnowledgeItemRequest` DTO with validated fields for metadata maintenance. Required fields are `knowledgeType` and `title`; optional fields include drawing code/name, project name, contract number, version, publish date, professional code, discipline name, system source, author, keywords, summary, effective status/date range, review status, status, and file id.

Expose REST endpoints under `/api/knowledge/items`:

- `GET /api/knowledge/items`: paginated list with `knowledgeType`, `keyword`, `startDate`, `endDate`, `pageNo`, and `pageSize`.
- `GET /api/knowledge/items/{id}`: item detail.
- `POST /api/knowledge/items`: create item metadata.
- `PUT /api/knowledge/items/{id}`: update item metadata.
- `DELETE /api/knowledge/items/{id}`: delete item.

Service behavior follows existing system module patterns: use MyBatis-Plus `ServiceImpl`, return `PageResult`, throw `BizException(ResultCode.KNOWLEDGE_NOT_FOUND)` when an item is missing, and default `status` to `1`.

## Frontend Design

Add `knowledgeApi` to `frontend/src/api.js` with list/detail/create/update/remove methods.

Rewrite `HomePage.vue` as a compact operational workspace:

- Top header: product name, current user, logout button.
- Module rail or card row: `知识库管理` active by default, `图纸智能快查` available as a placeholder.
- Knowledge toolbar: type select, keyword input, date range picker, query/reset buttons, and actions for add/import/export.
- Table: knowledge type, drawing code, title, project, version, publish date, professional code, author, status, and row actions.
- Dialog: item metadata form for create/edit.

Use Element Plus controls already present in the app. Preserve the current single-file HomePage structure rather than introducing routing.

## Verification

- Backend controller tests prove secured access and CRUD endpoint shape.
- Maven test run verifies Java compilation and controller behavior.
- Vite build verifies Vue syntax and bundling.
