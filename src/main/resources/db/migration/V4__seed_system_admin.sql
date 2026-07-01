INSERT INTO sys_role (role_code, role_name, status)
VALUES ('admin', 'System Administrator', 1)
ON CONFLICT (role_code) DO NOTHING;

INSERT INTO sys_user (username, password, real_name, role_code, status)
VALUES (
    'admin',
    '$2a$10$1kXiX2r/4Z3a7VXaL2Svf.mYUUkUgUQsNwbkTnPtlFp50JRPkgVUO',
    'Administrator',
    'admin',
    1
)
ON CONFLICT (username) DO NOTHING;

INSERT INTO sys_menu (parent_id, menu_code, menu_name, permission_code, sort_no)
VALUES
    (NULL, 'system', 'System Management', 'system:view', 10),
    (NULL, 'system:user', 'User Management', 'system:user:view', 20),
    (NULL, 'system:role', 'Role Management', 'system:role:view', 30),
    (NULL, 'system:menu', 'Menu Management', 'system:menu:view', 40),
    (NULL, 'system:dict', 'Dictionary Management', 'system:dict:view', 50)
ON CONFLICT (menu_code) DO NOTHING;
