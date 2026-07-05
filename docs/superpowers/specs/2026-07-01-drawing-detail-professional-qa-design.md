# Drawing Detail and Professional QA Design

## Goal

Add a drawing detail workflow after drawing quick search. Users can click any result card to open an independent drawing detail route with a PDF preview on the left and drawing details plus professional QA on the right.

## Confirmed Decisions

- The drawing detail page is an independent route under the normal user app shell.
- PDF loading uses `knowledge_item.file_id -> file_resource.storage_url`. Missing files show a no-preview state while details and QA remain available.
- PDF preview uses `pdfjs-dist`, not browser embed, so the app can jump to pages and render highlight rectangles.
- Location data uses page number plus rectangle coordinates: `pageNo`, `x`, `y`, `width`, `height`, and optional `locateText`.
- Highlight and jump behavior only uses system-owned coordinates from existing chunk/location data. DeepSeek must not invent coordinates.
- The detail tab shows existing `knowledge_item` fields including system/source, drawing basics, professional info, version/time, status, author, keywords, and summary.
- Professional QA templates use dictionary code `prompt_zy`.
- Professional QA is asynchronous: submit returns task IDs, a background worker calls DeepSeek, and the frontend polls status.
- DeepSeek is called through `https://api.deepseek.com/chat/completions` with Bearer token from environment/config, model `deepseek-v4-pro`, and `stream=false`.
- DeepSeek responses are requested as JSON with `answer` and `locations`; parsing failure falls back to a plain-text answer.
- QA failures persist `failed` status and an error summary, while the frontend shows a generic retry message.

## Backend Design

Add drawing detail endpoints under `/api/drawing-search`:

- `GET /api/drawing-search/items/{knowledgeItemId}` returns drawing metadata and initial location references.
- `GET /api/drawing-search/items/{knowledgeItemId}/download` returns the original PDF as an attachment.
- `GET /api/drawing-search/professional-templates` returns active `prompt_zy` items.
- `POST /api/drawing-search/items/{knowledgeItemId}/qa` creates an `ai_task` and `drawing_qa_record`, starts a background DeepSeek call, and returns processing status.
- `GET /api/drawing-search/qa/{taskId}` polls a single QA task.

Add migration fields to `drawing_qa_record`:

- `answer_locations JSONB`
- `error_message TEXT`

DeepSeek context includes drawing metadata plus available `knowledge_chunk` text. If chunk locations exist, the backend exposes those as allowed references for answer locations.

## Frontend Design

Add a result-card click handler in `DrawingSearchPage.vue` to route to the detail page.

Add `DrawingDetailPage.vue`:

- Left pane: PDF.js renderer, no-preview state, page navigation, and highlight overlay.
- Right pane: Element Plus tabs for drawing details and professional QA.
- Drawing details tab: field grid plus download icon button.
- Professional QA tab: template picker, textarea input, send button, answer status display, failure message, and clickable location links.

## Error Handling

- Missing drawing or unauthorized access returns existing unified error handling.
- Missing PDF shows an inline no-preview state.
- DeepSeek timeout, authentication, rate limit, invalid response, or other call failures mark both task and QA record as `failed`.
- The frontend hides raw provider errors from ordinary users.

## Verification

- Backend focused tests cover detail, prompt_zy templates, QA submit, QA poll success, and failure payload shape.
- Frontend build must pass after adding `pdfjs-dist`.
- Existing drawing search tests should continue to pass.
