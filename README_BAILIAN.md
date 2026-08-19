# SmartReview — AI Vector Search (Bailian)

此分支为向仓库添加阿里百炼（Bailian）向量化检索功能的实现，已改造为使用 pgvector-java 进行向量绑定（比字符串拼接更安全）：
- Bailian embeddings 客户端
- EmbeddingService 封装
- VectorStore 基于 PostgreSQL + pgvector（使用 pgvector-java）
- ingest / search HTTP API
- Flyway migration（固定维度 1024）

配置（示例，加入 src/main/resources/application.yml 或 环境变量）：

smart-review:
  bailian:
    base-url: https://{WorkspaceId}.{Region}.maas.aliyuncs.com/compatible-mode
    api-key: ${BAILIAN_API_KEY:}
    model: text-embedding-v4

数据库（本地测试示例）：
- 使用 docker-compose.pgvector.yml 启动带 pgvector 的 Postgres
- 配置 SPRING_DATASOURCE_URL / SPRING_DATASOURCE_USERNAME / SPRING_DATASOURCE_PASSWORD

运行（本地）示例：
1. 启动 Postgres (pgvector):
   docker-compose -f docker-compose.pgvector.yml up -d
2. 设置环境变量：
   export BAILIAN_API_KEY=你的百炼密钥
   export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/smartreview
   export SPRING_DATASOURCE_USERNAME=postgres
   export SPRING_DATASOURCE_PASSWORD=password
3. 启动应用：
   ./mvnw spring-boot:run

测试：
- Ingest:
  curl -X POST http://localhost:8080/api/ai/ingest \
    -H "Content-Type: application/json" \
    -d '{"text":"这是测试文本用于向量化","source":"test","doc_id":"doc1","chunk_idx":0}'

- Search:
  curl "http://localhost:8080/api/ai/search?q=测试&k=5"

注意：
- 已将向量列固定为 1024 维并添加为 Flyway migration（V1__create_documents_table.sql）。
- pgvector-java 依赖已加入 pom.xml（com.github.pgvector:pgvector）。
- 请不要将 BAILIAN_API_KEY 提交到仓库；将其放到环境变量或 secrets 中。
