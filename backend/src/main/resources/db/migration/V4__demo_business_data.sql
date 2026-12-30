-- =====================================================================
-- FixFlow 演示业务数据  V4：为 demo 租户补充可用于界面演示的客户/设备/工单/
-- 报价/收款/退款/合同/保养计划/评价/投诉/回访/知识库/通知等数据。
-- 说明：所有时间均相对当前时间生成；不修改 MAT-0001 库存与演示客户手机号。
-- =====================================================================
DO $$
DECLARE
    v_tenant BIGINT;
    v_admin BIGINT;
    v_dispatch BIGINT;
    v_finance BIGINT;
    v_cs BIGINT;
    v_tech1 BIGINT;
    v_tech2 BIGINT;
    v_tech3 BIGINT;
    v_wh BIGINT;
    v_mat2 BIGINT;
    v_mat3 BIGINT;
    v_mat4 BIGINT;
    v_mat6 BIGINT;
    v_article1 BIGINT;
    v_article2 BIGINT;
    v_article3 BIGINT;
    v_plan_ent BIGINT;
    v_plan_pro BIGINT;
    v_cus1 BIGINT;
    v_cus2 BIGINT;
    v_cus3 BIGINT;
    v_cus4 BIGINT;
    v_cus5 BIGINT;
    v_dev1 BIGINT;
    v_dev2 BIGINT;
    v_dev3 BIGINT;
    v_dev4 BIGINT;
    v_dev5 BIGINT;
    v_dev6 BIGINT;
    v_dev7 BIGINT;
    v_o1 BIGINT;
    v_o2 BIGINT;
    v_o3 BIGINT;
    v_o4 BIGINT;
    v_o5 BIGINT;
    v_o6 BIGINT;
    v_o7 BIGINT;
    v_o8 BIGINT;
    v_o9 BIGINT;
    v_o10 BIGINT;
    v_o11 BIGINT;
    v_o12 BIGINT;
    v_o13 BIGINT;
    v_o14 BIGINT;
    v_q1 BIGINT;
    v_q2 BIGINT;
    v_q3 BIGINT;
    v_q4 BIGINT;
    v_q5 BIGINT;
    v_q6 BIGINT;
    v_q7 BIGINT;
    v_q8 BIGINT;
    v_pay1 BIGINT;
    v_pay2 BIGINT;
    v_pay3 BIGINT;
    v_pay4 BIGINT;
    v_pay5 BIGINT;
    v_ct1 BIGINT;
    v_ct2 BIGINT;
    v_ct3 BIGINT;
    v_t TIMESTAMPTZ;
    v_signature TEXT := 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMjAiIGhlaWdodD0iMTAwIiB2aWV3Qm94PSIwIDAgMzIwIDEwMCI+PHJlY3Qgd2lkdGg9IjMyMCIgaGVpZ2h0PSIxMDAiIGZpbGw9IiNmZmZmZmYiLz48cGF0aCBkPSJNMjQgNjggQyA2MCAxOCwgODIgODIsIDExOCA1MCBTIDE2OCAyMiwgMTk2IDYyIFMgMjQ0IDc4LCAyODYgNDQiIHN0cm9rZT0iIzFmMmQzZCIgc3Ryb2tlLXdpZHRoPSIzIiBmaWxsPSJub25lIiBzdHJva2UtbGluZWNhcD0icm91bmQiLz48dGV4dCB4PSIyMDAiIHk9IjkyIiBmb250LXNpemU9IjEyIiBmaWxsPSIjOGE5NGE2IiBmb250LWZhbWlseT0ic2Fucy1zZXJpZiI+5a6i5oi3562+5a2XPC90ZXh0Pjwvc3ZnPg==';
