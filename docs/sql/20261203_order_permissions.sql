-- 系统菜单和角色已初始化后执行。订单与财务相关权限可从 ERP 角色授权页面分别分配。
-- 业务规则见 mini-erp-design，接口契约见 docs/order-api.md。
BEGIN;

WITH order_menu (id, parent_id, hierarchy_suffix, type, name, i18n_code, path, component, permission_code, sort_order) AS (
    VALUES
        (2196001000000000000, 2088186609251737602, '2196001000000000000', 1, '销售管理',
            'menu.order', '/sales-manager', 'sales-manager', 'sales-manager', 7),
        (2196001000000000001, 2196001000000000000, '2196001000000000000,2196001000000000001', 2, '订单列表',
            'menu.order.list', '/sales-manager/order', 'order', 'sales-manager:order:query', 1),
        (2196001000000000002, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000002', 3, '创建订单',
            'menu.order.create', NULL, NULL, 'sales-manager:order:create', 1),
        (2196001000000000003, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000003', 3, '查看全部订单',
            'menu.order.query-all', NULL, NULL, 'sales-manager:order:query-all', 2),
        (2196001000000000004, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000004', 3, '录入收款',
            'menu.order.payment-create', NULL, NULL, 'sales-manager:order:payment:create', 3),
        (2196001000000000005, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000005', 3, '维护订单成本',
            'menu.order.cost-create', NULL, NULL, 'finance-manager:order-cost:create', 4),
        (2196001000000000006, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000006', 3, '查看成本与利润',
            'menu.order.cost-query', NULL, NULL, 'finance-manager:order-cost:query', 5),
        (2196001000000000007, 2196001000000000001, '2196001000000000000,2196001000000000001,2196001000000000007', 3, '财务完结',
            'menu.order.completion', NULL, NULL, 'finance-manager:order-completion:create', 6),
        (2196002000000000000, 2088186609251737602, '2196002000000000000', 1, '财务管理',
            'menu.finance', '/finance-manager', 'finance-manager', 'finance-manager', 8),
        (2196002000000000001, 2196002000000000000, '2196002000000000000,2196002000000000001', 2, '收款审核',
            'menu.finance.review', '/finance-manager/payment-review', 'payment-review', 'finance-manager:payment-review:query', 1),
        (2196002000000000002, 2196002000000000001, '2196002000000000000,2196002000000000001,2196002000000000002', 3, '财务录入收款',
            'menu.finance.review-create', NULL, NULL, 'finance-manager:order-payment:create', 1),
        (2196002000000000003, 2196002000000000001, '2196002000000000000,2196002000000000001,2196002000000000003', 3, '审核收款',
            'menu.finance.review-audit', NULL, NULL, 'finance-manager:payment-review:review', 2),
        (2196002000000000010, 2196002000000000000, '2196002000000000000,2196002000000000010', 2, '收款账户',
            'menu.finance.account', '/finance-manager/payment-account', 'payment-account', 'finance-manager:payment-account:query', 2),
        (2196002000000000011, 2196002000000000010, '2196002000000000000,2196002000000000010,2196002000000000011', 3, '新增收款账户',
            'menu.finance.account.create', NULL, NULL, 'finance-manager:payment-account:create', 1),
        (2196002000000000012, 2196002000000000010, '2196002000000000000,2196002000000000010,2196002000000000012', 3, '编辑收款账户',
            'menu.finance.account.update', NULL, NULL, 'finance-manager:payment-account:update', 2),
        (2196002000000000013, 2196002000000000010, '2196002000000000000,2196002000000000010,2196002000000000013', 3, '收款账户启停',
            'menu.finance.account.status', NULL, NULL, 'finance-manager:payment-account:status', 3),
        (2196002000000000020, 2196002000000000000, '2196002000000000000,2196002000000000020', 2, '成本项配置',
            'menu.finance.cost-item', '/finance-manager/cost-item', 'cost-item', 'finance-manager:cost-item:query', 3),
        (2196002000000000021, 2196002000000000020, '2196002000000000000,2196002000000000020,2196002000000000021', 3, '新增成本项',
            'menu.finance.cost-item.create', NULL, NULL, 'finance-manager:cost-item:create', 1),
        (2196002000000000022, 2196002000000000020, '2196002000000000000,2196002000000000020,2196002000000000022', 3, '编辑成本项',
            'menu.finance.cost-item.update', NULL, NULL, 'finance-manager:cost-item:update', 2),
        (2196002000000000023, 2196002000000000020, '2196002000000000000,2196002000000000020,2196002000000000023', 3, '成本项启停',
            'menu.finance.cost-item.status', NULL, NULL, 'finance-manager:cost-item:change-status', 3)
)
INSERT INTO sys_menu (
    id, parent_id, hierarchy, client_id, type, name, i18n_code, path, component, permission_code, sort_order
)
SELECT menu.id, menu.parent_id, root.hierarchy || ',' || menu.hierarchy_suffix, root.client_id,
    menu.type, menu.name, menu.i18n_code, menu.path, menu.component, menu.permission_code, menu.sort_order
FROM order_menu menu
CROSS JOIN sys_menu root
WHERE root.id = 2088186609251737602 AND root.is_deleted = false
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_role_permission (id, role_id, menu_id, role_code, permission_code)
SELECT menu.id + 100, role.id, menu.id, role.role_code, menu.permission_code
FROM sys_menu menu
CROSS JOIN sys_role role
WHERE menu.id BETWEEN 2196001000000000000 AND 2196002000000000023
    AND menu.is_deleted = false AND role.role_code = 'SUPER_ADMIN' AND role.is_deleted = false
ON CONFLICT (role_id, menu_id) DO NOTHING;

COMMIT;
