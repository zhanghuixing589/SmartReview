INSERT INTO sys_role (role_code, role_name, status)
VALUES
    ('admin', '系统管理员', 1),
    ('business_admin', '业务管理员', 1),
    ('business_user', '业务用户', 1)
ON CONFLICT (role_code) DO UPDATE
SET role_name = EXCLUDED.role_name,
    status = EXCLUDED.status;

INSERT INTO sys_menu (parent_id, menu_code, menu_name, permission_code, sort_no)
VALUES
    (NULL, 'welcome', '欢迎', 'home:view', 5),
    (NULL, 'drawingSearch', '图纸智能快查', 'drawing:search:use', 100),
    (NULL, 'documentReview', '文档智能审查', 'document:review:use', 200),
    (NULL, 'knowledgeBase', '知识库管理', 'knowledge:view', 300),
    (NULL, 'knowledgeBase:items', '知识条目管理', 'knowledge:item:manage', 310),
    (NULL, 'statistics', '统计分析与报表', 'statistics:view', 400),
    (NULL, 'statistics:dict-rules', '字典与规则管理', 'rule:manage', 410),
    (NULL, 'workflow', '流程管理', 'workflow:view', 500),
    (NULL, 'audit:logs', '审计日志', 'audit:view', 600),
    (NULL, 'system', '系统管理', 'system:view', 700),
    (NULL, 'system:user', '用户管理', 'system:user:view', 710),
    (NULL, 'system:role', '角色管理', 'system:role:view', 720),
    (NULL, 'system:menu', '菜单管理', 'system:menu:view', 730),
    (NULL, 'system:dict', '字典管理', 'system:dict:view', 740)
ON CONFLICT (menu_code) DO UPDATE
SET menu_name = EXCLUDED.menu_name,
    permission_code = EXCLUDED.permission_code,
    sort_no = EXCLUDED.sort_no;

DELETE FROM sys_role_menu
WHERE role_id IN (SELECT id FROM sys_role WHERE role_code IN ('admin', 'business_admin', 'business_user'));

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON TRUE
WHERE r.role_code IN ('admin')
ON CONFLICT (role_id, menu_id) DO NOTHING;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.menu_code IN (
    'welcome',
    'drawingSearch',
    'documentReview',
    'knowledgeBase',
    'knowledgeBase:items',
    'statistics',
    'statistics:dict-rules',
    'workflow',
    'audit:logs'
)
WHERE r.role_code IN ('business_admin')
ON CONFLICT (role_id, menu_id) DO NOTHING;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.menu_code IN ('welcome', 'drawingSearch', 'documentReview')
WHERE r.role_code IN ('business_user')
ON CONFLICT (role_id, menu_id) DO NOTHING;