BEGIN
    SELECT id INTO v_tenant FROM tnt_tenant WHERE code = 'demo';
    IF v_tenant IS NULL THEN
        RETURN;
    END IF;

    SELECT id INTO v_admin FROM sys_user WHERE tenant_id = v_tenant AND username = 'admin';
    SELECT id INTO v_dispatch FROM sys_user WHERE tenant_id = v_tenant AND username = 'dispatcher';
    SELECT id INTO v_finance FROM sys_user WHERE tenant_id = v_tenant AND username = 'finance';
    SELECT id INTO v_cs FROM sys_user WHERE tenant_id = v_tenant AND username = 'service';
    SELECT id INTO v_tech1 FROM sys_user WHERE tenant_id = v_tenant AND username = 'tech1';
    SELECT id INTO v_tech2 FROM sys_user WHERE tenant_id = v_tenant AND username = 'tech2';
    SELECT id INTO v_tech3 FROM sys_user WHERE tenant_id = v_tenant AND username = 'tech3';
    SELECT id INTO v_wh FROM inv_warehouse WHERE tenant_id = v_tenant AND code = 'WH-MAIN' LIMIT 1;
    SELECT id INTO v_mat2 FROM inv_material WHERE tenant_id = v_tenant AND material_no = 'MAT-0002';
    SELECT id INTO v_mat3 FROM inv_material WHERE tenant_id = v_tenant AND material_no = 'MAT-0003';
    SELECT id INTO v_mat4 FROM inv_material WHERE tenant_id = v_tenant AND material_no = 'MAT-0004';
    SELECT id INTO v_mat6 FROM inv_material WHERE tenant_id = v_tenant AND material_no = 'MAT-0006';
    SELECT id INTO v_article1 FROM knw_article WHERE tenant_id = v_tenant AND title = '空调不制冷且室外机不启动' LIMIT 1;
    SELECT id INTO v_article2 FROM knw_article WHERE tenant_id = v_tenant AND title = '滚筒洗衣机脱水异响与剧烈震动' LIMIT 1;
    SELECT id INTO v_article3 FROM knw_article WHERE tenant_id = v_tenant AND title = '办公室网络间歇性断连排查' LIMIT 1;
    SELECT id INTO v_plan_ent FROM tnt_plan WHERE code = 'ENTERPRISE';
    SELECT id INTO v_plan_pro FROM tnt_plan WHERE code = 'PRO';
    SELECT id INTO v_cus1 FROM cus_customer WHERE tenant_id = v_tenant AND customer_no = 'CUS-0001';
    SELECT id INTO v_dev1 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0001';

    -- ------------------------- 补充知识库文章 -------------------------
    INSERT INTO knw_article (tenant_id, title, category, device_type, fault_phenomenon, common_causes, check_steps, repair_solution, tools, recommended_parts, risk_tips, applicable_models, tags, created_by)
    VALUES
    (v_tenant, '燃气热水器点火失败与水温不稳', 'PLUMBING', '热水器',
     '开水后热水器不打火或点火后很快熄灭，出水温度忽冷忽热。',
     '1. 电池电量不足或电源接触不良；2. 水压过低或进水滤网堵塞；3. 点火针积碳、感应针老化；4. 燃气阀门未完全打开或气压不足。',
     '1. 检查电源/电池与燃气阀门；2. 拆洗进水滤网并测量水压；3. 清理点火针积碳并检查感应针位置；4. 检测燃气压力与排烟是否顺畅。',
     '更换电池或清理滤网后试机；点火针积碳用细砂纸清理并调整间距 3~5mm；感应针老化则更换同型号配件，完成后检测一氧化碳浓度。',
     '万用表、细砂纸、水压表、燃气检漏仪',
     '热水器点火针、感应针、进水滤网',
     '燃气作业必须关闭总阀并保持通风；严禁在密闭空间长时间试机；涉及燃气管路改动须由持证人员操作并告知客户。',
     '林内 RUS 系列、能率 GQ 系列、万和燃气热水器',
     '热水器,点火失败,水温不稳,燃气', v_admin),
    (v_tenant, '商用冷柜制冷效果差与压缩机频繁启停', 'APPLIANCE_CIRCUIT', '冷柜',
     '冷柜温度降不下来，压缩机启动几秒后停机，间隔几分钟再次启动。',
     '1. 冷凝器积灰散热不良；2. 启动器/启动电容损坏；3. 温控器探头漂移；4. 制冷剂泄漏或门封条老化。',
     '1. 检查冷凝器翅片积灰与风扇运转；2. 测量压缩机启动电流与绕组阻值；3. 校准温控探头；4. 检查门封条密封与管路是否有油迹。',
     '清理冷凝器并更换损坏的启动器；门封条老化则更换同尺寸密封条；若判定制冷剂泄漏需检漏补焊并抽真空定量加注。',
     '钳形电流表、万用表、温度计、压力表',
     '冷柜启动器、门封条、R290/R600a 制冷剂',
     '涉及易燃制冷剂必须防静电并保持通风；商用冷柜停机前提醒客户转移食材；动火作业须提前报备。',
     '星星 BC 系列、海尔 SC 系列商用冷柜',
     '冷柜,不制冷,压缩机,启动器', v_admin);
    SELECT id INTO v_article1 FROM knw_article WHERE tenant_id = v_tenant AND title = '空调不制冷且室外机不启动' LIMIT 1;
    SELECT id INTO v_article2 FROM knw_article WHERE tenant_id = v_tenant AND title = '滚筒洗衣机脱水异响与剧烈震动' LIMIT 1;
    SELECT id INTO v_article3 FROM knw_article WHERE tenant_id = v_tenant AND title = '办公室网络间歇性断连排查' LIMIT 1;

    -- ------------------------- 补充客户 -------------------------
    INSERT INTO cus_customer (tenant_id, customer_no, name, type, contact_name, phone, phone_alt, address, tags, level, source, remark)
    VALUES
    (v_tenant, 'CUS-0002', '上海云栖科技有限公司', 'ENTERPRISE', '陈志远', '13900002101', '021-58880001', '上海市徐汇区漕溪北路 88 号 5 楼', '企业,维保合同', 'IMPORTANT', '老客户转介绍', '办公楼中央空调与网络设备维保客户'),
    (v_tenant, 'CUS-0003', '李先生', 'PERSONAL', '李建国', '13900002102', NULL, '上海市闵行区莘庄镇莘松路 380 弄 12 号 602', '空调,洗衣机', 'NORMAL', '电话', '小区家庭客户'),
    (v_tenant, 'CUS-0004', '赵女士', 'PERSONAL', '赵敏', '13900002103', NULL, '上海市静安区南京西路 1266 号 3 单元 902', '热水器', 'NORMAL', '线上', '线上咨询后由客服录入'),
    (v_tenant, 'CUS-0005', '沪上食府餐饮管理有限公司', 'ENTERPRISE', '周海涛', '13900002104', '021-63220005', '上海市黄浦区人民路 600 号 2 楼', '商用,餐饮', 'VIP', '渠道', '门店冷柜与后厨设备长期服务');
    SELECT id INTO v_cus2 FROM cus_customer WHERE tenant_id = v_tenant AND customer_no = 'CUS-0002';
    SELECT id INTO v_cus3 FROM cus_customer WHERE tenant_id = v_tenant AND customer_no = 'CUS-0003';
    SELECT id INTO v_cus4 FROM cus_customer WHERE tenant_id = v_tenant AND customer_no = 'CUS-0004';
    SELECT id INTO v_cus5 FROM cus_customer WHERE tenant_id = v_tenant AND customer_no = 'CUS-0005';

    -- ------------------------- 补充设备 -------------------------
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status, remark)
    SELECT v_tenant, v_cus2, 'DEV-0002', '大金中央空调多联机', cat.id, '大金', 'RUXYQ8BA', 'SN-DAIKIN-20230002',
           '上海市徐汇区漕溪北路 88 号 5 楼机房', date '2023-04-20', date '2023-05-01', date '2023-05-01', date '2026-04-30', 'NORMAL', '办公楼 5 楼整层覆盖'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'CENTRAL_AC' LIMIT 1;
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status)
    SELECT v_tenant, v_cus3, 'DEV-0003', '美的 1.5 匹挂机空调', cat.id, '美的', 'KFR-35GW/N8XHC1', 'SN-MIDEA-20240003',
           '上海市闵行区莘庄镇莘松路 380 弄 12 号 602 主卧', date '2024-05-20', date '2024-06-01', date '2024-06-01', date '2027-05-31', 'NORMAL'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'AC' LIMIT 1;
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status)
    SELECT v_tenant, v_cus3, 'DEV-0004', '海尔滚筒洗衣机', cat.id, '海尔', 'EG100MATE2S', 'SN-HAIER-20240004',
           '上海市闵行区莘庄镇莘松路 380 弄 12 号 602 阳台', date '2024-08-25', date '2024-09-01', date '2024-09-01', date '2027-08-31', 'NORMAL'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'WASHER' LIMIT 1;
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status)
    SELECT v_tenant, v_cus4, 'DEV-0005', '林内燃气热水器 16L', cat.id, '林内', 'RUS-16E55CFH', 'SN-RINNAI-20240005',
           '上海市静安区南京西路 1266 号 3 单元 902 厨房', date '2024-01-05', date '2024-01-10', date '2024-01-10', date '2027-01-09', 'NORMAL'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'WATER_HEATER' LIMIT 1;
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status)
    SELECT v_tenant, v_cus5, 'DEV-0006', '星星商用四门冷柜', cat.id, '星星', 'BC-400F', 'SN-XINGXING-20240006',
           '上海市黄浦区人民路 600 号 2 楼后厨', date '2024-03-20', date '2024-04-01', date '2024-04-01', date '2027-03-31', 'NORMAL'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'FRIDGE' LIMIT 1;
    INSERT INTO ast_device (tenant_id, customer_id, device_no, name, category_id, brand, model, sn, location, purchase_date, install_date, warranty_start, warranty_end, status, remark)
    SELECT v_tenant, v_cus2, 'DEV-0007', '华为接入交换机', cat.id, '华为', 'S5735-L24T4S', 'SN-HUAWEI-20240007',
           '上海市徐汇区漕溪北路 88 号 5 楼机房', date '2024-01-20', date '2024-02-01', date '2024-02-01', date '2027-01-31', 'NORMAL', '24 口千兆接入交换机'
    FROM ast_device_category cat WHERE cat.tenant_id = v_tenant AND cat.code = 'IT' LIMIT 1;
    SELECT id INTO v_dev2 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0002';
    SELECT id INTO v_dev3 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0003';
    SELECT id INTO v_dev4 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0004';
    SELECT id INTO v_dev5 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0005';
    SELECT id INTO v_dev6 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0006';
    SELECT id INTO v_dev7 FROM ast_device WHERE tenant_id = v_tenant AND device_no = 'DEV-0007';

    -- ------------------------- 客户跟进记录 -------------------------
    INSERT INTO cus_follow_record (tenant_id, customer_id, content, next_follow_at, created_by, created_by_name, created_at) VALUES
    (v_tenant, v_cus1, '电话回访空调维修效果，客户表示制冷正常，对收费明细满意。', now() + interval '90 days', v_admin, '张明', now() - interval '11 days'),
    (v_tenant, v_cus2, '与企业行政确认年度维保合同续签意向，对方表示年底前走内部审批。', now() + interval '20 days', v_admin, '张明', now() - interval '6 days'),
    (v_tenant, v_cus5, '上门处理投诉后回访，店长希望下次保养提前一天电话确认。', NULL, v_cs, '刘洋', now() - interval '1 day');

    -- ------------------------- 排班（今天与明天） -------------------------
    INSERT INTO dsp_schedule (tenant_id, technician_id, work_date, shift, area, remark, created_by) VALUES
    (v_tenant, v_tech1, current_date, 'FULL', '浦东新区,徐汇区', '正常排班', v_dispatch),
    (v_tenant, v_tech2, current_date, 'FULL', '闵行区,浦东新区', '正常排班', v_dispatch),
    (v_tenant, v_tech3, current_date, 'FULL', '静安区,黄浦区', '正常排班', v_dispatch),
    (v_tenant, v_tech1, current_date + 1, 'FULL', '浦东新区,徐汇区', '正常排班', v_dispatch),
    (v_tenant, v_tech2, current_date + 1, 'MORNING', '闵行区', '上午半天班', v_dispatch),
    (v_tenant, v_tech3, current_date + 1, 'FULL', '静安区,黄浦区', '正常排班', v_dispatch)
    ON CONFLICT (tenant_id, technician_id, work_date) DO NOTHING;

    -- =====================================================================
    -- 工单 1：已完成（王女士 / 格力空调 / 孙师傅），含报价、收款、服务记录、签名、评价
    -- =====================================================================
    v_t := now() - interval '12 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, actual_amount, status, sla_deadline,
                           completed_at, review_invited, sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0001', v_cus1, '王女士', '13800000009', v_dev1, '上海市浦东新区世纪大道 100 号 2 单元 501',
            'AIR_CONDITIONER', '空调不制冷，室外机风扇与压缩机均不启动，偶有嗡嗡声。', 'HIGH', 'PHONE',
            v_t + interval '4 hours', v_tech1, v_admin, 300.00, 243.80, 'COMPLETED', v_t + interval '8 hours',
            v_t + interval '6 hours', 1, '王女士', v_t + interval '5 hours 50 minutes', v_t, v_t + interval '6 hours')
    RETURNING id INTO v_o1;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o1, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o1, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '20 minutes'),
    (v_tenant, v_o1, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给孙师傅：技能与区域双匹配', v_t + interval '35 minutes'),
    (v_tenant, v_o1, 'PENDING_ACCEPT', 'ACCEPTED', v_tech1, '孙师傅', '技师接单', v_t + interval '50 minutes'),
    (v_tenant, v_o1, 'ACCEPTED', 'PENDING_VISIT', v_tech1, '孙师傅', '技师已出发', v_t + interval '70 minutes'),
    (v_tenant, v_o1, 'PENDING_VISIT', 'IN_SERVICE', v_tech1, '孙师傅', '技师到达现场', v_t + interval '100 minutes'),
    (v_tenant, v_o1, 'IN_SERVICE', 'PENDING_QUOTE', v_tech1, '孙师傅', '检测完成，发起报价', v_t + interval '150 minutes'),
    (v_tenant, v_o1, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '180 minutes'),
    (v_tenant, v_o1, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价，继续维修', v_t + interval '210 minutes'),
    (v_tenant, v_o1, 'IN_SERVICE', 'PENDING_REVIEW', v_tech1, '孙师傅', '维修完成，提交复核', v_t + interval '300 minutes'),
    (v_tenant, v_o1, 'PENDING_REVIEW', 'PENDING_PAYMENT', v_admin, '张明', '复核通过', v_t + interval '320 minutes'),
    (v_tenant, v_o1, 'PENDING_PAYMENT', 'COMPLETED', v_finance, '陈静', '收齐款项，工单自动完成', v_t + interval '6 hours');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o1, 'QT-DEMO-0001', 1, 'CONFIRMED', 250.00, 20.00, 0.0600, 13.80, 243.80, '首次报价，含上门费与启动电容', v_admin, v_admin,
            v_t + interval '170 minutes', v_t + interval '180 minutes', v_t + interval '210 minutes', v_t + interval '150 minutes', v_t + interval '210 minutes')
    RETURNING id INTO v_q1;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q1, 'LABOR', '上门维修费', 1, 150.00, 150.00, '含检测与更换工时');
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, material_id, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q1, 'MATERIAL', '空调压缩机启动电容', v_mat2, 1, 100.00, 100.00, 'CBB65 35uF/450V');

    INSERT INTO fin_payment (tenant_id, order_id, quote_id, payment_no, amount, method, idempotency_key, remark, operator_id, paid_at, created_at)
    VALUES (v_tenant, v_o1, v_q1, 'PAY-DEMO-0001', 243.80, 'CASH', 'seed-pay-o1', '线下收款登记', v_finance,
            v_t + interval '5 hours 55 minutes', v_t + interval '5 hours 55 minutes')
    RETURNING id INTO v_pay1;

    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o1, v_tech1, '启动电容容量衰减（标称 35uF 实测 12uF，顶部轻微鼓包），压缩机绕组阻值正常。',
            '断电并放电 → 拆下旧 CBB65 电容 → 更换同规格 35uF/450V 电容 → 恢复供电试机，测量运行电流稳定。',
            '更换电容后制冷恢复正常，室外机启动平稳，出风口温度 12℃。', v_t + interval '100 minutes', v_t + interval '110 minutes', v_t + interval '290 minutes',
            v_t + interval '100 minutes', v_t + interval '290 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o1, '王女士', v_signature, v_t + interval '5 hours 50 minutes', v_t + interval '5 hours 50 minutes');

    INSERT INTO aft_review (tenant_id, order_id, customer_id, technician_id, rating_overall, rating_attitude, rating_quality, rating_speed, content, created_at)
    VALUES (v_tenant, v_o1, v_cus1, v_tech1, 5, 5, 5, 4, '孙师傅上门很准时，很快就找到了空调不制冷的原因，更换电容后制冷恢复正常，收费透明。', v_t + interval '8 hours');

    INSERT INTO ast_device_history (tenant_id, device_id, order_id, type, summary, technician_id, occurred_at, created_at)
    VALUES (v_tenant, v_dev1, v_o1, 'REPAIR', '更换空调压缩机启动电容，制冷恢复正常', v_tech1, v_t + interval '6 hours', v_t + interval '6 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o1, v_tech1, 'AI_RECOMMEND', 96.5, '技能与区域双匹配，系统推荐技师', v_admin, v_t + interval '35 minutes');

    INSERT INTO inv_stock_log (tenant_id, material_id, warehouse_id, type, quantity, before_qty, after_qty, unit_cost, order_id, ref_no, remark, operator_id, created_at) VALUES
    (v_tenant, v_mat2, v_wh, 'OUT', 2, 20, 18, 18.00, v_o1, 'WO-DEMO-0001', '维修领料：空调压缩机启动电容', v_tech1, v_t + interval '250 minutes');
    UPDATE inv_stock SET quantity = quantity - 2, updated_at = now() WHERE tenant_id = v_tenant AND material_id = v_mat2 AND warehouse_id = v_wh;

    -- =====================================================================
    -- 工单 2：已关闭（云栖科技 / 中央空调保养 / 合同来源），含全额收款与部分退款、评价
    -- =====================================================================
    v_t := now() - interval '8 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, actual_amount, status, sla_deadline,
                           completed_at, closed_at, review_invited, sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0002', v_cus2, '陈志远', '13900002101', v_dev2, '上海市徐汇区漕溪北路 88 号 5 楼',
            'AIR_CONDITIONER', '中央空调换季保养：清洗滤网、检查冷媒压力与冷凝水排放。', 'NORMAL', 'CONTRACT',
            v_t + interval '3 hours', v_tech1, v_admin, 1300.00, 1200.00, 'CLOSED', v_t + interval '2 days',
            v_t + interval '5 hours', v_t + interval '29 hours', 1, '陈志远', v_t + interval '4 hours 50 minutes', v_t, v_t + interval '29 hours')
    RETURNING id INTO v_o2;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o2, NULL, 'PENDING_AUDIT', v_admin, '张明', '合同保养计划生成工单', v_t),
    (v_tenant, v_o2, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o2, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给孙师傅', v_t + interval '20 minutes'),
    (v_tenant, v_o2, 'PENDING_ACCEPT', 'ACCEPTED', v_tech1, '孙师傅', '技师接单', v_t + interval '30 minutes'),
    (v_tenant, v_o2, 'ACCEPTED', 'PENDING_VISIT', v_tech1, '孙师傅', '技师已出发', v_t + interval '45 minutes'),
    (v_tenant, v_o2, 'PENDING_VISIT', 'IN_SERVICE', v_tech1, '孙师傅', '技师到达现场', v_t + interval '70 minutes'),
    (v_tenant, v_o2, 'IN_SERVICE', 'PENDING_QUOTE', v_tech1, '孙师傅', '保养项目确认，发起报价', v_t + interval '150 minutes'),
    (v_tenant, v_o2, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '160 minutes'),
    (v_tenant, v_o2, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价', v_t + interval '170 minutes'),
    (v_tenant, v_o2, 'IN_SERVICE', 'PENDING_REVIEW', v_tech1, '孙师傅', '保养完成，提交复核', v_t + interval '250 minutes'),
    (v_tenant, v_o2, 'PENDING_REVIEW', 'PENDING_PAYMENT', v_admin, '张明', '复核通过', v_t + interval '270 minutes'),
    (v_tenant, v_o2, 'PENDING_PAYMENT', 'COMPLETED', v_finance, '陈静', '收齐款项，工单自动完成', v_t + interval '5 hours'),
    (v_tenant, v_o2, 'COMPLETED', 'CLOSED', v_admin, '张明', '回访完成，工单归档关闭', v_t + interval '29 hours');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o2, 'QT-DEMO-0002', 1, 'CONFIRMED', 1300.00, 0.00, 0.0000, 0.00, 1300.00, '中央空调季度保养（含排水管更换）', v_admin, v_admin,
            v_t + interval '155 minutes', v_t + interval '160 minutes', v_t + interval '170 minutes', v_t + interval '150 minutes', v_t + interval '170 minutes')
    RETURNING id INTO v_q2;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q2, 'LABOR', '中央空调季度保养服务费', 1, 1200.00, 1200.00, '含滤网清洗、冷媒压力检测、冷凝水排放检查');
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, material_id, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q2, 'MATERIAL', '空调排水管', v_mat3, 2, 50.00, 100.00, '更换老化排水管 2 根');

    INSERT INTO fin_payment (tenant_id, order_id, quote_id, payment_no, amount, method, idempotency_key, remark, operator_id, paid_at, created_at)
    VALUES (v_tenant, v_o2, v_q2, 'PAY-DEMO-0002', 1300.00, 'BANK', 'seed-pay-o2', '对公转账收款', v_finance,
            v_t + interval '4 hours 55 minutes', v_t + interval '4 hours 55 minutes')
    RETURNING id INTO v_pay2;
    INSERT INTO fin_refund (tenant_id, payment_id, order_id, refund_no, amount, reason, status, idempotency_key, operator_id, created_at)
    VALUES (v_tenant, v_pay2, v_o2, 'REF-DEMO-0001', 100.00, '保养回访补偿（减免部分费用）', 'SUCCESS', 'seed-refund-o2', v_finance, v_t + interval '29 hours');

    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o2, v_tech1, '中央空调多联机运行正常，滤网积灰较多，冷凝水排水管局部老化开裂，冷媒压力略低。',
            '清洗全部室内机滤网 → 检查并补充冷媒至标准压力 → 更换老化排水管 2 根 → 排水试验并清理现场。',
            '保养完成，制冷制热正常，冷凝水排放顺畅，已告知下次保养时间。', v_t + interval '70 minutes', v_t + interval '80 minutes', v_t + interval '240 minutes',
            v_t + interval '70 minutes', v_t + interval '240 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o2, '陈志远', v_signature, v_t + interval '4 hours 50 minutes', v_t + interval '4 hours 50 minutes');
    INSERT INTO aft_review (tenant_id, order_id, customer_id, technician_id, rating_overall, rating_attitude, rating_quality, rating_speed, content, created_at)
    VALUES (v_tenant, v_o2, v_cus2, v_tech1, 4, 4, 4, 5, '保养师傅很专业，还提醒了日常使用注意事项，就是报价说明可以再详细一点。', v_t + interval '8 hours');
    INSERT INTO ast_device_history (tenant_id, device_id, order_id, type, summary, technician_id, occurred_at, created_at)
    VALUES (v_tenant, v_dev2, v_o2, 'MAINTAIN', '中央空调季度保养：清洗滤网、补充冷媒、更换排水管', v_tech1, v_t + interval '5 hours', v_t + interval '5 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o2, v_tech1, 'MANUAL', 92.0, '合同客户指定熟悉中央空调的技师', v_admin, v_t + interval '20 minutes');
    INSERT INTO inv_stock_log (tenant_id, material_id, warehouse_id, type, quantity, before_qty, after_qty, unit_cost, order_id, ref_no, remark, operator_id, created_at) VALUES
    (v_tenant, v_mat3, v_wh, 'OUT', 2, 20, 18, 6.00, v_o2, 'WO-DEMO-0002', '保养领料：空调排水管', v_tech1, v_t + interval '200 minutes'),
    (v_tenant, v_mat6, v_wh, 'OUT', 2, 20, 18, 1.50, v_o2, 'WO-DEMO-0002', '保养领料：生料带', v_tech1, v_t + interval '200 minutes');
    UPDATE inv_stock SET quantity = quantity - 2, updated_at = now() WHERE tenant_id = v_tenant AND material_id = v_mat3 AND warehouse_id = v_wh;
    UPDATE inv_stock SET quantity = quantity - 2, updated_at = now() WHERE tenant_id = v_tenant AND material_id = v_mat6 AND warehouse_id = v_wh;

    -- =====================================================================
    -- 工单 3：待收款（李先生 / 洗衣机 / 吴师傅），已收 200，未收 180
    -- =====================================================================
    v_t := now() - interval '3 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, actual_amount, status, sla_deadline,
                           review_invited, sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0003', v_cus3, '李建国', '13900002102', v_dev4, '上海市闵行区莘庄镇莘松路 380 弄 12 号 602',
            'APPLIANCE_CIRCUIT', '滚筒洗衣机脱水时机身剧烈晃动并伴随金属撞击声，转速提升困难。', 'HIGH', 'WALK_IN',
            v_t + interval '2 hours', v_tech3, v_admin, 420.00, 380.00, 'PENDING_PAYMENT', v_t + interval '8 hours',
            1, '李建国', v_t + interval '4 hours 50 minutes', v_t, v_t + interval '5 hours')
    RETURNING id INTO v_o3;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o3, NULL, 'PENDING_AUDIT', v_admin, '张明', '门店受理创建工单', v_t),
    (v_tenant, v_o3, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '15 minutes'),
    (v_tenant, v_o3, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给吴师傅', v_t + interval '30 minutes'),
    (v_tenant, v_o3, 'PENDING_ACCEPT', 'ACCEPTED', v_tech3, '吴师傅', '技师接单', v_t + interval '45 minutes'),
    (v_tenant, v_o3, 'ACCEPTED', 'PENDING_VISIT', v_tech3, '吴师傅', '技师已出发', v_t + interval '60 minutes'),
    (v_tenant, v_o3, 'PENDING_VISIT', 'IN_SERVICE', v_tech3, '吴师傅', '技师到达现场', v_t + interval '110 minutes'),
    (v_tenant, v_o3, 'IN_SERVICE', 'PENDING_QUOTE', v_tech3, '吴师傅', '检查完成，需成对更换减震器', v_t + interval '150 minutes'),
    (v_tenant, v_o3, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '165 minutes'),
    (v_tenant, v_o3, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价', v_t + interval '180 minutes'),
    (v_tenant, v_o3, 'IN_SERVICE', 'PENDING_REVIEW', v_tech3, '吴师傅', '维修完成，提交复核', v_t + interval '250 minutes'),
    (v_tenant, v_o3, 'PENDING_REVIEW', 'PENDING_PAYMENT', v_admin, '张明', '复核通过，待收取尾款', v_t + interval '270 minutes');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o3, 'QT-DEMO-0003', 1, 'CONFIRMED', 400.00, 20.00, 0.0000, 0.00, 380.00, '拆机检修并成对更换减震器', v_admin, v_admin,
            v_t + interval '160 minutes', v_t + interval '165 minutes', v_t + interval '180 minutes', v_t + interval '150 minutes', v_t + interval '180 minutes')
    RETURNING id INTO v_q3;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q3, 'LABOR', '洗衣机拆机检修费', 1, 200.00, 200.00, '拆装内筒检查减震器与配重块'),
    (v_tenant, v_q3, 'MATERIAL', '洗衣机减震器（成对更换）', 2, 100.00, 200.00, '原厂同型号减震器');
    INSERT INTO fin_payment (tenant_id, order_id, quote_id, payment_no, amount, method, idempotency_key, remark, operator_id, paid_at, created_at)
    VALUES (v_tenant, v_o3, v_q3, 'PAY-DEMO-0003', 200.00, 'CASH', 'seed-pay-o3', '线下收款登记（部分收款，尾款待收）', v_finance,
            v_t + interval '5 hours 10 minutes', v_t + interval '5 hours 10 minutes')
    RETURNING id INTO v_pay3;

    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o3, v_tech3, '运输螺栓已拆，左右减震器均漏油失效，内筒配重块固定螺栓轻微松动，地面基本水平。',
            '断电放水 → 拆下后盖与内筒连接件 → 成对更换减震器 → 紧固配重块螺栓并调平地脚 → 空筒高速脱水测试。',
            '更换减震器后高速脱水运行平稳，无异响。', v_t + interval '110 minutes', v_t + interval '120 minutes', v_t + interval '240 minutes',
            v_t + interval '110 minutes', v_t + interval '240 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o3, '李建国', v_signature, v_t + interval '4 hours 50 minutes', v_t + interval '4 hours 50 minutes');
    INSERT INTO ast_device_history (tenant_id, device_id, order_id, type, summary, technician_id, occurred_at, created_at)
    VALUES (v_tenant, v_dev4, v_o3, 'REPAIR', '成对更换洗衣机减震器并紧固配重块', v_tech3, v_t + interval '5 hours', v_t + interval '5 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o3, v_tech3, 'MANUAL', 78.0, '家电电路技能匹配，就近派单', v_dispatch, v_t + interval '30 minutes');

    -- =====================================================================
    -- 工单 4：服务中（赵女士 / 燃气热水器 / 周师傅），已到达现场
    -- =====================================================================
    v_t := now() - interval '20 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0004', v_cus4, '赵敏', '13900002103', v_dev5, '上海市静安区南京西路 1266 号 3 单元 902',
            'PLUMBING', '燃气热水器底部渗水，热水出水变小，需要检查进水接头与滤网。', 'HIGH', 'PHONE',
            now() - interval '3 hours', v_tech2, v_admin, 260.00, 'IN_SERVICE', v_t + interval '24 hours', v_t, now() - interval '2 hours')
    RETURNING id INTO v_o4;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o4, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o4, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o4, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给周师傅', v_t + interval '20 minutes'),
    (v_tenant, v_o4, 'PENDING_ACCEPT', 'ACCEPTED', v_tech2, '周师傅', '技师接单', v_t + interval '30 minutes'),
    (v_tenant, v_o4, 'ACCEPTED', 'PENDING_VISIT', v_tech2, '周师傅', '技师已出发', v_t + interval '45 minutes'),
    (v_tenant, v_o4, 'PENDING_VISIT', 'IN_SERVICE', v_tech2, '周师傅', '技师到达现场', now() - interval '2 hours');
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, created_at, updated_at)
    VALUES (v_tenant, v_o4, v_tech2, '进水接头密封圈老化导致渗水，进水滤网堵塞造成热水出水变小，现场等待配件报价确认。', NULL, NULL,
            now() - interval '2 hours', now() - interval '110 minutes', now() - interval '2 hours', now() - interval '110 minutes');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o4, v_tech2, 'MANUAL', 81.0, '给排水技能匹配，静安区就近派单', v_dispatch, v_t + interval '20 minutes');

    -- =====================================================================
    -- 工单 5：待客户确认（沪上食府 / 冷柜 / 吴师傅），报价已发送 560 元
    -- =====================================================================
    v_t := now() - interval '27 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0005', v_cus5, '周海涛', '13900002104', v_dev6, '上海市黄浦区人民路 600 号 2 楼后厨',
            'APPLIANCE_CIRCUIT', '商用冷柜制冷效果差，压缩机启动几秒后停机并频繁启停，后厨食材存放受影响。', 'URGENT', 'PHONE',
            v_t + interval '2 hours', v_tech3, v_admin, 600.00, 'PENDING_CONFIRM', v_t + interval '6 hours', v_t, now() - interval '22 hours')
    RETURNING id INTO v_o5;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o5, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单，加急处理', v_t),
    (v_tenant, v_o5, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o5, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给吴师傅', v_t + interval '20 minutes'),
    (v_tenant, v_o5, 'PENDING_ACCEPT', 'ACCEPTED', v_tech3, '吴师傅', '技师接单', v_t + interval '35 minutes'),
    (v_tenant, v_o5, 'ACCEPTED', 'PENDING_VISIT', v_tech3, '吴师傅', '技师已出发', v_t + interval '50 minutes'),
    (v_tenant, v_o5, 'PENDING_VISIT', 'IN_SERVICE', v_tech3, '吴师傅', '技师到达现场', v_t + interval '90 minutes'),
    (v_tenant, v_o5, 'IN_SERVICE', 'PENDING_QUOTE', v_tech3, '吴师傅', '诊断完成，发起报价', v_t + interval '150 minutes'),
    (v_tenant, v_o5, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单已发送，等待客户确认', v_t + interval '300 minutes');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, created_at, updated_at)
    VALUES (v_tenant, v_o5, 'QT-DEMO-0004', 1, 'SENT', 560.00, 0.00, 0.0000, 0.00, 560.00, '更换压缩机启动器（2 个）并保养冷凝器', v_admin, v_admin,
            v_t + interval '210 minutes', v_t + interval '300 minutes', v_t + interval '150 minutes', v_t + interval '300 minutes')
    RETURNING id INTO v_q4;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q4, 'LABOR', '上门检测维修费（加急）', 1, 220.00, 220.00, '加急上门，含冷凝器清理保养'),
    (v_tenant, v_q4, 'MATERIAL', '商用冷柜压缩机启动器', 2, 170.00, 340.00, '原厂同型号启动器，成对更换');
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, created_at, updated_at)
    VALUES (v_tenant, v_o5, v_tech3, '冷凝器翅片积灰严重，启动器触点烧蚀导致压缩机启动后立即停机。已清理冷凝器，等待客户确认报价后更换启动器。', NULL, NULL,
            v_t + interval '90 minutes', v_t + interval '100 minutes', v_t + interval '90 minutes', v_t + interval '100 minutes');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o5, v_tech3, 'MANUAL', 79.5, '黄浦区就近派单，家电电路技能匹配', v_dispatch, v_t + interval '20 minutes');

    -- =====================================================================
    -- 工单 6：待报价（云栖科技 / 网络交换机 / 周师傅），含草稿报价 290 元
    -- =====================================================================
    v_t := now() - interval '24 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0006', v_cus2, '陈志远', '13900002101', v_dev7, '上海市徐汇区漕溪北路 88 号 5 楼机房',
            'IT_DEVICE', '办公区多个工位不定时掉线，重启交换机后恢复，一段时间后再次出现。', 'HIGH', 'ONLINE',
            v_t + interval '3 hours', v_tech2, v_admin, 320.00, 'PENDING_QUOTE', v_t + interval '8 hours', v_t, v_t + interval '3 hours')
    RETURNING id INTO v_o6;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o6, NULL, 'PENDING_AUDIT', NULL, '系统', '在线报修自动建单', v_t),
    (v_tenant, v_o6, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '15 minutes'),
    (v_tenant, v_o6, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给周师傅', v_t + interval '30 minutes'),
    (v_tenant, v_o6, 'PENDING_ACCEPT', 'ACCEPTED', v_tech2, '周师傅', '技师接单', v_t + interval '50 minutes'),
    (v_tenant, v_o6, 'ACCEPTED', 'PENDING_VISIT', v_tech2, '周师傅', '技师已出发', v_t + interval '70 minutes'),
    (v_tenant, v_o6, 'PENDING_VISIT', 'IN_SERVICE', v_tech2, '周师傅', '技师到达现场', v_t + interval '110 minutes'),
    (v_tenant, v_o6, 'IN_SERVICE', 'PENDING_QUOTE', v_tech2, '周师傅', '定位到端口环路与水晶头氧化，创建报价草稿', v_t + interval '180 minutes');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, created_at, updated_at)
    VALUES (v_tenant, v_o6, 'QT-DEMO-0005', 1, 'DRAFT', 290.00, 0.00, 0.0000, 0.00, 290.00, '网络断连排查并重做氧化水晶头', v_admin, v_t + interval '180 minutes', v_t + interval '180 minutes')
    RETURNING id INTO v_q5;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q5, 'LABOR', '网络故障排查费', 1, 200.00, 200.00, '交换机端口排查与环路治理'),
    (v_tenant, v_q5, 'MATERIAL', '超五类网络跳线', 2, 45.00, 90.00, '更换氧化跳线 2 根');
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, created_at, updated_at)
    VALUES (v_tenant, v_o6, v_tech2, '交换机 7 号端口存在环路，部分工位跳线水晶头氧化压接不良。', NULL, NULL,
            v_t + interval '110 minutes', v_t + interval '120 minutes', v_t + interval '110 minutes', v_t + interval '120 minutes');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o6, v_tech2, 'MANUAL', 88.0, 'IT 设备技能匹配，徐汇区有排班', v_dispatch, v_t + interval '30 minutes');

    -- =====================================================================
    -- 工单 7：待复核（李先生 / 美的空调 / 孙师傅），已确认报价 320 元
    -- =====================================================================
    v_t := now() - interval '2 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline,
                           sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0007', v_cus3, '李建国', '13900002102', v_dev3, '上海市闵行区莘庄镇莘松路 380 弄 12 号 602 主卧',
            'AIR_CONDITIONER', '空调制热效果差，出风温度低，室外机结霜严重。', 'NORMAL', 'PHONE',
            v_t + interval '4 hours', v_tech1, v_admin, 320.00, 'PENDING_REVIEW', v_t + interval '12 hours',
            '李建国', v_t + interval '6 hours', v_t, now() - interval '42 hours')
    RETURNING id INTO v_o7;

    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o7, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o7, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '15 minutes'),
    (v_tenant, v_o7, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给孙师傅', v_t + interval '30 minutes'),
    (v_tenant, v_o7, 'PENDING_ACCEPT', 'ACCEPTED', v_tech1, '孙师傅', '技师接单', v_t + interval '50 minutes'),
    (v_tenant, v_o7, 'ACCEPTED', 'PENDING_VISIT', v_tech1, '孙师傅', '技师已出发', v_t + interval '70 minutes'),
    (v_tenant, v_o7, 'PENDING_VISIT', 'IN_SERVICE', v_tech1, '孙师傅', '技师到达现场', v_t + interval '110 minutes'),
    (v_tenant, v_o7, 'IN_SERVICE', 'PENDING_QUOTE', v_tech1, '孙师傅', '检测到温度传感器阻值漂移，发起报价', v_t + interval '170 minutes'),
    (v_tenant, v_o7, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '180 minutes'),
    (v_tenant, v_o7, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价', v_t + interval '195 minutes'),
    (v_tenant, v_o7, 'IN_SERVICE', 'PENDING_REVIEW', v_tech1, '孙师傅', '更换传感器并测试制热正常，提交复核', v_t + interval '320 minutes');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o7, 'QT-DEMO-0006', 1, 'CONFIRMED', 320.00, 0.00, 0.0000, 0.00, 320.00, '更换空调温度传感器', v_admin, v_admin,
            v_t + interval '175 minutes', v_t + interval '180 minutes', v_t + interval '195 minutes', v_t + interval '170 minutes', v_t + interval '195 minutes')
    RETURNING id INTO v_q6;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q6, 'LABOR', '空调上门检修费', 1, 160.00, 160.00, '含检测与更换工时'),
    (v_tenant, v_q6, 'MATERIAL', '空调温度传感器', 1, 160.00, 160.00, '原厂 NTC 传感器');
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o7, v_tech1, '室内机管温传感器阻值漂移，导致主板误判化霜条件，室外机频繁结霜。',
            '拔电 → 更换室内机 NTC 管温传感器 → 上电复位并进入制热模式测试 20 分钟。',
            '制热恢复正常，出风温度 42℃，室外机化霜正常。', v_t + interval '110 minutes', v_t + interval '120 minutes', v_t + interval '310 minutes',
            v_t + interval '110 minutes', v_t + interval '310 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o7, '李建国', v_signature, v_t + interval '6 hours', v_t + interval '6 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o7, v_tech1, 'AI_RECOMMEND', 94.5, '技能与区域双匹配，系统推荐技师', v_admin, v_t + interval '30 minutes');

    -- =====================================================================
    -- 工单 8：待派单（王女士 / 格力空调 / 未指派），用于派单推荐演示
    -- =====================================================================
    v_t := now() - interval '4 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0008', v_cus1, '王女士', '13800000009', v_dev1, '上海市浦东新区世纪大道 100 号 2 单元 501',
            'AIR_CONDITIONER', '空调室内机漏水，墙面出现水渍，需要检查排水管与接水盘。', 'NORMAL', 'ONLINE',
            now() + interval '4 hours', v_admin, 150.00, 'PENDING_DISPATCH', v_t + interval '24 hours', v_t, v_t + interval '15 minutes')
    RETURNING id INTO v_o8;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o8, NULL, 'PENDING_AUDIT', NULL, '系统', '在线报修自动建单', v_t),
    (v_tenant, v_o8, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过，等待派单', v_t + interval '15 minutes');

    -- =====================================================================
    -- 工单 9：待接单（赵女士 / 燃气热水器 / 周师傅）
    -- =====================================================================
    v_t := now() - interval '6 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0009', v_cus4, '赵敏', '13900002103', v_dev5, '上海市静安区南京西路 1266 号 3 单元 902',
            'PLUMBING', '燃气热水器点火失败，偶尔能打着火但很快熄灭。', 'HIGH', 'PHONE',
            now() + interval '2 hours', v_tech2, v_admin, 180.00, 'PENDING_ACCEPT', v_t + interval '18 hours', v_t, v_t + interval '30 minutes')
    RETURNING id INTO v_o9;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o9, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o9, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o9, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给周师傅', v_t + interval '30 minutes');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o9, v_tech2, 'MANUAL', 83.5, '给排水技能匹配，技师待接单', v_dispatch, v_t + interval '30 minutes');

    -- =====================================================================
    -- 工单 10：待审核（李先生 / 洗衣机 / 在线报修），今日新建
    -- =====================================================================
    v_t := now() - interval '1 hour';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, creator_id, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0010', v_cus3, '李建国', '13900002102', v_dev4, '上海市闵行区莘庄镇莘松路 380 弄 12 号 602 阳台',
            'APPLIANCE_CIRCUIT', '洗衣机进水后不排水，面板提示 E3 故障代码。', 'HIGH', 'ONLINE',
            now() + interval '1 day', NULL, 'PENDING_AUDIT', v_t + interval '4 hours', v_t, v_t)
    RETURNING id INTO v_o10;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o10, NULL, 'PENDING_AUDIT', NULL, '系统', '在线报修自动建单，等待客服审核', v_t);

    -- =====================================================================
    -- 工单 11：已取消（赵女士）
    -- =====================================================================
    v_t := now() - interval '6 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, creator_id, status, cancel_reason, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0011', v_cus4, '赵敏', '13900002103', v_dev5, '上海市静安区南京西路 1266 号 3 单元 902',
            'PLUMBING', '咨询热水器安装位置调整费用。', 'LOW', 'PHONE',
            v_t + interval '3 hours', v_admin, 'CANCELLED', '客户重复下单，取消本次工单', v_t, v_t + interval '30 minutes')
    RETURNING id INTO v_o11;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o11, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话咨询创建工单', v_t),
    (v_tenant, v_o11, 'PENDING_AUDIT', 'CANCELLED', v_admin, '张明', '客户重复下单，取消本次工单', v_t + interval '30 minutes');

    -- =====================================================================
    -- 工单 12：已接单（云栖科技 / 中央空调 / 吴师傅），预约明天上门
    -- =====================================================================
    v_t := now() - interval '26 hours';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, status, sla_deadline, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0012', v_cus2, '陈志远', '13900002101', v_dev2, '上海市徐汇区漕溪北路 88 号 5 楼',
            'AIR_CONDITIONER', '中央空调出风有异味，客户要求清洗风道与滤网。', 'NORMAL', 'PHONE',
            now() + interval '1 day' + interval '2 hours', v_tech3, v_admin, 280.00, 'ACCEPTED', v_t + interval '2 days', v_t, v_t + interval '1 hour')
    RETURNING id INTO v_o12;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o12, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o12, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o12, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给吴师傅', v_t + interval '25 minutes'),
    (v_tenant, v_o12, 'PENDING_ACCEPT', 'ACCEPTED', v_tech3, '吴师傅', '技师接单，按预约时间上门', v_t + interval '40 minutes');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o12, v_tech3, 'MANUAL', 74.0, '空调技能匹配，吴师傅明日有排班', v_dispatch, v_t + interval '25 minutes');

    -- =====================================================================
    -- 工单 13：已完成（赵女士 / 热水器 / 吴师傅），已收款 180，评价 4 星
    -- =====================================================================
    v_t := now() - interval '20 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, actual_amount, status, sla_deadline,
                           completed_at, review_invited, sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0013', v_cus4, '赵敏', '13900002103', v_dev5, '上海市静安区南京西路 1266 号 3 单元 902',
            'PLUMBING', '热水器不出热水，热水出水量明显变小。', 'NORMAL', 'PHONE',
            v_t + interval '3 hours', v_tech3, v_admin, 200.00, 180.00, 'COMPLETED', v_t + interval '12 hours',
            v_t + interval '4 hours', 1, '赵敏', v_t + interval '3 hours 50 minutes', v_t, v_t + interval '4 hours')
    RETURNING id INTO v_o13;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o13, NULL, 'PENDING_AUDIT', v_admin, '张明', '电话报修创建工单', v_t),
    (v_tenant, v_o13, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o13, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给吴师傅', v_t + interval '20 minutes'),
    (v_tenant, v_o13, 'PENDING_ACCEPT', 'ACCEPTED', v_tech3, '吴师傅', '技师接单', v_t + interval '35 minutes'),
    (v_tenant, v_o13, 'ACCEPTED', 'PENDING_VISIT', v_tech3, '吴师傅', '技师已出发', v_t + interval '50 minutes'),
    (v_tenant, v_o13, 'PENDING_VISIT', 'IN_SERVICE', v_tech3, '吴师傅', '技师到达现场', v_t + interval '80 minutes'),
    (v_tenant, v_o13, 'IN_SERVICE', 'PENDING_QUOTE', v_tech3, '吴师傅', '进水阀堵塞且截止阀老化，发起报价', v_t + interval '120 minutes'),
    (v_tenant, v_o13, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '130 minutes'),
    (v_tenant, v_o13, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价', v_t + interval '140 minutes'),
    (v_tenant, v_o13, 'IN_SERVICE', 'PENDING_REVIEW', v_tech3, '吴师傅', '维修完成，提交复核', v_t + interval '210 minutes'),
    (v_tenant, v_o13, 'PENDING_REVIEW', 'PENDING_PAYMENT', v_admin, '张明', '复核通过', v_t + interval '225 minutes'),
    (v_tenant, v_o13, 'PENDING_PAYMENT', 'COMPLETED', v_finance, '陈静', '收齐款项，工单自动完成', v_t + interval '4 hours');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o13, 'QT-DEMO-0007', 1, 'CONFIRMED', 180.00, 0.00, 0.0000, 0.00, 180.00, '更换 PPR 截止阀并清洗进水滤网', v_admin, v_admin,
            v_t + interval '125 minutes', v_t + interval '130 minutes', v_t + interval '140 minutes', v_t + interval '120 minutes', v_t + interval '140 minutes')
    RETURNING id INTO v_q7;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q7, 'LABOR', '热水器上门检修费', 1, 120.00, 120.00, '含拆检与清洗滤网'),
    (v_tenant, v_q7, 'MATERIAL', 'PPR 截止阀', 1, 60.00, 60.00, 'DN25 铜芯截止阀');
    INSERT INTO fin_payment (tenant_id, order_id, quote_id, payment_no, amount, method, idempotency_key, remark, operator_id, paid_at, created_at)
    VALUES (v_tenant, v_o13, v_q7, 'PAY-DEMO-0004', 180.00, 'CASH', 'seed-pay-o13', '线下收款登记', v_finance,
            v_t + interval '3 hours 55 minutes', v_t + interval '3 hours 55 minutes')
    RETURNING id INTO v_pay4;
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o13, v_tech3, '进水滤网严重堵塞，PPR 截止阀阀芯老化无法完全开启。',
            '关闭进水总阀 → 拆洗进水滤网 → 更换 PPR 截止阀 → 开水试压检查无渗漏。',
            '热水出水恢复正常，各接头无渗漏。', v_t + interval '80 minutes', v_t + interval '90 minutes', v_t + interval '200 minutes',
            v_t + interval '80 minutes', v_t + interval '200 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o13, '赵敏', v_signature, v_t + interval '3 hours 50 minutes', v_t + interval '3 hours 50 minutes');
    INSERT INTO aft_review (tenant_id, order_id, customer_id, technician_id, rating_overall, rating_attitude, rating_quality, rating_speed, content, created_at)
    VALUES (v_tenant, v_o13, v_cus4, v_tech3, 4, 4, 5, 3, '师傅维修很快，配件更换后热水恢复正常，上门时间可以再准时一些。', v_t + interval '8 hours');
    INSERT INTO ast_device_history (tenant_id, device_id, order_id, type, summary, technician_id, occurred_at, created_at)
    VALUES (v_tenant, v_dev5, v_o13, 'REPAIR', '清洗进水滤网并更换 PPR 截止阀', v_tech3, v_t + interval '4 hours', v_t + interval '4 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o13, v_tech3, 'MANUAL', 80.0, '给排水技能匹配，静安区就近派单', v_dispatch, v_t + interval '20 minutes');
    INSERT INTO inv_stock_log (tenant_id, material_id, warehouse_id, type, quantity, before_qty, after_qty, unit_cost, order_id, ref_no, remark, operator_id, created_at) VALUES
    (v_tenant, v_mat4, v_wh, 'OUT', 1, 20, 19, 22.00, v_o13, 'WO-DEMO-0013', '维修领料：PPR 截止阀', v_tech3, v_t + interval '160 minutes');
    UPDATE inv_stock SET quantity = quantity - 1, updated_at = now() WHERE tenant_id = v_tenant AND material_id = v_mat4 AND warehouse_id = v_wh;

    -- =====================================================================
    -- 工单 14：已完成（沪上食府 / 商用冷柜 / 吴师傅），已收款 240，评价 3 星
    -- =====================================================================
    v_t := now() - interval '25 days';
    INSERT INTO wko_order (tenant_id, order_no, customer_id, contact_name, contact_phone, device_id, service_address, fault_category, fault_desc,
                           priority, source, appointment_time, technician_id, creator_id, estimated_amount, actual_amount, status, sla_deadline,
                           completed_at, review_invited, sign_name, signed_at, created_at, updated_at)
    VALUES (v_tenant, 'WO-DEMO-0014', v_cus5, '周海涛', '13900002104', v_dev6, '上海市黄浦区人民路 600 号 2 楼后厨',
            'APPLIANCE_CIRCUIT', '商用冷柜不制冷，压缩机不启动，柜内温度升高。', 'URGENT', 'WALK_IN',
            v_t + interval '2 hours', v_tech3, v_admin, 260.00, 240.00, 'COMPLETED', v_t + interval '6 hours',
            v_t + interval '5 hours', 1, '周海涛', v_t + interval '4 hours 50 minutes', v_t, v_t + interval '5 hours')
    RETURNING id INTO v_o14;
    INSERT INTO wko_order_status_log (tenant_id, order_id, from_status, to_status, operator_id, operator_name, reason, created_at) VALUES
    (v_tenant, v_o14, NULL, 'PENDING_AUDIT', v_admin, '张明', '门店受理创建工单', v_t),
    (v_tenant, v_o14, 'PENDING_AUDIT', 'PENDING_DISPATCH', v_admin, '张明', '审核通过', v_t + interval '10 minutes'),
    (v_tenant, v_o14, 'PENDING_DISPATCH', 'PENDING_ACCEPT', v_admin, '张明', '派单给吴师傅', v_t + interval '20 minutes'),
    (v_tenant, v_o14, 'PENDING_ACCEPT', 'ACCEPTED', v_tech3, '吴师傅', '技师接单', v_t + interval '40 minutes'),
    (v_tenant, v_o14, 'ACCEPTED', 'PENDING_VISIT', v_tech3, '吴师傅', '技师已出发', v_t + interval '90 minutes'),
    (v_tenant, v_o14, 'PENDING_VISIT', 'IN_SERVICE', v_tech3, '吴师傅', '技师到达现场', v_t + interval '180 minutes'),
    (v_tenant, v_o14, 'IN_SERVICE', 'PENDING_QUOTE', v_tech3, '吴师傅', '启动器损坏，发起报价', v_t + interval '210 minutes'),
    (v_tenant, v_o14, 'PENDING_QUOTE', 'PENDING_CONFIRM', v_admin, '张明', '报价单发送客户确认', v_t + interval '220 minutes'),
    (v_tenant, v_o14, 'PENDING_CONFIRM', 'IN_SERVICE', v_cs, '刘洋', '客户确认报价', v_t + interval '230 minutes'),
    (v_tenant, v_o14, 'IN_SERVICE', 'PENDING_REVIEW', v_tech3, '吴师傅', '更换启动器后制冷恢复，提交复核', v_t + interval '260 minutes'),
    (v_tenant, v_o14, 'PENDING_REVIEW', 'PENDING_PAYMENT', v_admin, '张明', '复核通过', v_t + interval '270 minutes'),
    (v_tenant, v_o14, 'PENDING_PAYMENT', 'COMPLETED', v_finance, '陈静', '收齐款项，工单自动完成', v_t + interval '5 hours');

    INSERT INTO fin_quote (tenant_id, order_id, quote_no, version, status, subtotal, discount_amount, tax_rate, tax_amount, total_amount, remark, created_by, approved_by, approved_at, sent_at, confirmed_at, created_at, updated_at)
    VALUES (v_tenant, v_o14, 'QT-DEMO-0008', 1, 'CONFIRMED', 240.00, 0.00, 0.0000, 0.00, 240.00, '更换冷柜压缩机启动器', v_admin, v_admin,
            v_t + interval '215 minutes', v_t + interval '220 minutes', v_t + interval '230 minutes', v_t + interval '210 minutes', v_t + interval '230 minutes')
    RETURNING id INTO v_q8;
    INSERT INTO fin_quote_item (tenant_id, quote_id, fee_type, name, quantity, unit_price, amount, remark) VALUES
    (v_tenant, v_q8, 'LABOR', '冷柜上门检修费', 1, 180.00, 180.00, '含检测与更换工时'),
    (v_tenant, v_q8, 'MATERIAL', '冷柜压缩机启动器', 1, 60.00, 60.00, '原厂同型号启动器');
    INSERT INTO fin_payment (tenant_id, order_id, quote_id, payment_no, amount, method, idempotency_key, remark, operator_id, paid_at, created_at)
    VALUES (v_tenant, v_o14, v_q8, 'PAY-DEMO-0005', 240.00, 'CASH', 'seed-pay-o14', '线下收款登记', v_finance,
            v_t + interval '4 hours 55 minutes', v_t + interval '4 hours 55 minutes')
    RETURNING id INTO v_pay5;
    INSERT INTO srv_record (tenant_id, order_id, technician_id, fault_diagnosis, repair_steps, result, arrival_at, start_at, finish_at, created_at, updated_at)
    VALUES (v_tenant, v_o14, v_tech3, '压缩机启动器触点烧蚀，导致压缩机无法启动。',
            '断电 → 更换同型号压缩机启动器 → 清理启动继电器触点 → 上电试机观察 30 分钟。',
            '冷柜制冷恢复，温度降至 -18℃，压缩机启停正常。', v_t + interval '180 minutes', v_t + interval '190 minutes', v_t + interval '250 minutes',
            v_t + interval '180 minutes', v_t + interval '250 minutes');
    INSERT INTO srv_customer_signature (tenant_id, order_id, signer_name, signature_data, signed_at, created_at)
    VALUES (v_tenant, v_o14, '周海涛', v_signature, v_t + interval '4 hours 50 minutes', v_t + interval '4 hours 50 minutes');
    INSERT INTO aft_review (tenant_id, order_id, customer_id, technician_id, rating_overall, rating_attitude, rating_quality, rating_speed, content, created_at)
    VALUES (v_tenant, v_o14, v_cus5, v_tech3, 3, 4, 3, 3, '维修结果可以，但上门时间比预约晚了较多，希望下次能提前沟通。', v_t + interval '9 hours');
    INSERT INTO ast_device_history (tenant_id, device_id, order_id, type, summary, technician_id, occurred_at, created_at)
    VALUES (v_tenant, v_dev6, v_o14, 'REPAIR', '更换冷柜压缩机启动器，制冷恢复', v_tech3, v_t + interval '5 hours', v_t + interval '5 hours');
    INSERT INTO dsp_dispatch_record (tenant_id, order_id, technician_id, mode, score, reason, operator_id, created_at)
    VALUES (v_tenant, v_o14, v_tech3, 'MANUAL', 77.0, '加急工单，吴师傅就近处理', v_dispatch, v_t + interval '20 minutes');
    INSERT INTO inv_stock_log (tenant_id, material_id, warehouse_id, type, quantity, before_qty, after_qty, unit_cost, order_id, ref_no, remark, operator_id, created_at) VALUES
    (v_tenant, v_mat2, v_wh, 'OUT', 1, 18, 17, 18.00, v_o14, 'WO-DEMO-0014', '维修领料：备用启动电容', v_tech3, v_t + interval '220 minutes');
    UPDATE inv_stock SET quantity = quantity - 1, updated_at = now() WHERE tenant_id = v_tenant AND material_id = v_mat2 AND warehouse_id = v_wh;

    -- ------------------------- 技师档案统计同步 -------------------------
    UPDATE dsp_technician_profile SET completed_orders = 2, rating = 4.60, current_status = 'BUSY', updated_at = now()
    WHERE tenant_id = v_tenant AND user_id = v_tech1;
    UPDATE dsp_technician_profile SET completed_orders = 0, rating = 4.50, current_status = 'BUSY', updated_at = now()
    WHERE tenant_id = v_tenant AND user_id = v_tech2;
    UPDATE dsp_technician_profile SET completed_orders = 2, rating = 3.75, current_status = 'BUSY', updated_at = now()
    WHERE tenant_id = v_tenant AND user_id = v_tech3;

    -- ------------------------- 合同与保养计划 -------------------------
    INSERT INTO ctr_contract (tenant_id, contract_no, customer_id, name, type, amount, start_date, end_date, service_scope, service_times, service_cycle,
                              warranty_policy, status, signed_at, remark, created_by, created_at, updated_at)
    VALUES (v_tenant, 'CT-DEMO-0001', v_cus2, '中央空调年度维保合同', 'ANNUAL', 12000.00, current_date - 90, current_date + 275,
            '中央空调多联机季度巡检保养、滤网清洗、冷媒压力检测、冷凝水排放检查', 4, 'QUARTER',
            '合同期内因维保不当导致的故障免费处理；人为损坏及耗材另计。', 'ACTIVE', now() - interval '90 days', '云栖科技 5 楼整层中央空调', v_admin,
            now() - interval '92 days', now() - interval '90 days')
    RETURNING id INTO v_ct1;
    INSERT INTO ctr_contract_device (tenant_id, contract_id, device_id) VALUES (v_tenant, v_ct1, v_dev2);
    INSERT INTO ctr_maintenance_plan (tenant_id, contract_id, customer_id, device_id, title, plan_date, cycle, status, order_id, remark, created_at) VALUES
    (v_tenant, v_ct1, v_cus2, v_dev2, '中央空调第 1 季度巡检保养', current_date - 8, 'QUARTER', 'DONE', v_o2, '已完成并回访', now() - interval '92 days'),
    (v_tenant, v_ct1, v_cus2, v_dev2, '中央空调第 2 季度巡检保养', current_date + 82, 'QUARTER', 'PENDING', NULL, '提前 3 天联系客户', now() - interval '92 days'),
    (v_tenant, v_ct1, v_cus2, v_dev2, '中央空调第 3 季度巡检保养', current_date + 172, 'QUARTER', 'PENDING', NULL, NULL, now() - interval '92 days'),
    (v_tenant, v_ct1, v_cus2, v_dev2, '中央空调第 4 季度巡检保养', current_date + 262, 'QUARTER', 'PENDING', NULL, NULL, now() - interval '92 days');

    INSERT INTO ctr_contract (tenant_id, contract_no, customer_id, name, type, amount, start_date, end_date, service_scope, service_times, service_cycle,
                              warranty_policy, status, signed_at, remark, created_by, created_at, updated_at)
    VALUES (v_tenant, 'CT-DEMO-0002', v_cus5, '商用冷柜季度保养合同', 'QUARTER', 3600.00, current_date - 355, current_date + 10,
            '后厨商用冷柜季度巡检：清洗冷凝器、检测启动器与门封条密封性', 4, 'QUARTER',
            '合同期内季度巡检免费；配件更换按成本价另计。', 'ACTIVE', now() - interval '355 days', '即将到期，需跟进续签', v_admin,
            now() - interval '356 days', now() - interval '355 days')
    RETURNING id INTO v_ct2;
    INSERT INTO ctr_contract_device (tenant_id, contract_id, device_id) VALUES (v_tenant, v_ct2, v_dev6);
    INSERT INTO ctr_maintenance_plan (tenant_id, contract_id, customer_id, device_id, title, plan_date, cycle, status, remark, created_at) VALUES
    (v_tenant, v_ct2, v_cus5, v_dev6, '商用冷柜合同到期前巡检', current_date + 5, 'QUARTER', 'PENDING', '合同即将到期，结合续签一起拜访', now() - interval '30 days');

    INSERT INTO ctr_contract (tenant_id, contract_no, customer_id, name, type, amount, start_date, end_date, service_scope, service_times, service_cycle,
                              warranty_policy, status, remark, created_by, created_at, updated_at)
    VALUES (v_tenant, 'CT-DEMO-0003', v_cus4, '家用热水器延保服务合同（草案）', 'ANNUAL', 680.00, current_date, current_date + 365,
            '燃气热水器年度安全检查 2 次，免上门检测费', 2, 'YEAR',
            '合同期内上门检测费全免，配件按标准价收取。', 'DRAFT', '客户考虑中，待确认后生效', v_admin, now() - interval '2 days', now() - interval '2 days')
    RETURNING id INTO v_ct3;
    INSERT INTO ctr_contract_device (tenant_id, contract_id, device_id) VALUES (v_tenant, v_ct3, v_dev5);

    -- ------------------------- 投诉与回访 -------------------------
    INSERT INTO aft_complaint (tenant_id, order_id, customer_id, title, content, status, handler_id, handle_result, handled_at, created_at) VALUES
    (v_tenant, v_o3, v_cus3, '对报价金额有疑问', '客户认为减震器配件价格偏高，要求说明收费依据。', 'RESOLVED', v_cs,
     '已提供配件价格清单并给予 20 元优惠，客户表示认可。', now() - interval '1 day', now() - interval '2 days'),
    (v_tenant, v_o14, v_cus5, '上门时间延误', '预约下午 2 点上门，实际 4 点才到，影响门店备餐。', 'OPEN', NULL, NULL, NULL, now() - interval '1 day'),
    (v_tenant, v_o3, v_cus3, '维修后仍有轻微异响', '洗衣机脱水时仍有轻微异响，希望安排复检。', 'PROCESSING', v_cs, NULL, NULL, now() - interval '10 hours');
    INSERT INTO aft_follow_up (tenant_id, order_id, customer_id, method, content, satisfaction, follow_by, follow_by_name, followed_at, created_at) VALUES
    (v_tenant, v_o1, v_cus1, 'PHONE', '回访空调制冷效果，客户表示运行正常、满意。', 5, v_cs, '刘洋', now() - interval '11 days', now() - interval '11 days'),
    (v_tenant, v_o2, v_cus2, 'WECHAT', '回访保养情况并告知下次保养时间，客户确认收到。', 4, v_cs, '刘洋', now() - interval '7 days', now() - interval '7 days'),
    (v_tenant, v_o14, v_cus5, 'PHONE', '就上门延误致歉，客户接受并希望下次提前沟通。', 3, v_cs, '刘洋', now() - interval '24 days', now() - interval '24 days');

    -- ------------------------- 故障案例 -------------------------
    INSERT INTO knw_fault_case (tenant_id, article_id, device_type, brand, model, fault_phenomenon, diagnosis, solution, parts_used, repair_minutes, technician_id, order_id, created_at) VALUES
    (v_tenant, v_article1, '空调', '格力', 'KFR-35GW/NhAa1BAj', '空调不制冷，室外机不启动', '启动电容容量衰减（标称 35uF 实测 12uF）',
     '断电放电后更换同规格 CBB65 35uF/450V 电容，试机制冷恢复正常。', 'CBB65 启动电容', 45, v_tech1, v_o1, now() - interval '12 days'),
    (v_tenant, v_article2, '洗衣机', '海尔', 'EG100MATE2S', '脱水时剧烈震动并伴随金属撞击声', '减震器漏油失效，配重块螺栓轻微松动',
     '成对更换减震器，紧固配重块并调平地脚，空筒高速脱水测试正常。', '减震器 × 2', 80, v_tech3, v_o3, now() - interval '3 days'),
    (v_tenant, v_article3, '网络设备', '华为', 'S5735-L24T4S', '办公区多个工位不定时掉线', '交换机端口环路 + 水晶头氧化压接不良',
     '启用生成树保护并定位环路端口，重做氧化水晶头并更换跳线。', '超五类跳线、RJ45 水晶头', 60, v_tech2, v_o6, now() - interval '1 day');

    -- ------------------------- AI 调用记录 -------------------------
    INSERT INTO knw_ai_record (tenant_id, scene, provider, model, request_summary, response_summary, success, duration_ms, fallback_used, created_by, created_at) VALUES
    (v_tenant, 'RECOMMEND', 'local-knowledge', 'local-kb', '空调不制冷，室外机不启动（格力 1.5 匹）', '命中知识库文章《空调不制冷且室外机不启动》，建议检查启动电容并给出维修步骤。', 1, 86, 1, v_tech1, now() - interval '12 days'),
    (v_tenant, 'DISPATCH', 'local-knowledge', 'local-kb', '工单 WO-DEMO-0008 派单建议', '推荐孙师傅优先派单（技能与区域双匹配），需人工确认。', 1, 42, 1, v_admin, now() - interval '3 hours'),
    (v_tenant, 'QA', 'local-knowledge', 'local-kb', '商用冷柜压缩机频繁启停怎么排查', '命中冷柜故障文章，建议检查冷凝器积灰、启动器与温控探头。', 1, 64, 1, v_tech3, now() - interval '20 hours');

    -- ------------------------- 站内通知 -------------------------
    INSERT INTO ntf_message (tenant_id, user_id, title, content, type, biz_type, biz_id, is_read, created_at) VALUES
    (v_tenant, v_admin, '新工单待审核 WO-DEMO-0010', '工单 WO-DEMO-0010（李先生 / 洗衣机不排水）已提交，等待审核。', 'ORDER', 'ORDER', v_o10, 0, now() - interval '1 hour'),
    (v_tenant, v_admin, '报价单待审批 QT-DEMO-0005', '报价单 QT-DEMO-0005（工单 WO-DEMO-0006）金额 290.00 元，等待审批。', 'FINANCE', 'QUOTE', v_q5, 0, now() - interval '2 hours'),
    (v_tenant, v_admin, '工单待复核 WO-DEMO-0007', '孙师傅已提交工单 WO-DEMO-0007 的维修复核，请及时处理。', 'ORDER', 'ORDER', v_o7, 0, now() - interval '6 hours'),
    (v_tenant, v_admin, '合同即将到期 CT-DEMO-0002', '沪上食府餐饮管理有限公司的合同将于 10 天后到期，请跟进续签。', 'CONTRACT', 'CONTRACT', v_ct2, 1, now() - interval '1 day'),
    (v_tenant, v_admin, '工单已完成 WO-DEMO-0001', '工单 WO-DEMO-0001 已收齐款项并完成。', 'ORDER', 'ORDER', v_o1, 1, now() - interval '11 days'),
    (v_tenant, v_tech3, '您有新派工单 WO-DEMO-0005', '工单 WO-DEMO-0005（沪上食府 / 商用冷柜）已加急派给您，请及时处理。', 'ORDER', 'ORDER', v_o5, 0, now() - interval '27 hours'),
    (v_tenant, v_tech2, '您有新派工单 WO-DEMO-0009', '工单 WO-DEMO-0009（赵女士 / 热水器点火失败）已派给您，请及时接单。', 'ORDER', 'ORDER', v_o9, 0, now() - interval '6 hours'),
    (v_tenant, v_cs, '客户投诉待处理：上门时间延误', '沪上食府餐饮管理有限公司反馈工单 WO-DEMO-0014 上门时间延误，请跟进处理。', 'SYSTEM', 'COMPLAINT', NULL, 0, now() - interval '1 day');

    -- ------------------------- 平台订单与订阅（演示数据） -------------------------
    IF v_plan_ent IS NOT NULL THEN
        INSERT INTO tnt_order (tenant_id, order_no, plan_id, period_months, amount, status, payment_channel, idempotency_key, paid_at, remark, created_at, updated_at)
        VALUES (v_tenant, 'TNT-DEMO-0001', v_plan_ent, 12, 11988.00, 'PAID', 'OFFLINE', 'seed-platform-order-1', now() - interval '30 days',
                '企业版年度续费（演示数据）', now() - interval '30 days', now() - interval '30 days');
        INSERT INTO tnt_subscription (tenant_id, plan_id, order_no, period_months, amount, start_at, end_at, status, remark, created_at)
        VALUES (v_tenant, v_plan_ent, 'TNT-DEMO-0001', 12, 11988.00, now() - interval '30 days', now() + interval '335 days', 'ACTIVE', '企业版年度续费（演示数据）', now() - interval '30 days');
    END IF;
    IF v_plan_pro IS NOT NULL THEN
        INSERT INTO tnt_order (tenant_id, order_no, plan_id, period_months, amount, status, payment_channel, idempotency_key, remark, created_at, updated_at)
        VALUES (v_tenant, 'TNT-DEMO-0002', v_plan_pro, 6, 1794.00, 'PENDING', NULL, NULL, '增购专业版子账号（演示待支付订单）', now() - interval '2 days', now() - interval '2 days');
    END IF;
END $$;
