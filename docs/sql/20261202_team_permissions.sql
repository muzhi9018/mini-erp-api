-- 初始化系统菜单与角色后执行；业务档案绑定不授予管理权限。
BEGIN;

WITH team_menu (id, parent_id, hierarchy_suffix, type, name, i18n_code, path, component, permission_code, sort_order) AS (
    VALUES
        (2195001000000000000, 2088186609251737602, '2195001000000000000', 1, '团队与代理', 'menu.team',
            '/team-manager', 'team-manager', 'team-manager', 6),
        (2195001000000000001, 2195001000000000000, '2195001000000000000,2195001000000000001', 2, '销售员档案', 'menu.team.salesperson',
            '/team-manager/salesperson', 'salesperson', 'team-manager:salesperson:query', 1),
        (2195001000000000002, 2195001000000000000, '2195001000000000000,2195001000000000002', 2, '代理档案', 'menu.team.agent',
            '/team-manager/agent', 'agent', 'team-manager:agent:query', 2),
        (2195001000000000003, 2195001000000000000, '2195001000000000000,2195001000000000003', 2, '我的销售', 'menu.team.my-salespeople',
            '/team-manager/my-salespeople', 'my-salespeople', 'team-manager:agent:my-salespeople', 3),
        (2195001000000000004, 2195001000000000001, '2195001000000000000,2195001000000000001,2195001000000000004', 3, '新增销售员', 'menu.team.salesperson.create',
            NULL, NULL, 'team-manager:salesperson:create', 1),
        (2195001000000000005, 2195001000000000001, '2195001000000000000,2195001000000000001,2195001000000000005', 3, '编辑销售员', 'menu.team.salesperson.update',
            NULL, NULL, 'team-manager:salesperson:update', 2),
        (2195001000000000006, 2195001000000000001, '2195001000000000000,2195001000000000001,2195001000000000006', 3, '销售员启停', 'menu.team.salesperson.change-status',
            NULL, NULL, 'team-manager:salesperson:change-status', 3),
        (2195001000000000007, 2195001000000000002, '2195001000000000000,2195001000000000002,2195001000000000007', 3, '新增代理', 'menu.team.agent.create',
            NULL, NULL, 'team-manager:agent:create', 1),
        (2195001000000000008, 2195001000000000002, '2195001000000000000,2195001000000000002,2195001000000000008', 3, '编辑代理', 'menu.team.agent.update',
            NULL, NULL, 'team-manager:agent:update', 2),
        (2195001000000000009, 2195001000000000002, '2195001000000000000,2195001000000000002,2195001000000000009', 3, '代理启停', 'menu.team.agent.change-status',
            NULL, NULL, 'team-manager:agent:change-status', 3),
        (2195001000000000010, 2195001000000000000, '2195001000000000000,2195001000000000010', 3, '提成配置查询', 'menu.team.commission.query',
            NULL, NULL, 'team-manager:commission:query', 4),
        (2195001000000000011, 2195001000000000000, '2195001000000000000,2195001000000000011', 3, '提成配置维护', 'menu.team.commission.update',
            NULL, NULL, 'team-manager:commission:update', 5),
        (2195001000000000012, 2195001000000000000, '2195001000000000000,2195001000000000012', 3, '账号关联维护', 'menu.team.account.bind',
            NULL, NULL, 'team-manager:account:bind', 6)
)
INSERT INTO sys_menu (
    id, parent_id, hierarchy, client_id, type, name, i18n_code, path, component, permission_code, sort_order
)
SELECT menu.id, menu.parent_id, root.hierarchy || ',' || menu.hierarchy_suffix, root.client_id,
    menu.type, menu.name, menu.i18n_code, menu.path, menu.component, menu.permission_code, menu.sort_order
FROM team_menu menu
CROSS JOIN sys_menu root
WHERE root.id = 2088186609251737602 AND root.is_deleted = false
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_role_permission (id, role_id, menu_id, role_code, permission_code)
SELECT menu.id + 100, role.id, menu.id, role.role_code, menu.permission_code
FROM sys_menu menu
CROSS JOIN sys_role role
WHERE menu.id BETWEEN 2195001000000000000 AND 2195001000000000012
    AND menu.is_deleted = false AND role.role_code = 'SUPER_ADMIN' AND role.is_deleted = false
ON CONFLICT (role_id, menu_id) DO NOTHING;

COMMIT;
