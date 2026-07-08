package org.example.smartreview.module.knowledge.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.example.smartreview.common.exception.BizException;
import org.example.smartreview.common.result.ResultCode;
import org.example.smartreview.infrastructure.parser.FilePreviewImage;
import org.example.smartreview.infrastructure.parser.FilePreviewImageService;
import org.example.smartreview.module.knowledge.dto.KnowledgeImportRow;
import org.example.smartreview.module.knowledge.dto.KnowledgeItemRequest;
import org.example.smartreview.module.knowledge.entity.KnowledgeItem;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 中文注释：KnowledgeExcelService 属于知识库与文档解析模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。 该模块为后续向量检索和 AI 问答提供知识来源、分块或定位数据。
 */
@Service
public class KnowledgeExcelService {

    public static final String[] HEADERS = {
            "知识条目ID",
            "文件ID",
            "文件名",
            "知识条目类型",
            "标题",
            "图纸编码",
            "图纸名称",
            "项目名称",
            "合同号",
            "版本",
            "发版日期",
            "专业代码",
            "专业名称",
            "系统编码",
            "来源库",
            "编写人",
            "关键词",
            "摘要",
            "状态",
            "文件预览"
    };

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final int PREVIEW_COLUMN_INDEX = 19;

    public byte[] exportItems(List<KnowledgeItem> items, Map<Long, String> fileNames, Map<Long, FilePreviewImage> previews) {
        // 中文注释：导出使用 XSSFWorkbook，是为了生成标准 .xlsx，兼容前端下载和用户再导入编辑。
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("知识条目");
            Row header = sheet.createRow(0);
            // 中文注释：表头固定顺序，导入时才能按列号稳定解析字段。
            for (int i = 0; i < HEADERS.length; i++) {
                header.createCell(i).setCellValue(HEADERS[i]);
            }

            for (int i = 0; i < items.size(); i++) {
                // 中文注释：先写元数据再插入预览图，避免图片锚点行号和数据行错位。
                writeItemRow(sheet.createRow(i + 1), items.get(i), fileNames);
                Long fileId = items.get(i).getFileId();
                insertPreview(workbook, sheet, i + 1, fileId == null ? null : previews.get(fileId));
            }
            for (int i = 0; i < HEADERS.length; i++) {
                // 中文注释：自动列宽让普通文本列可读，预览列会在后面单独固定宽度。
                sheet.autoSizeColumn(i);
            }
            sheet.setColumnWidth(PREVIEW_COLUMN_INDEX, 36 * 256);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new BizException(ResultCode.ERROR.getCode(), "Excel导出失败");
        }
    }

    public List<KnowledgeImportRow> parseImport(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "导入文件不能为空");
        }
        // 中文注释：导入只读第一个工作表，原因是导出模板只生成一个固定结构的 Sheet。
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            List<KnowledgeImportRow> rows = new ArrayList<>();
            DataFormatter formatter = new DataFormatter();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row excelRow = sheet.getRow(i);
                // 中文注释：跳过空行，避免用户在 Excel 末尾留下空白导致导入失败。
                if (excelRow == null || isBlankRow(excelRow, formatter)) {
                    continue;
                }
                rows.add(readRow(i + 1, excelRow, formatter));
            }
            return rows;
        } catch (IOException e) {
            throw new BizException(ResultCode.BAD_REQUEST.getCode(), "Excel读取失败");
        }
    }

    private void writeItemRow(Row row, KnowledgeItem item, Map<Long, String> fileNames) {
        // 中文注释：ID 写成字符串，避免 Excel 把长整型 ID 自动转成科学计数法。
        writeLong(row, 0, item.getId());
        writeLong(row, 1, item.getFileId());
        writeString(row, 2, item.getFileId() == null ? "" : fileNames.getOrDefault(item.getFileId(), ""));
        writeString(row, 3, item.getKnowledgeType());
        writeString(row, 4, item.getTitle());
        writeString(row, 5, item.getDrawingCode());
        writeString(row, 6, item.getDrawingName());
        writeString(row, 7, item.getProjectName());
        writeString(row, 8, item.getContractNo());
        writeString(row, 9, item.getVersion());
        writeString(row, 10, formatDate(item.getPublishDate()));
        writeString(row, 11, item.getProfessionalCode());
        writeString(row, 12, item.getDisciplineName());
        writeString(row, 13, item.getSystemCode());
        writeString(row, 14, item.getSystemSource());
        writeString(row, 15, item.getAuthor());
        writeString(row, 16, item.getKeywords());
        writeString(row, 17, item.getSummary());
        writeString(row, 18, item.getStatus() == null || item.getStatus() == 1 ? "启用" : "停用");
        writeString(row, PREVIEW_COLUMN_INDEX, item.getFileId() == null ? "" : "暂不支持预览");
    }

    private void insertPreview(Workbook workbook, Sheet sheet, int rowIndex, FilePreviewImage preview) {
        if (preview == null || preview.imageBytes() == null || preview.imageBytes().length == 0) {
            return;
        }
        // 中文注释：图片作为 Excel 内嵌对象插入，用户离线打开文件也能看到预览。
        int pictureIndex = workbook.addPicture(preview.imageBytes(), FilePreviewImageService.pictureType(preview.imageFormat()));
        CreationHelper helper = workbook.getCreationHelper();
        Drawing<?> drawing = sheet.createDrawingPatriarch();
        ClientAnchor anchor = helper.createClientAnchor();
        anchor.setCol1(PREVIEW_COLUMN_INDEX);
        anchor.setRow1(rowIndex);
        anchor.setCol2(PREVIEW_COLUMN_INDEX + 1);
        anchor.setRow2(rowIndex + 1);
        drawing.createPicture(anchor, pictureIndex);
        Row row = sheet.getRow(rowIndex);
        // 中文注释：提高行高是为了给预览图留空间，否则图片会压在单元格里难以查看。
        row.setHeightInPoints(120F);
        row.getCell(PREVIEW_COLUMN_INDEX).setCellValue("");
    }

    private KnowledgeImportRow readRow(int rowNumber, Row row, DataFormatter formatter) {
        // 中文注释：按固定列号读取，是因为导入模板和导出表头一一对应。
        KnowledgeItemRequest request = new KnowledgeItemRequest();
        request.setFileId(parseLong(cellText(row, 1, formatter)));
        request.setKnowledgeType(cellText(row, 3, formatter));
        request.setTitle(cellText(row, 4, formatter));
        request.setDrawingCode(cellText(row, 5, formatter));
        request.setDrawingName(cellText(row, 6, formatter));
        request.setProjectName(cellText(row, 7, formatter));
        request.setContractNo(cellText(row, 8, formatter));
        request.setVersion(cellText(row, 9, formatter));
        request.setPublishDate(parseDate(cellText(row, 10, formatter)));
        request.setProfessionalCode(cellText(row, 11, formatter));
        request.setDisciplineName(cellText(row, 12, formatter));
        request.setSystemCode(cellText(row, 13, formatter));
        request.setSystemSource(cellText(row, 14, formatter));
        request.setAuthor(cellText(row, 15, formatter));
        request.setKeywords(cellText(row, 16, formatter));
        request.setSummary(cellText(row, 17, formatter));
        request.setStatus(parseStatus(cellText(row, 18, formatter)));

        KnowledgeImportRow importRow = new KnowledgeImportRow();
        importRow.setRowNumber(rowNumber);
        importRow.setKnowledgeItemId(parseLong(cellText(row, 0, formatter)));
        importRow.setFileId(request.getFileId());
        importRow.setFileName(cellText(row, 2, formatter));
        importRow.setRequest(request);
        return importRow;
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        // 中文注释：判断整行是否空白时遍历全部模板列，避免只看第一列漏掉用户填了后续字段的行。
        for (int i = 0; i < HEADERS.length; i++) {
            if (StringUtils.hasText(cellText(row, i, formatter))) {
                return false;
            }
        }
        return true;
    }

    private String cellText(Row row, int index, DataFormatter formatter) {
        Cell cell = row.getCell(index);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private void writeLong(Row row, int index, Long value) {
        if (value != null) {
            row.createCell(index).setCellValue(String.valueOf(value));
        } else {
            row.createCell(index).setCellValue("");
        }
    }

    private void writeString(Row row, int index, String value) {
        row.createCell(index).setCellValue(value == null ? "" : value);
    }

    private Long parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            // 中文注释：兼容 Excel 把数字单元格格式化成 123.0 的情况。
            return Long.valueOf(value.replace(".0", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return LocalDate.parse(value, DATE_FORMATTER);
    }

    private Integer parseStatus(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        // 中文注释：状态同时兼容中文和数字，方便用户手工编辑导入模板。
        if ("启用".equals(value) || "1".equals(value)) {
            return 1;
        }
        if ("停用".equals(value) || "0".equals(value)) {
            return 0;
        }
        return 1;
    }

    private String formatDate(LocalDate date) {
        return date == null ? "" : DATE_FORMATTER.format(date);
    }
}
