INSERT INTO sys_dict_type (dict_code, dict_name, remark)
VALUES
    ('prompt_kc', 'Drawing search prompt templates', 'Templates used by drawing quick search.'),
    ('prompt_zy', 'Professional QA prompt templates', 'Templates used by single drawing QA.'),
    ('knowledge_type', 'Knowledge item types', 'Drawing, rule, regulation, case and other knowledge categories.'),
    ('review_type', 'Document review types', 'Supported document review modes.'),
    ('file_type', 'File types', 'Supported uploaded file extensions.')
ON CONFLICT (dict_code) DO NOTHING;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no)
SELECT id, 'drawing', 'Drawing library', 'drawing', 10 FROM sys_dict_type WHERE dict_code = 'knowledge_type'
ON CONFLICT (dict_type_id, item_code) DO NOTHING;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no)
SELECT id, 'rule', 'Review rule', 'rule', 20 FROM sys_dict_type WHERE dict_code = 'knowledge_type'
ON CONFLICT (dict_type_id, item_code) DO NOTHING;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no)
SELECT id, 'basis_review', 'Review by basis file', 'basis_review', 10 FROM sys_dict_type WHERE dict_code = 'review_type'
ON CONFLICT (dict_type_id, item_code) DO NOTHING;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no)
SELECT id, 'consistency_review', 'Full text consistency review', 'consistency_review', 20 FROM sys_dict_type WHERE dict_code = 'review_type'
ON CONFLICT (dict_type_id, item_code) DO NOTHING;

INSERT INTO sys_dict_item (dict_type_id, item_code, item_name, item_value, sort_no)
SELECT id, 'conflict_detection', 'Conflict detection', 'conflict_detection', 30 FROM sys_dict_type WHERE dict_code = 'review_type'
ON CONFLICT (dict_type_id, item_code) DO NOTHING;
