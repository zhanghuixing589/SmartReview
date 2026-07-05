# Knowledge Import Export Preview Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement knowledge export, metadata import, batch file import, and preview for the normal user knowledge workspace.

**Architecture:** Keep the feature inside the existing knowledge module. Add focused DTOs plus an Excel service for workbook IO, extend `KnowledgeItemService` for batch file and preview orchestration, and wire `HomePage.vue` dialogs to the new endpoints.

**Tech Stack:** Spring Boot 3, MyBatis-Plus, Apache POI, Vue 3, Element Plus, Axios.

---

## File Structure

- Create `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgeImportResult.java`: import and batch-upload summary DTO.
- Create `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgeFileUploadResult.java`: per-file upload result DTO.
- Create `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgePreviewResource.java`: preview response metadata.
- Create `src/main/java/org/example/smartreview/module/knowledge/service/KnowledgeExcelService.java`: export and import `.xlsx` files.
- Modify `src/main/java/org/example/smartreview/module/knowledge/service/KnowledgeItemService.java`: add query helper, batch upload, import update, and preview resource lookup.
- Modify `src/main/java/org/example/smartreview/module/knowledge/controller/KnowledgeItemController.java`: add export, import, batch-files, and preview endpoints.
- Modify `frontend/src/api.js`: add export/import/batch/preview API helpers.
- Modify `frontend/src/components/HomePage.vue`: replace pending messages with dialogs and download/upload flows.
- Modify `src/test/java/org/example/smartreview/module/knowledge/KnowledgeItemControllerTests.java`: controller endpoint tests.
- Create `src/test/java/org/example/smartreview/module/knowledge/KnowledgeExcelServiceTests.java`: workbook export/import tests.
- Update `设计方案.md` and `问题与解决.md` after implementation and verification.

### Task 1: Backend DTOs And Controller Shape

**Files:**
- Create: `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgeImportResult.java`
- Create: `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgeFileUploadResult.java`
- Create: `src/main/java/org/example/smartreview/module/knowledge/dto/KnowledgePreviewResource.java`
- Modify: `src/main/java/org/example/smartreview/module/knowledge/controller/KnowledgeItemController.java`
- Test: `src/test/java/org/example/smartreview/module/knowledge/KnowledgeItemControllerTests.java`

- [ ] **Step 1: Write failing controller tests**

Add tests that call:

```java
get("/api/knowledge/items/export").header(HttpHeaders.AUTHORIZATION, bearerToken())
multipart("/api/knowledge/items/import").file(excelFile).header(HttpHeaders.AUTHORIZATION, bearerToken())
multipart("/api/knowledge/items/batch-files").file(file1).file(file2).param("knowledgeType", "drawing").header(HttpHeaders.AUTHORIZATION, bearerToken())
get("/api/knowledge/items/10/preview").header(HttpHeaders.AUTHORIZATION, bearerToken())
```

Expected mocked service methods:

```java
when(knowledgeItemService.exportItems(any(), any(), any(), any())).thenReturn(new byte[] {1, 2, 3});
when(knowledgeItemService.importItems(any())).thenReturn(KnowledgeImportResult.success(1, 0, List.of()));
when(knowledgeItemService.batchUploadFiles(eq("drawing"), any())).thenReturn(List.of(KnowledgeFileUploadResult.success("a.pdf", "pdf", 100L, 10L, 20L)));
when(knowledgeItemService.previewItemFile(10L)).thenReturn(KnowledgePreviewResource.of("a.pdf", "application/pdf", new ByteArrayResource(new byte[] {1})));
```

- [ ] **Step 2: Run failing test**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests test`

Expected: compile failure because DTOs and service/controller methods do not exist.

- [ ] **Step 3: Add DTOs and endpoint signatures**

Implement DTOs with Lombok `@Data` and static factory methods for success/failure rows.

- [ ] **Step 4: Run test**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests test`

Expected: controller tests pass.

### Task 2: Excel Export And Import Service

**Files:**
- Create: `src/main/java/org/example/smartreview/module/knowledge/service/KnowledgeExcelService.java`
- Test: `src/test/java/org/example/smartreview/module/knowledge/KnowledgeExcelServiceTests.java`

- [ ] **Step 1: Write failing Excel tests**

Test export headers and import parsing:

