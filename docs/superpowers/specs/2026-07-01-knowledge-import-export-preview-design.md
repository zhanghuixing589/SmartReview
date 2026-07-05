# Knowledge Import Export Preview Design

## Goal

Implement the remaining knowledge base actions on the knowledge item management page: export, batch import item metadata, batch import files, and file preview.

The key workflow is:

1. A user clicks `批量导入文件`, chooses an existing knowledge item type, and uploads multiple files.
2. The system uploads files first and shows per-file progress and result rows.
3. The user clicks `保存`; the system creates one knowledge item for each uploaded, successful, undeleted file.
4. The user clicks `导出` to download an `.xlsx` workbook containing the current query result.
5. The user fills item metadata in Excel.
6. The user clicks `批量导入条目信息` and uploads the workbook.
7. The system updates existing knowledge items by `knowledge_item.id`.

## Scope

### Included

- Export current query results to `.xlsx`.
- Batch import knowledge item metadata from `.xlsx`.
- Batch upload multiple files after choosing a knowledge item type.
- Show per-file upload rows with file name, format, upload time, upload status, failure reason, and progress.
- Create knowledge items only after the user saves the upload result.
- Preview supported file types for rows with a bound file.
- Record operation logs for metadata import and batch file import.

### Excluded

- Batch file parsing and vector indexing.
- DWG/DWF/DGN online conversion.
- Office document to PDF conversion.
- Background resumable upload.

## Data Model And Matching

`knowledge_item.id` is the only matching key for batch metadata import.

`knowledge_item.file_id` is an optional file association field. It may be null for knowledge items that have no uploaded file. Metadata import must not use `file_id` or file name as fallback matching keys.

Batch file import creates records only for uploaded files that are successful, not deleted, and saved by the user:

- `file_resource` row with file metadata and local storage path.
- `knowledge_item` row with:
  - `file_id` set to the uploaded file id.
  - `knowledge_type` set from the selected type dialog.
  - `title` initially set to the file name without extension.
  - `status` set to disabled.

If the user cancels or closes the upload dialog before saving, no knowledge item is created. Uploaded temporary files are marked abandoned and cleaned by a background policy.

## Excel Export And Import

Export and import use `.xlsx` only. Long numeric IDs such as `knowledge_item.id` and `file_id` must be written as text to avoid Excel scientific notation.

Exported identity columns:

- `知识条目ID`: protected/read-only in the workbook, maps to `knowledge_item.id`, required for import matching.
- `文件ID`: maps to `knowledge_item.file_id`, may be empty, used only as file association information.
- `文件名`: display/reference only, not a matching key.

Header order:

1. 知识条目ID
2. 文件ID
3. 文件名
4. 知识条目类型
5. 标题
6. 图纸编码
7. 图纸名称
8. 项目名称
9. 版本
10. 发版日期
11. 专业代码
12. 编写人
13. 关键词
14. 摘要
15. 状态

Required metadata fields:

- 知识条目类型
- 标题
- 图纸编码
- 版本
- 关键词

Import rules:

- Rows are validated independently. Successful rows are updated; failed rows are skipped.
- `知识条目ID` empty, nonexistent, duplicated in the same import file, or unauthorized for the current user causes the row to fail.
- `知识条目类型` must already exist in the system. The import does not create new types.
- Empty cells mean no update to the existing database value.
- `<CLEAR>` clears a non-required field. Using `<CLEAR>` on a required field fails the row.
- `file_id` may be empty. If non-empty but no file record exists, update metadata and add a warning that the file association is missing or expired.
- `状态` accepts `启用`, `停用`, `1`, and `0`.
- If a row sets status to enabled, all required fields must be complete and valid; otherwise the row fails with `必填信息未完善，无法启用`.
- Import completion shows total, success, and failure counts.
- The system provides a result workbook based on the uploaded rows with appended `导入状态` and `失败原因` columns.

Keyword rules:

- Keywords must be English terms separated by English commas.
- Allowed characters inside a keyword: letters, numbers, spaces, hyphen `-`, underscore `_`.
- Chinese characters, Chinese punctuation, and empty keywords are invalid.

