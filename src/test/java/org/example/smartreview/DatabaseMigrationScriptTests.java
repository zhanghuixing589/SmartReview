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