```java
List<KnowledgeItem> items = List.of(itemWithFile(10L, 88L, "循环水系统图"));
byte[] workbook = service.exportItems(items, Map.of(88L, "循环水系统图.pdf"));
List<KnowledgeItemRequest> rows = service.parseImport(new MockMultipartFile("file", "items.xlsx", EXCEL_TYPE, workbook));
assertThat(rows.get(0).getTitle()).isEqualTo("循环水系统图");
```

- [ ] **Step 2: Run failing test**

Run: `.\mvnw.cmd -Dtest=KnowledgeExcelServiceTests test`

Expected: compile failure because `KnowledgeExcelService` does not exist.

- [ ] **Step 3: Implement Apache POI workbook IO**

Use `XSSFWorkbook`, fixed headers from the spec, `DataFormatter`, and `DateTimeFormatter.ISO_LOCAL_DATE`.

- [ ] **Step 4: Run test**

Run: `.\mvnw.cmd -Dtest=KnowledgeExcelServiceTests test`

Expected: pass.

### Task 3: Backend Service Behavior

**Files:**
- Modify: `src/main/java/org/example/smartreview/module/knowledge/service/KnowledgeItemService.java`
- Modify: `src/main/java/org/example/smartreview/module/file/service/FileResourceService.java`
- Test: `src/test/java/org/example/smartreview/module/knowledge/KnowledgeItemControllerTests.java`

- [ ] **Step 1: Extend service with export/import/batch/preview methods**

Add methods:

```java
public byte[] exportItems(String knowledgeType, String keyword, LocalDate startDate, LocalDate endDate)
public KnowledgeImportResult importItems(MultipartFile file)
public List<KnowledgeFileUploadResult> batchUploadFiles(String knowledgeType, MultipartFile[] files)
public KnowledgePreviewResource previewItemFile(Long id)
```

- [ ] **Step 2: Implement batch upload using existing single-file storage helper**

For each file, store `FileResource`, create placeholder `KnowledgeItem`, and return one result row.

- [ ] **Step 3: Implement import matching**

Parse Excel rows, match by item id first, then file id, then original file name, update matched rows, and collect failures.

- [ ] **Step 4: Implement preview resource lookup**

Load `KnowledgeItem`, load `FileResource`, resolve path under `data/uploads/knowledge`, and allow pdf/image/text media types.

- [ ] **Step 5: Run backend tests**

Run: `.\mvnw.cmd -Dtest=KnowledgeItemControllerTests,KnowledgeExcelServiceTests test`

Expected: pass.

### Task 4: Frontend API And UI

**Files:**
- Modify: `frontend/src/api.js`
- Modify: `frontend/src/components/HomePage.vue`

- [ ] **Step 1: Add API helpers**

Add:

```js
exportItems(params) { return http.get('/knowledge/items/export', { params, responseType: 'blob' }) }
importItems(data) { return http.post('/knowledge/items/import', data) }
batchUploadFiles(data, onUploadProgress) { return http.post('/knowledge/items/batch-files', data, { onUploadProgress }) }
previewUrl(id) { return `/api/knowledge/items/${id}/preview` }
```

- [ ] **Step 2: Add export click handler**

Build current query params, download the blob as `knowledge-items.xlsx`.

- [ ] **Step 3: Add metadata import upload**

Use hidden `<input type="file" accept=".xlsx">`, upload selected workbook, show success/failure counts, refresh table.

- [ ] **Step 4: Add batch file dialogs**

Add type selection dialog and upload progress dialog with table columns: 文件名, 文件格式, 上传时间, 上传进度, 上传状态.

- [ ] **Step 5: Add preview dialog**

Use iframe for PDF, img for images, pre for text, unsupported message otherwise.

- [ ] **Step 6: Run frontend build**

Run: `npm run build`

Expected: Vite build exits 0.

### Task 5: Documentation And Verification

**Files:**
- Modify: `设计方案.md`
- Modify: `问题与解决.md`

- [ ] **Step 1: Update design doc**

Append a `2026-07-01 知识库导入导出与预览` section with endpoints, Excel columns, and UX flow.

- [ ] **Step 2: Update issue log if fixes uncovered**

If implementation reveals concrete bugs, add symptom/cause/solution/verification notes to `问题与解决.md`.

- [ ] **Step 3: Run final verification**

Run:

```powershell
.\mvnw.cmd test
cd frontend
npm run build
```

Expected: backend tests pass and frontend build exits 0.
