-- v1.6.2 销售问题单权限种子：为普通销售角色补齐问题单创建及必要查询权限。
-- 仅按既有菜单权限码绑定 SALES 角色，不授予财务确认、作废等其他操作，不修改账号或既有业务数据。
-- 可重复执行：已存在同一角色菜单授权时跳过；全新库尚未初始化菜单时为空操作，应用启动初始化默认角色后按需执行。
BEGIN;

SET LOCAL search_path TO public;

INSERT INTO sys_role_permission (
    id,
    role_id,
    menu_id,
    role_code,
    permission_code,
    create_user,
    update_user
)
SELECT (
           SELECT COALESCE(MAX(id), 0)
           FROM sys_role_permission
       ) + ROW_NUMBER() OVER (ORDER BY m.permission_code),
       r.id,
       m.id,
       r.role_code,
       m.permission_code,
       1,
       1
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_code = 'SALES'
  AND r.is_deleted = false
  AND m.is_deleted = false
  AND m.permission_code IN (
      'sales-manager:sales-order-problem:create',
      'sales-manager:sales-order-problem:query'
  )
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission rp
      WHERE rp.role_id = r.id
        AND rp.menu_id = m.id
  )
ON CONFLICT (role_id, menu_id) DO NOTHING;

COMMIT;
