from pathlib import Path
import sys

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Pt, Inches


def set_run_font(run, size=10.5, bold=False):
    run.font.name = "Microsoft YaHei"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Microsoft YaHei")
    run.font.size = Pt(size)
    run.bold = bold


def set_para_font(paragraph, size=10.5):
    for run in paragraph.runs:
        set_run_font(run, size=size)


def add_heading(doc, text, level=1):
    style_name = f"Heading {level}"
    if style_name not in {style.name for style in doc.styles}:
        style_name = "Heading 2" if "Heading 2" in {style.name for style in doc.styles} else None
    paragraph = doc.add_paragraph(text, style=style_name) if style_name else doc.add_paragraph(text)
    set_para_font(paragraph, size=14 if level == 1 else 12)
    return paragraph


def add_para(doc, text, size=10.5, bold_prefix=None):
    paragraph = doc.add_paragraph()
    if bold_prefix and text.startswith(bold_prefix):
        r1 = paragraph.add_run(bold_prefix)
        set_run_font(r1, size=size, bold=True)
        r2 = paragraph.add_run(text[len(bold_prefix):])
        set_run_font(r2, size=size)
    else:
        run = paragraph.add_run(text)
        set_run_font(run, size=size)
    paragraph.paragraph_format.space_after = Pt(4)
    paragraph.paragraph_format.line_spacing = 1.15
    return paragraph


def shade_cell(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), fill)
    tc_pr.append(shd)


