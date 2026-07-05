INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no, status, remark)
SELECT id, 'system-layout', '系统布置图查询', '查询某系统的布置图、流程图和相关专业图纸', 10, 1, '图纸智能快查内置查询语言模板'
FROM sys_dict_type
WHERE dict_code = 'prompt_kc'
ON CONFLICT (dict_type_id, item_code) DO UPDATE
SET item_name = EXCLUDED.item_name,
    item_value = EXCLUDED.item_value,
    sort_no = EXCLUDED.sort_no,
    status = EXCLUDED.status,
    remark = EXCLUDED.remark;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no, status, remark)
SELECT id, 'drawing-code', '按图号查询', '查询图纸编码包含指定编号的图纸', 20, 1, '图纸智能快查内置查询语言模板'
FROM sys_dict_type
WHERE dict_code = 'prompt_kc'
ON CONFLICT (dict_type_id, item_code) DO UPDATE
SET item_name = EXCLUDED.item_name,
    item_value = EXCLUDED.item_value,
    sort_no = EXCLUDED.sort_no,
    status = EXCLUDED.status,
    remark = EXCLUDED.remark;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no, status, remark)
SELECT id, 'professional-drawing', '按专业查询图纸', '查询某专业下与指定系统相关的图纸', 30, 1, '图纸智能快查内置查询语言模板'
FROM sys_dict_type
WHERE dict_code = 'prompt_kc'
ON CONFLICT (dict_type_id, item_code) DO UPDATE
SET item_name = EXCLUDED.item_name,
    item_value = EXCLUDED.item_value,
    sort_no = EXCLUDED.sort_no,
    status = EXCLUDED.status,
    remark = EXCLUDED.remark;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no, status, remark)
SELECT id, 'publish-date', '发布日期查询', '查询当前图纸的发布日期、版本和生效状态', 10, 1, '图纸专业问答内置问题模板'
FROM sys_dict_type
WHERE dict_code = 'prompt_zy'
ON CONFLICT (dict_type_id, item_code) DO UPDATE
SET item_name = EXCLUDED.item_name,
    item_value = EXCLUDED.item_value,
    sort_no = EXCLUDED.sort_no,
    status = EXCLUDED.status,
    remark = EXCLUDED.remark;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no, status, remark)
SELECT id, 'drawing-summary', '图纸摘要', '请概括当前图纸的主要内容、所属系统和适用专业', 20, 1, '图纸专业问答内置问题模板'
FROM sys_dict_type
WHERE dict_code = 'prompt_zy'
ON CONFLICT (dict_type_id, item_code) DO UPDATE
SET item_name = EXCLUDED.item_name,
    item_value = EXCLUDED.item_value,
    sort_no = EXCLUDED.sort_no,
    status = EXCLUDED.status,
    remark = EXCLUDED.remark;
