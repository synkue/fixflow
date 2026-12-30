-- =====================================================================
-- FixFlow 初始化数据  V2：套餐、全局菜单、平台管理员、演示租户与角色权限
-- 所有演示账号初始密码均为 123456（BCrypt 存储，首次上线请修改）
-- =====================================================================

-- ------------------------- 套餐 -------------------------
INSERT INTO tnt_plan (code, name, price, period_unit, user_limit, storage_limit_mb, features, description, status, sort) VALUES
('BASIC', '基础版', 99.00, 'MONTH', 3, 1024,
 'dashboard,customer,device,work_order,notification',
 '适合初创维修门店：客户管理、设备档案、工单管理、基础统计，最多 3 名员工', 1, 1),
('PRO', '专业版', 299.00, 'MONTH', 20, 10240,
 'dashboard,customer,device,work_order,dispatch,schedule,service,inventory,finance,contract,aftersale,analysis,notification',
 '适合成长型服务公司：在基础版之上增加智能派单、排班、库存、财务、合同管理，最多 20 名员工', 1, 2),
('ENTERPRISE', '企业版', 999.00, 'MONTH', 200, 102400,
 'dashboard,customer,device,work_order,dispatch,schedule,service,inventory,finance,contract,aftersale,analysis,notification,ai,multi_dept,custom_flow',
 '适合连锁及大型售后服务企业：专业版全部功能 + AI 智能维修、高级数据分析、多部门数据权限、自定义业务流程', 1, 3);

-- ------------------------- 全局字典 -------------------------
INSERT INTO sys_dict_type (dict_type, dict_name, remark) VALUES
('customer_type', '客户类型', '个人/企业/物业/经销商'),
('customer_level', '客户等级', '客户价值等级'),
('order_priority', '工单优先级', '工单紧急程度'),
('order_source', '工单来源', '工单来源渠道'),
('fault_category', '故障分类', '维修故障类型');

INSERT INTO sys_dict_data (dict_type, label, value, color, sort) VALUES
('customer_type', '个人客户', 'PERSONAL', 'primary', 1),
('customer_type', '企业客户', 'ENTERPRISE', 'success', 2),
('customer_type', '物业客户', 'PROPERTY', 'warning', 3),
('customer_type', '经销商客户', 'DEALER', 'info', 4),
('customer_level', '普通', 'NORMAL', 'info', 1),
('customer_level', '重要', 'IMPORTANT', 'warning', 2),
('customer_level', 'VIP', 'VIP', 'danger', 3),
('order_priority', '低', 'LOW', 'info', 1),
('order_priority', '普通', 'NORMAL', 'primary', 2),
('order_priority', '高', 'HIGH', 'warning', 3),
('order_priority', '紧急', 'URGENT', 'danger', 4),
('order_source', '在线报修', 'ONLINE', 'success', 1),
('order_source', '电话报修', 'PHONE', 'primary', 2),
('order_source', '门店受理', 'WALK_IN', 'info', 3),
('order_source', '合同保养', 'CONTRACT', 'warning', 4),
('fault_category', '空调制冷/制热', 'AIR_CONDITIONER', 'primary', 1),
('fault_category', '家电电路', 'APPLIANCE_CIRCUIT', 'primary', 2),
('fault_category', '给排水/管道', 'PLUMBING', 'primary', 3),
('fault_category', 'IT 设备', 'IT_DEVICE', 'primary', 4),
('fault_category', '电梯/机电', 'ELECTROMECHANICAL', 'primary', 5),
('fault_category', '其他', 'OTHER', 'info', 9);

-- ------------------------- 通知模板 -------------------------
INSERT INTO ntf_template (code, name, channel, title_tpl, content_tpl) VALUES
('ORDER_CREATED', '工单创建通知', 'SYSTEM', '新工单 {orderNo}', '工单 {orderNo} 已创建，等待处理。'),
('ORDER_ASSIGNED', '工单派单通知', 'SYSTEM', '您有新派工单 {orderNo}', '工单 {orderNo} 已派给您，请及时接单。'),
('ORDER_TIMEOUT', '工单超时提醒', 'SYSTEM', '工单 {orderNo} 已超时', '工单 {orderNo} 超过服务时限，请尽快处理。'),
('CONTRACT_EXPIRING', '合同到期提醒', 'SYSTEM', '合同 {contractNo} 即将到期', '合同 {contractNo} 将于 {endDate} 到期，请及时续签。'),
('STOCK_WARNING', '库存预警', 'SYSTEM', '配件 {materialName} 库存不足', '配件 {materialName} 当前库存 {quantity} 低于安全库存 {safetyStock}。'),
('REVIEW_INVITE', '评价邀请', 'SYSTEM', '邀请您评价本次服务 {orderNo}', '工单 {orderNo} 已完成，期待您的评价。');