def set_cell_text(cell, text, bold=False, size=9):
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run(text)
    set_run_font(run, size=size, bold=bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def add_table(doc, headers, rows, widths=None):
    table = doc.add_table(rows=1, cols=len(headers))
    try:
        table.style = "Table Grid"
    except KeyError:
        pass
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    header_cells = table.rows[0].cells
    for idx, header in enumerate(headers):
        set_cell_text(header_cells[idx], header, bold=True, size=9)
        shade_cell(header_cells[idx], "D9EAF7")
    for row in rows:
        cells = table.add_row().cells
        for idx, value in enumerate(row):
            set_cell_text(cells[idx], value, size=8.5)
    if widths:
        for row in table.rows:
            for idx, width in enumerate(widths):
                row.cells[idx].width = Inches(width)
    doc.add_paragraph()
    return table


def add_db_supplement(doc):
    doc.add_page_break()
    add_heading(doc, "十、补充设计：工程化落地缺口", 1)
    add_para(
        doc,
        "本章节用于补齐前期可行性分析中识别出的数据库设计缺口，重点支撑向量检索、PDF高亮定位、AI任务可追溯、审查规则版本化、权限审计和统计口径。"
    )
    add_para(
        doc,
        "补充原则：现有15张表作为业务主干保留不变；新增表负责工程化过程数据，避免把解析、向量、模型调用、规则执行证据全部堆入主业务表。"
    )

    add_heading(doc, "10.1 现有表字段补充建议", 2)
    add_table(
        doc,
        ["现有表", "建议补充字段", "补充目的"],
        [
            ["file_resource", "business_type、source_type、security_level、version_no、parent_file_id、deleted_flag", "区分图纸、规范、依据文件、被审文件、报告文件；支持版本、密级、逻辑删除和文件替换。"],
            ["knowledge_item", "discipline_name、system_code、effective_status、effective_date、expire_date、review_status", "支撑专业、系统来源、生效状态和知识条目审核。"],
            ["knowledge_chunk", "chunk_hash、token_count、extract_confidence、source_parser、indexed_status", "支撑去重、重建索引、解析质量评估和向量入库状态。"],
            ["chunk_location", "coordinate_system、page_width、page_height、polygon、bbox_source", "明确坐标体系，支撑PDF预览器稳定高亮和多边形区域定位。"],
            ["ai_task", "progress、cancel_flag、callback_url、model_provider、model_name、prompt_version、retry_count、token_usage", "支撑轮询进度、中止任务、模型调用统计、失败重试和Prompt追溯。"],
            ["doc_review_issue", "rule_id、rule_version、basis_file_id、basis_page、basis_bbox、confidence_score、confirm_status", "保留审查证据链，支持人工确认、误报复核和规则版本追溯。"],
            ["review_rule", "rule_version、rule_source、rule_scope、rule_expression、prompt_template_id、effective_status", "支持规则版本化、规则引擎表达式和LLM提示词模板绑定。"],
            ["system_usage_record", "task_type、model_name、token_input、token_output、cost_amount、success_flag", "形成统一统计口径，支撑模型调用、成本和成功率分析。"],
            ["sys_operation_log", "request_id、module_code、operation_type、ip、user_agent、before_data、after_data", "满足审计追溯、异常定位和关键数据变更留痕。"],
        ],
        widths=[1.5, 2.8, 3.0],
    )

    add_heading(doc, "10.2 新增表设计", 2)
    add_para(doc, "以下新增表建议纳入后续数据库详细设计。字段类型可根据实际数据库选型微调；若采用PostgreSQL，json/jsonb和向量扩展字段可进一步细化。")

    new_tables = [
        ("document_parse_job（文件解析任务表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["file_id", "bigint", "文件ID"],
            ["parse_type", "varchar(50)", "解析类型：ocr/layout/table/dwg_convert"],
            ["parser_name", "varchar(100)", "解析器名称"],
            ["parser_version", "varchar(50)", "解析器版本"],
            ["status", "varchar(20)", "pending/processing/success/failed"],
            ["progress", "int", "解析进度"],
            ["start_time", "datetime", "开始时间"],
            ["end_time", "datetime", "结束时间"],
            ["error_message", "text", "失败原因"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("document_page（文档页信息表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["file_id", "bigint", "文件ID"],
            ["page_no", "int", "页码"],
            ["page_width", "decimal(10,2)", "页面宽度"],
            ["page_height", "decimal(10,2)", "页面高度"],
            ["image_url", "varchar(500)", "页图片或渲染图存储路径"],
            ["ocr_text", "longtext", "本页OCR全文"],
            ["ocr_confidence", "decimal(5,2)", "OCR平均置信度"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("document_page_block（页面文本/图元块表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["page_id", "bigint", "文档页ID"],
            ["block_type", "varchar(50)", "text/table/image/mark/annotation"],
            ["block_text", "text", "块文本"],
            ["bbox", "json", "坐标框"],
            ["polygon", "json", "多边形坐标"],
            ["confidence", "decimal(5,2)", "识别置信度"],
            ["sort_no", "int", "阅读顺序"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("chunk_embedding（内容块向量表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["chunk_id", "bigint", "知识内容块ID"],
            ["embedding_model", "varchar(100)", "向量模型名称"],
            ["embedding_version", "varchar(50)", "向量模型版本"],
            ["vector_store", "varchar(50)", "向量库：Milvus/pgvector等"],
            ["vector_id", "varchar(128)", "向量库主键"],
            ["dimension", "int", "向量维度"],
            ["content_hash", "varchar(64)", "分块内容Hash"],
            ["indexed_status", "varchar(20)", "索引状态"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("model_call_log（模型调用日志表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["task_id", "bigint", "AI任务ID"],
            ["call_type", "varchar(50)", "ocr/embedding/rerank/llm"],
            ["provider", "varchar(100)", "模型供应商"],
            ["model_name", "varchar(100)", "模型名称"],
            ["prompt_version", "varchar(50)", "Prompt版本"],
            ["input_tokens", "int", "输入Token"],
            ["output_tokens", "int", "输出Token"],
            ["latency_ms", "bigint", "耗时"],
            ["success_flag", "tinyint", "是否成功"],
            ["error_message", "text", "错误信息"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("review_rule_version（审查规则版本表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["rule_id", "bigint", "规则ID"],
            ["rule_version", "varchar(50)", "规则版本"],
            ["rule_content", "text", "规则内容快照"],
            ["rule_expression", "text", "规则引擎表达式"],
            ["prompt_template", "text", "LLM审查提示词"],
            ["effective_status", "varchar(20)", "draft/effective/disabled"],
            ["effective_at", "datetime", "生效时间"],
            ["created_by", "bigint", "创建人"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("review_evidence_location（审查证据定位表）", [
            ["字段", "类型", "说明"],
            ["id", "bigint", "主键"],
            ["issue_id", "bigint", "审查问题ID"],
            ["file_id", "bigint", "证据所在文件"],
            ["evidence_role", "varchar(50)", "review_file/basis_file/history_case"],
            ["page_no", "int", "页码"],
            ["locate_text", "varchar(1000)", "证据文本"],
            ["bbox", "json", "证据坐标"],
            ["confidence_score", "decimal(5,2)", "定位置信度"],
            ["created_at", "datetime", "创建时间"],
        ]),
        ("sys_role / sys_menu / sys_user_role（权限补充表）", [
            ["字段", "类型", "说明"],
            ["sys_role", "-", "角色表：id、role_code、role_name、status、created_at"],
            ["sys_menu", "-", "菜单表：id、parent_id、menu_code、menu_name、permission_code、sort_no"],
            ["sys_user_role", "-", "用户角色关系：id、user_id、role_id"],
            ["sys_role_menu", "-", "角色菜单关系：id、role_id、menu_id"],
            ["说明", "-", "如系统涉及密级或部门隔离，还应补充数据权限范围字段或独立数据权限表。"],
        ]),
    ]
    for title, rows in new_tables:
        add_heading(doc, title, 3)
        add_table(doc, rows[0], rows[1:], widths=[1.8, 1.8, 3.4])

    add_heading(doc, "10.3 索引与约束建议", 2)
    add_table(
        doc,
        ["对象", "建议", "目的"],
        [
            ["file_resource", "file_md5唯一索引或联合索引：file_md5 + business_type", "避免重复上传，支持同一文件在不同业务场景复用。"],
            ["knowledge_chunk", "knowledge_item_id + page_no + sort_no索引", "提高按文档页重建上下文的效率。"],
            ["chunk_embedding", "chunk_id + embedding_model唯一约束；vector_id索引", "防止同一分块重复向量化，便于向量库回查。"],
            ["ai_task", "task_no唯一索引；task_type + status + created_at索引", "支撑任务轮询、后台调度和历史查询。"],
            ["doc_review_issue", "review_task_id + issue_type + issue_level索引", "支撑审查结果筛选和质量分析。"],
            ["model_call_log", "task_id + call_type索引；created_at索引", "支撑模型调用链路追踪和成本统计。"],
        ],
        widths=[1.8, 2.8, 2.8],
    )


def add_analysis_supplement(doc):
    doc.add_page_break()
    add_heading(doc, "十、补充：缺口修正后的可行性边界", 1)
    add_para(doc, "结合数据库补充设计后，本项目在技术路线和数据模型上具备可落地基础，但仍不建议一次性按完整需求交付。正确策略是先验证图纸检索、定位和单图纸问答闭环，再逐步扩展到文档审查、知识库沉淀和统计分析。")

    add_heading(doc, "10.1 总体可行性结论", 2)
    add_table(
        doc,
        ["维度", "结论", "说明"],
        [
            ["产品价值", "可行", "图纸快查、文档审查和知识沉淀都对应明确业务痛点，适合工程类高文档密度场景。"],
            ["技术路线", "可行但有难点", "OCR、RAG、向量检索、规则引擎和LLM可以组合实现，但图纸定位和一致性审查需要样本验证。"],
            ["数据库设计", "需补齐后可行", "补充解析任务、页面块、向量索引、模型日志、规则版本和证据定位后，数据链路基本完整。"],
            ["一期交付", "建议收敛", "一期只做图纸上传、解析、检索、定位、单图纸问答和基础后台管理。"],
            ["完整交付", "高风险", "全文一致性审查、冲突检测和自动质量建议不宜作为一期强承诺。"],
        ],
        widths=[1.5, 1.5, 4.4],
    )

    add_heading(doc, "10.2 必须控制的实现边界", 2)
    add_table(
        doc,
        ["边界项", "建议边界", "原因"],
        [
            ["图纸格式", "一期优先支持PDF；DWG可先通过转换流程进入PDF", "直接解析CAD/DWG复杂度高，PDF闭环更适合快速验证。"],
            ["图纸定位", "一期支持页码+矩形高亮；多区域、多边形定位放到增强版本", "避免定位算法成为MVP阻塞点。"],
            ["文档审查", "先做格式、引用、规则匹配；复杂语义冲突作为二期能力", "冲突检测涉及实体抽取、关系建模和推理，误报成本高。"],
            ["准确率指标", "先以人工评测集统计，不在需求阶段承诺固定准确率", "不同图纸质量、扫描清晰度和专业语料会显著影响结果。"],
            ["模型能力", "所有LLM结论保留证据文本、页码、坐标和置信度", "便于专家复核，降低幻觉和不可解释风险。"],
        ],
        widths=[1.5, 2.4, 3.5],
    )

    add_heading(doc, "10.3 分阶段验收指标建议", 2)
    add_table(
        doc,
        ["阶段", "核心功能", "建议验收指标"],
        [
            ["MVP / Phase 1", "图纸上传、OCR解析、分块、向量检索、图纸快查、单图纸问答", "Top10命中率、平均检索耗时、定位可点击率、OCR可用率、问答证据引用率。"],
            ["Phase 2", "文档智能审查、依据文件比对、报告导出", "问题识别准确率、误报率、漏报率、人工复核节省时间、报告生成成功率。"],
            ["Phase 3", "知识库管理、规则库版本化、案例沉淀", "知识条目完整率、规则版本追溯率、索引重建成功率、专家修订闭环率。"],
            ["Phase 4", "统计分析、审查质量分析、模型成本分析", "统计口径一致性、模型调用成功率、平均成本、质量问题趋势可解释性。"],
        ],
        widths=[1.5, 2.4, 3.5],
    )

    add_heading(doc, "10.4 主要风险与缓解措施", 2)
    add_table(
        doc,
        ["风险", "影响", "缓解措施"],
        [
            ["扫描图纸质量差", "OCR和定位效果不稳定", "建立样本集分级；对低质量文件标记解析置信度，必要时人工校正。"],
            ["图纸语义和专业术语复杂", "检索召回不足或排序不准", "采用关键词+向量混合检索，引入专业词典和重排序模型。"],
            ["LLM审查幻觉", "给出无证据问题或错误建议", "审查结果必须绑定规则、证据文本、页码、坐标和置信度，默认进入人工复核。"],
            ["规则频繁变化", "历史结果不可追溯", "使用规则版本表，审查问题保存规则快照和版本号。"],
            ["模型调用成本不可控", "上线后成本波动大", "记录Token、耗时、模型名称和任务类型，建立限流、缓存和分层模型策略。"],
            ["权限和密级不足", "敏感图纸或文档泄露风险", "补充角色、菜单、数据范围和密级字段，所有下载、预览、导出均写审计日志。"],
        ],
        widths=[1.8, 2.0, 3.6],
    )

    add_heading(doc, "10.5 修正后的推荐建设顺序", 2)
    for text in [
        "第一步：建设统一文件中心、解析任务、页面块和知识分块，打通PDF预览与页码定位。",
        "第二步：建设向量索引和混合检索，完成图纸快查Top10召回能力。",
        "第三步：建设单图纸问答，要求回答必须带证据位置和置信度。",
        "第四步：建设文档审查任务、规则版本、问题证据链和报告导出。",
        "第五步：建设统计分析、审计追溯和模型调用成本分析。",
    ]:
        add_para(doc, text)


def save_copy(source, suffix, updater):
    src = Path(source)
    dst = src.with_name(src.stem + suffix + src.suffix)
    doc = Document(str(src))
    updater(doc)
    doc.save(str(dst))
    return dst


def main():
    if len(sys.argv) != 3:
        raise SystemExit("Usage: update_review_docs.py <database_docx> <analysis_docx>")
    db_out = save_copy(sys.argv[1], "_supplemented", add_db_supplement)
    analysis_out = save_copy(sys.argv[2], "_supplemented", add_analysis_supplement)
    print(str(db_out))
    print(str(analysis_out))


if __name__ == "__main__":
    main()
