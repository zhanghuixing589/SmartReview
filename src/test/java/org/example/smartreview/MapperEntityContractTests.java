package org.example.smartreview;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

class MapperEntityContractTests {

    @Test
    void mapperResultMapsReferenceExistingEntityProperties() throws Exception {
        var mapperRoot = Path.of("src/main/resources/mapper");
        var documentBuilderFactory = DocumentBuilderFactory.newInstance();
        documentBuilderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        documentBuilderFactory.setExpandEntityReferences(false);

        try (Stream<Path> paths = Files.walk(mapperRoot)) {
            var mapperFiles = paths
                    .filter(path -> path.toString().endsWith("Mapper.xml"))
                    .toList();

            assertThat(mapperFiles).isNotEmpty();

            for (Path mapperFile : mapperFiles) {
                var document = documentBuilderFactory.newDocumentBuilder().parse(mapperFile.toFile());
                var resultMaps = document.getElementsByTagName("resultMap");
                for (int i = 0; i < resultMaps.getLength(); i++) {
                    var resultMap = (Element) resultMaps.item(i);
                    var entityType = resultMap.getAttribute("type");
                    var entityClass = Class.forName(entityType);
                    var fieldNames = collectFieldNames(entityClass);

                    assertThat(fieldNames)
                            .as("%s should declare id property", entityType)
                            .contains("id");

                    var children = resultMap.getChildNodes();
                    for (int j = 0; j < children.getLength(); j++) {
                        if (!(children.item(j) instanceof Element child)) {
                            continue;
                        }
                        if (!Set.of("id", "result").contains(child.getTagName())) {
                            continue;
                        }
                        var property = child.getAttribute("property");
                        assertThat(fieldNames)
                                .as("%s property %s from %s", entityType, property, mapperFile)
                                .contains(property);
                    }
                }
            }
        }
    }

    private Set<String> collectFieldNames(Class<?> entityClass) {
        Set<String> fieldNames = new HashSet<>();
        var current = entityClass;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                fieldNames.add(field.getName());
            }
            current = current.getSuperclass();
        }
        return fieldNames;
    }
}