-- ------------------------- 全局菜单 -------------------------
DO $$
DECLARE
    v_dir_sys BIGINT;
    v_dir_platform BIGINT;
    v_parent BIGINT;
BEGIN
    -- 一级菜单
    INSERT INTO sys_menu (parent_id, name, path, component, perms, type, icon, sort, visible, status) VALUES
    (0, '经营看板', '/dashboard', 'dashboard/index', 'dashboard:view', 'MENU', 'DataAnalysis', 1, 1, 1),
    (0, '客户管理', '/customer', 'customer/index', 'cus:customer:list', 'MENU', 'User', 2, 1, 1),
    (0, '设备资产', '/device', 'device/index', 'ast:device:list', 'MENU', 'Monitor', 3, 1, 1),
    (0, '工单管理', '/work-order', 'workorder/index', 'wko:order:list', 'MENU', 'Tickets', 4, 1, 1),
    (0, '派单调度', '/dispatch', 'dispatch/index', 'dsp:dispatch:view', 'MENU', 'Guide', 5, 1, 1),
    (0, '上门服务', '/service', 'service/index', 'srv:record:list', 'MENU', 'Van', 6, 1, 1),
    (0, '配件库存', '/inventory', 'inventory/index', 'inv:stock:list', 'MENU', 'Box', 7, 1, 1),
    (0, '财务结算', '/finance', 'finance/index', 'fin:quote:list', 'MENU', 'Money', 8, 1, 1),
    (0, '合同保修', '/contract', 'contract/index', 'ctr:contract:list', 'MENU', 'Document', 9, 1, 1),
    (0, '售后评价', '/aftersale', 'aftersale/index', 'aft:review:list', 'MENU', 'Star', 10, 1, 1),
    (0, 'AI 维修中心', '/ai', 'ai/index', 'knw:article:list', 'MENU', 'MagicStick', 11, 1, 1),
    (0, '经营分析', '/analysis', 'analysis/index', 'rpt:analysis:view', 'MENU', 'TrendCharts', 12, 1, 1),
    (0, '通知消息', '/notification', 'notification/index', 'ntf:message:list', 'MENU', 'Bell', 13, 1, 1);

    -- 系统管理目录
    INSERT INTO sys_menu (parent_id, name, path, component, perms, type, icon, sort, visible, status)
    VALUES (0, '系统管理', '/system', 'Layout', NULL, 'DIR', 'Setting', 20, 1, 1) RETURNING id INTO v_dir_sys;

    INSERT INTO sys_menu (parent_id, name, path, component, perms, type, icon, sort, visible, status) VALUES
    (v_dir_sys, '用户管理', '/system/user', 'system/user/index', 'sys:user:list', 'MENU', 'UserFilled', 1, 1, 1),
    (v_dir_sys, '角色管理', '/system/role', 'system/role/index', 'sys:role:list', 'MENU', 'Avatar', 2, 1, 1),
    (v_dir_sys, '菜单管理', '/system/menu', 'system/menu/index', 'sys:menu:list', 'MENU', 'Menu', 3, 1, 1),
    (v_dir_sys, '部门管理', '/system/dept', 'system/dept/index', 'sys:dept:list', 'MENU', 'OfficeBuilding', 4, 1, 1),
    (v_dir_sys, '字典管理', '/system/dict', 'system/dict/index', 'sys:dict:list', 'MENU', 'Collection', 5, 1, 1),
    (v_dir_sys, '操作日志', '/system/operation-log', 'system/oplog/index', 'sys:log:list', 'MENU', 'Notebook', 6, 1, 1),
    (v_dir_sys, '登录日志', '/system/login-log', 'system/loginlog/index', 'sys:log:list', 'MENU', 'Key', 7, 1, 1),
    (v_dir_sys, '企业设置', '/system/tenant', 'system/tenant/index', 'sys:tenant:manage', 'MENU', 'Shop', 8, 1, 1);

    -- 平台管理目录
    INSERT INTO sys_menu (parent_id, name, path, component, perms, type, icon, sort, visible, status)
    VALUES (0, '平台管理', '/platform', 'Layout', NULL, 'DIR', 'Platform', 30, 1, 1) RETURNING id INTO v_dir_platform;

    INSERT INTO sys_menu (parent_id, name, path, component, perms, type, icon, sort, visible, status) VALUES
    (v_dir_platform, '租户管理', '/platform/tenant', 'platform/tenant/index', 'platform:tenant:manage', 'MENU', 'OfficeBuilding', 1, 1, 1),
    (v_dir_platform, '套餐管理', '/platform/plan', 'platform/plan/index', 'platform:plan:manage', 'MENU', 'PriceTag', 2, 1, 1),
    (v_dir_platform, '平台订单', '/platform/order', 'platform/order/index', 'platform:order:manage', 'MENU', 'List', 3, 1, 1);

    -- ------- 按钮权限 -------
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'cus:customer:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '新增客户', 'cus:customer:create', 'BUTTON', 1, 0, 1),
    (v_parent, '编辑客户', 'cus:customer:edit', 'BUTTON', 2, 0, 1),
    (v_parent, '删除客户', 'cus:customer:delete', 'BUTTON', 3, 0, 1),
    (v_parent, '导入客户', 'cus:customer:import', 'BUTTON', 4, 0, 1),
    (v_parent, '导出客户', 'cus:customer:export', 'BUTTON', 5, 0, 1),
    (v_parent, '合并客户', 'cus:customer:merge', 'BUTTON', 6, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'ast:device:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '新增设备', 'ast:device:create', 'BUTTON', 1, 0, 1),
    (v_parent, '编辑设备', 'ast:device:edit', 'BUTTON', 2, 0, 1),
    (v_parent, '删除设备', 'ast:device:delete', 'BUTTON', 3, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'wko:order:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '创建工单', 'wko:order:create', 'BUTTON', 1, 0, 1),
    (v_parent, '编辑工单', 'wko:order:edit', 'BUTTON', 2, 0, 1),
    (v_parent, '派单', 'wko:order:assign', 'BUTTON', 3, 0, 1),
    (v_parent, '转派', 'wko:order:reassign', 'BUTTON', 4, 0, 1),
    (v_parent, '接单', 'wko:order:accept', 'BUTTON', 5, 0, 1),
    (v_parent, '拒单', 'wko:order:reject', 'BUTTON', 6, 0, 1),
    (v_parent, '撤销工单', 'wko:order:cancel', 'BUTTON', 7, 0, 1),
    (v_parent, '重开工单', 'wko:order:reopen', 'BUTTON', 8, 0, 1),
    (v_parent, '关闭工单', 'wko:order:close', 'BUTTON', 9, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'dsp:dispatch:view');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '人工派单', 'dsp:dispatch:manual', 'BUTTON', 1, 0, 1),
    (v_parent, '排班管理', 'dsp:schedule:manage', 'BUTTON', 2, 0, 1),
    (v_parent, '技师档案', 'dsp:profile:manage', 'BUTTON', 3, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'srv:record:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '服务记录', 'srv:record:manage', 'BUTTON', 1, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'inv:stock:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '配件档案', 'inv:material:manage', 'BUTTON', 1, 0, 1),
    (v_parent, '入库', 'inv:stock:in', 'BUTTON', 2, 0, 1),
    (v_parent, '出库/领料', 'inv:stock:out', 'BUTTON', 3, 0, 1),
    (v_parent, '退料', 'inv:stock:return', 'BUTTON', 4, 0, 1),
    (v_parent, '调拨', 'inv:stock:transfer', 'BUTTON', 5, 0, 1),
    (v_parent, '盘点', 'inv:stock:check', 'BUTTON', 6, 0, 1),
    (v_parent, '报损', 'inv:stock:damage', 'BUTTON', 7, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'fin:quote:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '报价管理', 'fin:quote:manage', 'BUTTON', 1, 0, 1),
    (v_parent, '报价审批', 'fin:quote:approve', 'BUTTON', 2, 0, 1),
    (v_parent, '客户确认报价', 'fin:quote:confirm', 'BUTTON', 3, 0, 1),
    (v_parent, '登记收款', 'fin:payment:create', 'BUTTON', 4, 0, 1),
    (v_parent, '登记退款', 'fin:refund:create', 'BUTTON', 5, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'ctr:contract:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '合同管理', 'ctr:contract:manage', 'BUTTON', 1, 0, 1),
    (v_parent, '保养计划', 'ctr:plan:manage', 'BUTTON', 2, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'aft:review:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '提交评价', 'aft:review:create', 'BUTTON', 1, 0, 1),
    (v_parent, '投诉处理', 'aft:complaint:manage', 'BUTTON', 2, 0, 1),
    (v_parent, '回访登记', 'aft:followup:create', 'BUTTON', 3, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'knw:article:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '知识库维护', 'knw:article:manage', 'BUTTON', 1, 0, 1),
    (v_parent, 'AI 辅助', 'knw:ai:use', 'BUTTON', 2, 0, 1);

    v_parent := (SELECT id FROM sys_menu WHERE perms = 'sys:user:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '用户管理', 'sys:user:manage', 'BUTTON', 1, 0, 1);
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'sys:role:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '角色管理', 'sys:role:manage', 'BUTTON', 1, 0, 1);
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'sys:menu:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '菜单管理', 'sys:menu:manage', 'BUTTON', 1, 0, 1);
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'sys:dept:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '部门管理', 'sys:dept:manage', 'BUTTON', 1, 0, 1);
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'sys:dict:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '字典管理', 'sys:dict:manage', 'BUTTON', 1, 0, 1);
    v_parent := (SELECT id FROM sys_menu WHERE perms = 'ntf:message:list');
    INSERT INTO sys_menu (parent_id, name, perms, type, sort, visible, status) VALUES
    (v_parent, '消息管理', 'ntf:message:manage', 'BUTTON', 1, 0, 1);
END $$;

-- ------------------------- 平台超级管理员 -------------------------
DO $$
DECLARE
    v_role_super BIGINT;
    v_role_ops BIGINT;
    v_user BIGINT;
    v_plan_pro BIGINT;
    v_tenant BIGINT;
    v_role BIGINT;
    v_dept_root BIGINT;
    v_dept_tech BIGINT;
    v_dept_dispatch BIGINT;
    v_dept_warehouse BIGINT;
    v_dept_finance BIGINT;
    v_dept_cs BIGINT;
    v_u BIGINT;
BEGIN
    -- 平台角色（tenant_id = 0）
    INSERT INTO sys_role (tenant_id, role_key, role_name, data_scope, built_in, remark)
    VALUES (0, 'SUPER_ADMIN', '平台超级管理员', 'ALL', 1, '拥有平台及全部租户受审计的跨租户管理权限')
    RETURNING id INTO v_role_super;

    INSERT INTO sys_role (tenant_id, role_key, role_name, data_scope, built_in, remark)
    VALUES (0, 'OPERATOR', '平台运营人员', 'ALL', 1, '平台运营：租户审核、套餐与订阅管理')
    RETURNING id INTO v_role_ops;

    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT 0, v_role_super, id FROM sys_menu WHERE status = 1;

    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT 0, v_role_ops, id FROM sys_menu
    WHERE status = 1 AND (perms LIKE 'platform:%' OR path IN ('/dashboard', '/notification'));

    INSERT INTO sys_user (tenant_id, username, password, nickname, status)
    VALUES (0, 'superadmin', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '平台超级管理员', 1)
    RETURNING id INTO v_user;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id) VALUES (0, v_user, v_role_super);

    INSERT INTO sys_user (tenant_id, username, password, nickname, status)
    VALUES (0, 'operator', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '平台运营人员', 1)
    RETURNING id INTO v_user;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id) VALUES (0, v_user, v_role_ops);

    -- ------------------------- 演示租户 -------------------------
    SELECT id INTO v_plan_pro FROM tnt_plan WHERE code = 'ENTERPRISE';
    INSERT INTO tnt_tenant (name, code, logo, contact_name, contact_phone, address, status, plan_id, plan_expires_at, user_limit, storage_limit_mb, remark)
    VALUES ('FixFlow 演示维修服务有限公司', 'demo', NULL, '张明', '13800000001', '上海市浦东新区张江路 88 号',
            'ACTIVE', v_plan_pro, now() + interval '365 days', 200, 102400, '系统内置演示租户（企业版试用）')
    RETURNING id INTO v_tenant;

    -- 部门
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES (v_tenant, 0, '总经办', '张明', 1) RETURNING id INTO v_dept_root;
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES
    (v_tenant, v_dept_root, '技术服务部', '李强', 2) RETURNING id INTO v_dept_tech;
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES
    (v_tenant, v_dept_root, '调度中心', '王芳', 3) RETURNING id INTO v_dept_dispatch;
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES
    (v_tenant, v_dept_root, '仓储部', '赵雷', 4) RETURNING id INTO v_dept_warehouse;
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES
    (v_tenant, v_dept_root, '财务部', '陈静', 5) RETURNING id INTO v_dept_finance;
    INSERT INTO sys_dept (tenant_id, parent_id, name, leader, sort) VALUES
    (v_tenant, v_dept_root, '客服部', '刘洋', 6) RETURNING id INTO v_dept_cs;

    -- 角色（演示租户）
    INSERT INTO sys_role (tenant_id, role_key, role_name, data_scope, built_in, remark) VALUES
    (v_tenant, 'BOSS', '企业负责人', 'ALL', 1, '查看全部业务数据与经营分析'),
    (v_tenant, 'ADMIN', '企业管理员', 'ALL', 1, '管理本企业全部数据与系统配置'),
    (v_tenant, 'SUPERVISOR', '维修主管', 'DEPT_AND_CHILD', 1, '管理工单、派单、技师与服务质量'),
    (v_tenant, 'DISPATCHER', '调度员', 'ALL', 1, '负责工单派单与人员排班'),
    (v_tenant, 'TECHNICIAN', '维修技术人员', 'SELF', 1, '仅查看并处理分配给自己的工单'),
    (v_tenant, 'WAREHOUSE', '仓库管理员', 'ALL', 1, '负责配件库存管理'),
    (v_tenant, 'FINANCE', '财务人员', 'ALL', 1, '负责报价审核、收款与退款'),
    (v_tenant, 'CUSTOMER_SERVICE', '客服人员', 'ALL', 1, '负责客户受理、报修与售后回访'),
    (v_tenant, 'CUSTOMER', '普通客户', 'SELF', 1, '仅查看自己的报修与服务记录');

    -- 角色授权：BOSS / ADMIN 拥有本租户全部非平台菜单
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r CROSS JOIN sys_menu m
    WHERE r.tenant_id = v_tenant AND r.role_key IN ('BOSS', 'ADMIN')
      AND m.status = 1 AND (m.perms IS NULL OR m.perms NOT LIKE 'platform:%')
      AND (m.path IS NULL OR m.path NOT LIKE '/platform%');

    -- SUPERVISOR
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'SUPERVISOR'
      AND (m.path IN ('/dashboard','/customer','/device','/work-order','/dispatch','/service','/inventory','/contract','/aftersale','/ai','/notification','/analysis')
           OR m.perms IN ('cus:customer:create','cus:customer:edit','cus:customer:import','cus:customer:export','cus:customer:merge',
                          'ast:device:create','ast:device:edit','ast:device:delete',
                          'wko:order:create','wko:order:edit','wko:order:assign','wko:order:reassign','wko:order:cancel','wko:order:reopen','wko:order:close',
                          'dsp:dispatch:manual','dsp:schedule:manage','dsp:profile:manage',
                          'srv:record:manage','inv:material:manage','inv:stock:in','inv:stock:out','inv:stock:return','inv:stock:check','inv:stock:damage',
                          'ctr:contract:manage','ctr:plan:manage','aft:review:create','aft:complaint:manage','aft:followup:create',
                          'knw:article:manage','knw:ai:use','ntf:message:manage'));

    -- DISPATCHER
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'DISPATCHER'
      AND (m.path IN ('/dashboard','/customer','/work-order','/dispatch','/service','/notification')
           OR m.perms IN ('wko:order:create','wko:order:edit','wko:order:assign','wko:order:reassign','wko:order:cancel',
                          'dsp:dispatch:manual','dsp:schedule:manage','dsp:profile:manage','cus:customer:list','srv:record:list'));

    -- TECHNICIAN
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'TECHNICIAN'
      AND (m.path IN ('/dashboard','/work-order','/service','/ai','/notification')
           OR m.perms IN ('wko:order:accept','wko:order:reject','srv:record:manage','knw:ai:use','aft:review:list'));

    -- WAREHOUSE
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'WAREHOUSE'
      AND (m.path IN ('/dashboard','/inventory','/notification')
           OR m.perms LIKE 'inv:%');

    -- FINANCE
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'FINANCE'
      AND (m.path IN ('/dashboard','/finance','/work-order','/customer','/analysis','/notification')
           OR m.perms LIKE 'fin:%' OR m.perms IN ('wko:order:list','cus:customer:list','rpt:analysis:view','ntf:message:list'));

    -- CUSTOMER_SERVICE
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'CUSTOMER_SERVICE'
      AND (m.path IN ('/dashboard','/customer','/device','/work-order','/aftersale','/notification')
           OR m.perms IN ('cus:customer:create','cus:customer:edit','cus:customer:import','cus:customer:export',
                          'ast:device:create','ast:device:edit','wko:order:create','wko:order:edit','wko:order:cancel',
                          'aft:review:create','aft:complaint:manage','aft:followup:create','ntf:message:list'));

    -- CUSTOMER
    INSERT INTO sys_role_menu (tenant_id, role_id, menu_id)
    SELECT v_tenant, r.id, m.id FROM sys_role r JOIN sys_menu m ON m.status = 1
    WHERE r.tenant_id = v_tenant AND r.role_key = 'CUSTOMER'
      AND (m.path IN ('/work-order','/aftersale','/notification')
           OR m.perms IN ('aft:review:create'));

    -- ------------------------- 演示用户 -------------------------
    -- admin
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'admin', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '企业管理员', '13800000002', v_dept_root, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'ADMIN';

    -- boss
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'boss', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '张明', '13800000001', v_dept_root, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'BOSS';

    -- supervisor
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'supervisor', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '李强', '13800000003', v_dept_tech, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'SUPERVISOR';

    -- dispatcher
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'dispatcher', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '王芳', '13800000004', v_dept_dispatch, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'DISPATCHER';

    -- warehouse
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'warehouse', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '赵雷', '13800000005', v_dept_warehouse, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'WAREHOUSE';

    -- finance
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'finance', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '陈静', '13800000006', v_dept_finance, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'FINANCE';

    -- service
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'service', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '刘洋', '13800000007', v_dept_cs, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'CUSTOMER_SERVICE';

    -- customer1（普通客户角色，手机号与演示客户档案一致）
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'customer1', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '王女士', '13800000009', NULL, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'CUSTOMER';

    -- 技师账号 + 技师档案
    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'tech1', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '孙师傅', '13800000011', v_dept_tech, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'TECHNICIAN';
    INSERT INTO dsp_technician_profile (tenant_id, user_id, skills, skill_level, service_areas, lat, lng, max_orders, rating, completed_orders, avg_response_minutes)
    VALUES (v_tenant, v_u, 'AIR_CONDITIONER,APPLIANCE_CIRCUIT', 'SENIOR', '浦东新区,徐汇区', 31.230400, 121.473700, 5, 4.80, 0, 15);

    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'tech2', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '周师傅', '13800000012', v_dept_tech, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'TECHNICIAN';
    INSERT INTO dsp_technician_profile (tenant_id, user_id, skills, skill_level, service_areas, lat, lng, max_orders, rating, completed_orders, avg_response_minutes)
    VALUES (v_tenant, v_u, 'PLUMBING,IT_DEVICE,ELECTROMECHANICAL', 'INTERMEDIATE', '闵行区,浦东新区', 31.112800, 121.381600, 4, 4.50, 0, 20);

    INSERT INTO sys_user (tenant_id, username, password, nickname, phone, dept_id, status)
    VALUES (v_tenant, 'tech3', '$2a$10$KFxUyjMIWYMcA0BoIQ4X/.UH/McOw/XttVyOEMQ0RRRCm4PJ/pzpe', '吴师傅', '13800000013', v_dept_tech, 1)
    RETURNING id INTO v_u;
    INSERT INTO sys_user_role (tenant_id, user_id, role_id)
    SELECT v_tenant, v_u, id FROM sys_role WHERE tenant_id = v_tenant AND role_key = 'TECHNICIAN';
    INSERT INTO dsp_technician_profile (tenant_id, user_id, skills, service_areas, skill_level, max_orders, rating, completed_orders, avg_response_minutes)
    VALUES (v_tenant, v_u, 'AIR_CONDITIONER,PLUMBING,IT_DEVICE,APPLIANCE_CIRCUIT,ELECTROMECHANICAL,OTHER', 'JUNIOR', '静安区,黄浦区', 3, 4.60, 0, 25);

    -- ------------------------- 演示租户基础目录数据 -------------------------
    -- 设备分类
    INSERT INTO ast_device_category (tenant_id, parent_id, name, code, sort) VALUES
    (v_tenant, 0, '家用空调', 'AC', 1),
    (v_tenant, 0, '中央空调', 'CENTRAL_AC', 2),
    (v_tenant, 0, '冰箱冷柜', 'FRIDGE', 3),
    (v_tenant, 0, '洗衣机', 'WASHER', 4),
    (v_tenant, 0, '热水器', 'WATER_HEATER', 5),
    (v_tenant, 0, '办公 IT 设备', 'IT', 6),
    (v_tenant, 0, '电梯机电', 'ELEVATOR', 7);

    -- 仓库
    INSERT INTO inv_warehouse (tenant_id, name, code, address, contact) VALUES
    (v_tenant, '总仓', 'WH-MAIN', '上海市浦东新区张江路 88 号 1 层', '赵雷'),
    (v_tenant, '服务车移动仓', 'WH-VAN', '服务车队', '赵雷');

    -- 配件分类
    INSERT INTO inv_material_category (tenant_id, name, sort) VALUES
    (v_tenant, '空调配件', 1), (v_tenant, '水电配件', 2), (v_tenant, 'IT 配件', 3), (v_tenant, '通用耗材', 4);

    -- 配件档案
    INSERT INTO inv_material (tenant_id, material_no, name, category_id, brand, model, spec, unit, purchase_price, sale_price, safety_stock)
    SELECT v_tenant, v.no, v.name, c.id, v.brand, v.model, v.spec, v.unit, v.pp, v.sp, v.ss
    FROM (VALUES
        ('MAT-0001', 'R32 制冷剂', '空调配件', '巨化', 'R32', '9.5kg/瓶', '瓶', 280.00, 420.00, 5),
        ('MAT-0002', '空调压缩机启动电容', '空调配件', '格力', 'CBB65', '35uF/450V', '个', 18.00, 45.00, 10),
        ('MAT-0003', '空调排水管', '空调配件', '通用', 'DN16', '3 米/根', '根', 6.00, 18.00, 20),
        ('MAT-0004', 'PPR 截止阀', '水电配件', '伟星', 'DN25', '铜芯', '个', 22.00, 55.00, 10),
        ('MAT-0005', '网络水晶头', 'IT 配件', 'AMP', 'RJ45', '100 个/盒', '盒', 35.00, 80.00, 5),
        ('MAT-0006', '生料带', '通用耗材', '通用', '19mm', '20 米/卷', '卷', 1.50, 5.00, 30)
    ) AS v(no, name, cat, brand, model, spec, unit, pp, sp, ss)
    JOIN inv_material_category c ON c.tenant_id = v_tenant AND c.name = v.cat;

    -- 初始入库（总仓）
    INSERT INTO inv_stock (tenant_id, material_id, warehouse_id, location, quantity)
    SELECT v_tenant, m.id, w.id, 'A-01', 20
    FROM inv_material m JOIN inv_warehouse w ON w.tenant_id = v_tenant AND w.code = 'WH-MAIN'
    WHERE m.tenant_id = v_tenant;

    INSERT INTO inv_stock_log (tenant_id, material_id, warehouse_id, type, quantity, before_qty, after_qty, unit_cost, ref_no, remark)
    SELECT v_tenant, m.id, s.warehouse_id, 'IN', 20, 0, 20, m.purchase_price, 'INIT-' || m.material_no, '期初建账入库'
    FROM inv_material m JOIN inv_stock s ON s.tenant_id = v_tenant AND s.material_id = m.id
    WHERE m.tenant_id = v_tenant;

    -- 演示客户（对应 customer1 账号手机号）
    INSERT INTO cus_customer (tenant_id, customer_no, name, type, contact_name, phone, address, level, source, remark)
    VALUES (v_tenant, 'CUS-0001', '王女士', 'PERSONAL', '王女士', '13800000009', '上海市浦东新区世纪大道 100 号 2 单元 501', 'VIP', '门店', '演示客户');

    -- 演示设备
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end)
    SELECT v_tenant, c.id, 'DEV-0001', '格力 1.5 匹挂机空调', cat.id, '格力', 'KFR-35GW/NhAa1BAj', 'SN-GREE-20240001',
           '上海市浦东新区世纪大道 100 号 2 单元 501', date '2024-03-10', date '2024-03-15', date '2024-03-15', date '2030-03-15'
    FROM cus_customer c, ast_device_category cat
    WHERE c.tenant_id = v_tenant AND c.customer_no = 'CUS-0001'
      AND cat.tenant_id = v_tenant AND cat.code = 'AC';

    -- 知识库示例条目
    INSERT INTO knw_article (tenant_id, title, category, device_type, fault_phenomenon, common_causes, check_steps, repair_solution, tools, recommended_parts, risk_tips, applicable_models, tags)
    VALUES
    (v_tenant, '空调不制冷且室外机不启动', 'AIR_CONDITIONER', '空调',
     '开机后室内机出风但不制冷，室外机风扇与压缩机均不启动，偶有嗡嗡声。',
     '1. 启动电容容量衰减或鼓包；2. 压缩机过载保护；3. 控制板无输出；4. 电源电压异常。',
     '1. 断电后测量启动电容容量（对比标称值）；2. 检查压缩机绕组阻值；3. 测量控制板压缩机输出端电压；4. 检查电源电压与接线端子。',
     '若电容鼓包或容量低于标称值 80%，更换同规格 CBB65 电容；若压缩机卡缸需按厂家流程处理并提前告知客户费用。',
     '万用表、电容表、绝缘螺丝刀、钳形电流表',
     'CBB65 启动电容（按原机规格匹配）',
     '必须断电放电后操作电容；高压制冷剂操作需持证；涉及更换压缩机必须经客户确认报价。',
     '格力 KFR-35GW 系列、美的 KFR-35GW 系列、海尔 1.5 匹挂机',
     '空调,不制冷,电容,室外机'),
    (v_tenant, '滚筒洗衣机脱水异响与剧烈震动', 'APPLIANCE_CIRCUIT', '洗衣机',
     '脱水阶段机身剧烈晃动并伴随金属撞击声，转速提升困难。',
     '1. 运输螺栓未拆除；2. 减震器失效；3. 内筒配重块松动；4. 地面不平或衣物偏载。',
     '1. 检查运输螺栓；2. 调整地脚并空筒试机；3. 按压内筒检查减震器回弹；4. 检查配重块固定螺栓。',
     '重新调平并紧固配重块；减震器漏油或失效时成对更换减震器，完成后空筒高速脱水测试。',
     '水平尺、套筒扳手、螺丝刀',
     '减震器（按机型匹配，成对更换）',
     '拆装内筒前必须断电放水；搬运后需取出运输螺栓；高价配件需提前报价确认。',
     '小天鹅、海尔、西门子滚筒系列',
     '洗衣机,脱水,异响,减震器'),
    (v_tenant, '办公室网络间歇性断连排查', 'IT_DEVICE', '网络设备',
     '办公区多个工位不定时掉线，重启交换机后恢复，一段时间后再次出现。',
     '1. 交换机端口环路；2. 网线水晶头氧化或压接不良；3. 交换机散热不良；4. 终端 IP 冲突。',
     '1. 登录交换机查看端口错包与 MAC 漂移；2. 逐段替换跳线测试；3. 检查交换机温度与风扇；4. 扫描 IP 冲突。',
     '定位环路端口并启用生成树保护；重做氧化水晶头；清理交换机散热并更换故障跳线。',
     '网线钳、测线仪、笔记本、Console 线',
     'RJ45 水晶头、超五类跳线',
     '变更网络配置需提前通知客户并避开业务高峰；修改交换机配置前备份。',
     'TP-Link、H3C、华为 S 系列接入交换机',
     '网络,断连,交换机,水晶头');
END $$;
