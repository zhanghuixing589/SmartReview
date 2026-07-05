package org.example.smartreview.module.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.smartreview.infrastructure.parser.FilePreviewImage;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportRow;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.example.smartreview.module.knowledge.service.KnowledgeExcelService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class KnowledgeExcelServiceTests {

    private static final String XLSX_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final KnowledgeExcelService service = new KnowledgeExcelService();

    @Test
    void exportItemsWritesIdentityAndMetadataColumns() throws Exception {
        byte[] bytes = service.exportItems(List.of(item()), Map.of(88L, "循环水系统图.pdf"), Map.of());

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(0);
            Row row = sheet.getRow(1);

            assertThat(header.getCell(0).getStringCellValue()).isEqualTo("知识条目ID");
            assertThat(header.getCell(1).getStringCellValue()).isEqualTo("文件ID");
            assertThat(header.getCell(2).getStringCellValue()).isEqualTo("文件名");
            assertThat(row.getCell(0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(row.getCell(1).getCellType()).isEqualTo(CellType.STRING);
            assertThat(row.getCell(0).getStringCellValue()).isEqualTo("10");
            assertThat(row.getCell(1).getStringCellValue()).isEqualTo("88");
            assertThat(row.getCell(2).getStringCellValue()).isEqualTo("循环水系统图.pdf");
            assertThat(row.getCell(4).getStringCellValue()).isEqualTo("循环水系统图");
        }
    }

    @Test
    void exportItemsEmbedsFilePreviewImages() throws Exception {
        FilePreviewImage preview = new FilePreviewImage(88L, "循环水系统图.pdf", "png", singlePixelPng());

        byte[] bytes = service.exportItems(
                List.of(item()),
                Map.of(88L, "循环水系统图.pdf"),
                Map.of(88L, preview)
        );

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            XSSFSheet sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(19).getStringCellValue()).isEqualTo("文件预览");
            assertThat(sheet.getRow(1).getHeightInPoints()).isGreaterThan(80F);
            XSSFDrawing drawing = sheet.getDrawingPatriarch();
            assertThat(drawing).isNotNull();
            assertThat(drawing.getShapes()).isNotEmpty();
        }
    }

    @Test
    void exportItemsLeavesPreviewColumnBlankWhenItemHasNoFile() throws Exception {
        KnowledgeItem item = item();
        item.setFileId(null);

        byte[] bytes = service.exportItems(List.of(item), Map.of(), Map.of());

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(19).getStringCellValue()).isEqualTo("文件预览");
            assertThat(sheet.getRow(1).getCell(19).getStringCellValue()).isEmpty();
            assertThat(workbook.getAllPictures()).isEmpty();
        }
    }

    @Test
    void parseImportReadsRowsForMetadataBackfill() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "knowledge-items.xlsx",
                XLSX_TYPE,
                workbookBytes()
        );

        List<KnowledgeImportRow> rows = service.parseImport(file);

        assertThat(rows).hasSize(1);
        KnowledgeImportRow row = rows.get(0);
        assertThat(row.getRowNumber()).isEqualTo(2);
        assertThat(row.getKnowledgeItemId()).isEqualTo(10L);
        assertThat(row.getFileId()).isEqualTo(88L);
        assertThat(row.getFileName()).isEqualTo("循环水系统图.pdf");
        assertThat(row.getRequest().getKnowledgeType()).isEqualTo("drawing");
        assertThat(row.getRequest().getTitle()).isEqualTo("循环水系统图");
        assertThat(row.getRequest().getDrawingCode()).isEqualTo("P-100");
        assertThat(row.getRequest().getPublishDate()).isEqualTo(LocalDate.of(2026, 6, 1));
        assertThat(row.getRequest().getStatus()).isEqualTo(1);
    }

    private KnowledgeItem item() {
        KnowledgeItem item = new KnowledgeItem();
        item.setId(10L);
        item.setFileId(88L);
        item.setKnowledgeType("drawing");
        item.setTitle("循环水系统图");
        item.setDrawingCode("P-100");
        item.setDrawingName("循环水系统图");
        item.setProjectName("示范项目");
        item.setVersion("A");
        item.setPublishDate(LocalDate.of(2026, 6, 1));
        item.setProfessionalCode("HY");
        item.setAuthor("张工");
        item.setKeywords("循环水");
        item.setSummary("系统图");
        item.setStatus(1);
        return item;
    }

    private byte[] workbookBytes() throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("知识条目");
            Row header = sheet.createRow(0);
            String[] headers = KnowledgeExcelService.HEADERS;
            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue(10L);
            row.createCell(1).setCellValue(88L);
            row.createCell(2).setCellValue("循环水系统图.pdf");
            row.createCell(3).setCellValue("drawing");
            row.createCell(4).setCellValue("循环水系统图");
            row.createCell(5).setCellValue("P-100");
            row.createCell(6).setCellValue("循环水系统图");
            row.createCell(7).setCellValue("示范项目");
            row.createCell(8).setCellValue("HT-1");
            row.createCell(9).setCellValue("A");
            row.createCell(10).setCellValue("2026-06-01");
            row.createCell(11).setCellValue("HY");
            row.createCell(12).setCellValue("水工");
            row.createCell(13).setCellValue("SYS");
            row.createCell(14).setCellValue("图纸库");
            row.createCell(15).setCellValue("张工");
            row.createCell(16).setCellValue("循环水");
            row.createCell(17).setCellValue("系统图");
            row.createCell(18).setCellValue("启用");
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private byte[] singlePixelPng() {
        return new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
                0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE,
                0x00, 0x00, 0x00, 0x0C, 0x49, 0x44, 0x41, 0x54,
                0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0, 0x00, 0x00, 0x03,
                0x01, 0x01, 0x00, 0x18, (byte) 0xDD, (byte) 0x8D, (byte) 0xB0,
                0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
                (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };
    }
}