## Batch File Import UX

Type selection:

- `批量导入文件` opens a knowledge item type selection dialog.
- The type must be selected from existing system types.
- Manual type input or type creation is not supported.
- Without a valid type, or without create permission for that type, `上传文件` is disabled or shows `无权限新增该类型知识条目`.

File picker and upload dialog:

- Clicking `上传文件` opens the system file picker directly.
- After the user selects one or more files, the type dialog closes and the upload dialog opens.
- Each selected file is uploaded and shown as an independent row.
- Same-name files are allowed and handled independently. If file name, size, and last modified time are identical, the frontend may warn about a possible duplicate but must not block it.

Supported file rules:

- Supported formats: `pdf`, `doc/docx`, `xls/xlsx`, `ppt/pptx`, `txt`, `jpg/png`, `dwg`.
- Max size per file: `200MB`.
- Max files per batch: `50`.
- Unsupported formats, oversized files, or over-limit selections are blocked before upload and shown with failure reasons.

Upload dialog columns:

- 文件名
- 文件格式: extension only, such as `pdf`, `docx`, `dwg`.
- 上传时间: upload completion time; for failures, failure time; for uploading rows, empty or `上传中`.
- 上传进度: per-file percentage.
- 上传状态
- 失败原因

Upload status values:

- `待上传`
- `上传中`
- `上传成功`
- `上传失败`
- `已删除`

Status colors:

- `上传成功`: green
- `上传失败`: red

Before saving:

- `保存` is disabled while any file is `待上传` or `上传中`.
- The user may delete files before saving.
- Deleting a successfully uploaded but unsaved file excludes it from import and deletes or abandons the temporary file record.
- Deleting a failed file removes it from the current list only.

Saving:

- Clicking `保存` creates knowledge items only for successful, undeleted files.
- Failed uploads do not create file records or knowledge items.
- Knowledge item creation is handled per file. One creation failure does not roll back other successful creations.
- On full success, show `文件导入成功！`.
- On partial success, show `部分文件导入成功，失败文件请查看上传结果。`.
- On full failure, show `文件导入失败，请查看失败原因。`.
- If at least one knowledge item is created, close the dialog, return to the knowledge item management page, and refresh the list.
- If all files fail, keep the upload dialog open.

## Backend API

All endpoints stay under `/api/knowledge/items`.

- `GET /export`
  - Query params match the list endpoint: `knowledgeType`, `keyword`, `startDate`, `endDate`.
  - Response is an `.xlsx` file.
- `POST /import`
  - Multipart field: `file`.
  - Response includes import summary, row messages, warnings, and result workbook location or download endpoint.
- `POST /batch-files`
  - Starts upload for selected files and returns one upload result per file.
- `POST /batch-files/save`
  - Saves successful, undeleted upload results as knowledge items.
  - Response includes create success count, failure count, and row messages.
- `GET /{id}/preview`
  - Returns inline file content for supported file types.
  - Unsupported file types return a business error message.

## Permissions And Logs

Metadata import must validate update permission per `knowledge_item.id`. Unauthorized rows fail with `无权限更新该知识条目`.

Batch file import must validate create permission for the selected knowledge item type before upload.

Metadata import operation logs include:

- Import user
- Import time
- Import file name
- Total rows
- Success count
- Failure count
- Failure reason summary

Batch file import operation logs include:

- Operator
- Operation time
- Selected knowledge item type
- Total files
- Upload success count
- Upload failure count
- Knowledge item create success count
- Knowledge item create failure count
- Failure reason summary

## Preview

`预览` opens a dialog.

- PDF, image, and text files render inline.
- Unsupported formats show file metadata and a clear unsupported preview message.
- Rows without `fileId` show a no-preview state.

## Testing

- Backend controller tests cover authenticated export, metadata import, batch file upload, batch file save, and preview endpoint shape.
- Service-level tests cover Excel import/export behavior, `knowledge_item.id` matching, empty `file_id`, keyword validation, `<CLEAR>`, status validation, and partial-success behavior.
- Frontend verification uses `npm run build`.
- Full backend verification uses `.\mvnw.cmd test`.
