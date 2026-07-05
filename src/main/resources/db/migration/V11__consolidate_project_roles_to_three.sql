INSERT INTO sys_role (role_code, role_name, status)
VALUES
    ('admin', '系统管理员', 1),
    ('business_admin', '业务管理员', 1),
    ('business_user', '业务用户', 1)
ON CONFLICT (role_code) DO UPDATE
SET role_name = EXCLUDED.role_name,
    status = EXCLUDED.status;

UPDATE sys_user
SET role_code = CASE
    WHEN role_code IN ('knowledge_admin', 'rule_maintainer', 'readonly_auditor') THEN 'business_admin'
    WHEN role_code IN ('drawing_search_user', 'document_reviewer', 'user') THEN 'business_user'
    WHEN role_code IS NULL THEN 'business_user'
    ELSE role_code
END
WHERE role_code IS NULL
   OR role_code IN (
    'knowledge_admin',
    'rule_maintainer',
    'readonly_auditor',
    'drawing_search_user',
    'document_reviewer',
    'user'
);

DELETE FROM sys_user_role
WHERE role_id IN (
    SELECT id
    FROM sys_role
    WHERE role_code NOT IN ('admin', 'business_admin', 'business_user')
);

DELETE FROM sys_role_menu
WHERE role_id IN (
    SELECT id
    FROM sys_role
    WHERE role_code NOT IN ('admin', 'business_admin', 'business_user')
);

DELETE FROM sys_role
WHERE role_code NOT IN ('admin', 'business_admin', 'business_user');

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
