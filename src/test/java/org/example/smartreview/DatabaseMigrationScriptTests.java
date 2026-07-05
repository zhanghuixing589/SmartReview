package org.example.smartreview;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.HashSet;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class DatabaseMigrationScriptTests {

    @Test
    void initialMigrationDefinesCoreBusinessTables() throws Exception {
        var migration = new ClassPathResource("db/migration/V1__init_schema.sql");

        assertThat(migration.exists()).isTrue();

        var sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE sys_user")
                .contains("CREATE TABLE file_resource")
                .contains("CREATE TABLE knowledge_item")
                .contains("CREATE TABLE knowledge_chunk")
                .contains("CREATE TABLE ai_task")
                .contains("CREATE TABLE search_result")
                .contains("CREATE TABLE doc_review_task")
                .contains("CREATE TABLE doc_review_issue")
                .contains("CREATE TABLE sys_dict_type")
                .contains("CREATE TABLE sys_operation_log");
    }

    @Test
    void sysUserPasswordMigrationAddsPasswordColumn() throws Exception {
        var migration = new ClassPathResource("db/migration/V3__add_sys_user_password.sql");

        assertThat(migration.exists()).isTrue();

        var sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ALTER TABLE sys_user")
                .contains("ADD COLUMN password")
                .contains("VARCHAR(255)");
    }

    @Test
    void projectRolePermissionMigrationSeedsThreeRoles() throws Exception {
        var migration = new ClassPathResource("db/migration/V10__seed_project_roles_and_permissions.sql");

        assertThat(migration.exists()).isTrue();

        var sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("admin")
                .contains("business_admin")
                .contains("business_user")
                .doesNotContain("knowledge_admin")
                .doesNotContain("drawing_search_user")
                .doesNotContain("document_reviewer")
                .doesNotContain("rule_maintainer")
                .doesNotContain("readonly_auditor")
                .contains("drawingSearch")
                .contains("documentReview")
                .contains("knowledgeBase:items")
                .contains("statistics:dict-rules")
                .contains("audit:logs")
                .contains("document:review:use")
                .contains("drawing:search:use")
                .contains("knowledge:item:manage")
                .contains("rule:manage")
                .contains("audit:view")
                .contains("role_code IN ('admin')")
                .contains("role_code IN ('business_admin')")
                .contains("role_code IN ('business_user')");
    }

    @Test
    void projectRoleConsolidationMigrationRetiresOldRoles() throws Exception {
        var migration = new ClassPathResource("db/migration/V11__consolidate_project_roles_to_three.sql");

        assertThat(migration.exists()).isTrue();

        var sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("business_user")
                .contains("UPDATE sys_user")
                .contains("role_code IS NULL")
                .contains("'user'")
                .contains("drawing_search_user")
                .contains("document_reviewer")
                .contains("knowledge_admin")
                .contains("rule_maintainer")
                .contains("readonly_auditor")
                .contains("DELETE FROM sys_role")
                .contains("NOT IN ('admin', 'business_admin', 'business_user')");
    }

    @Test
    void indexesReferenceColumnsDeclaredInTheSameMigration() throws Exception {
        var migration = new ClassPathResource("db/migration/V1__init_schema.sql");
        var sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        var tableColumns = new HashMap<String, HashSet<String>>();
        var tablePattern = Pattern.compile("CREATE TABLE\\s+(\\w+)\\s*\\((.*?)\\);", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
        var tableMatcher = tablePattern.matcher(sql);

        while (tableMatcher.find()) {
            var tableName = tableMatcher.group(1);
            var columns = new HashSet<String>();
            for (String rawLine : tableMatcher.group(2).split("\\R")) {
                var line = rawLine.strip();
                if (line.isBlank() || line.startsWith("CONSTRAINT")) {
                    continue;
                }
                var columnName = line.split("\\s+", 2)[0].replace(",", "");
                columns.add(columnName);
            }
            tableColumns.put(tableName, columns);
        }

        var indexPattern = Pattern.compile("CREATE INDEX\\s+\\w+\\s+ON\\s+(\\w+)\\s*\\(([^)]+)\\);", Pattern.CASE_INSENSITIVE);
        var indexMatcher = indexPattern.matcher(sql);

        while (indexMatcher.find()) {
            var tableName = indexMatcher.group(1);
            var columns = tableColumns.get(tableName);
            assertThat(columns)
                    .as("index target table %s should be declared", tableName)
                    .isNotNull();
            for (String rawColumn : indexMatcher.group(2).split(",")) {
                var columnName = rawColumn.strip();
                assertThat(columns)
                        .as("index on %s should reference existing column %s", tableName, columnName)
                        .contains(columnName);
            }
        }
    }
}
