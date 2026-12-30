package com.fixflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.StockOutDTO;
import com.fixflow.service.InventoryService;
import com.fixflow.tenant.TenantContext;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/**
 * FixFlow 后端核心业务集成测试。
 * 使用独立的 fixflow_test 数据库（每次上下文启动时 Flyway clean + migrate），
 * 覆盖：空库迁移、认证与权限、租户隔离、工单全流程、派单推荐、库存并发扣减、
 * 报价/部分收款/退款幂等、合同保修优先级、AI 本地知识库降级、公开报修与看板。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FixFlowIntegrationTest {

    @TestConfiguration
    static class TestFlywayConfig {
        @Bean
        FlywayMigrationStrategy cleanMigrateStrategy() {
            return flyway -> {
                flyway.clean();
                flyway.migrate();
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private InventoryService inventoryService;

    static Long demoTenantId;
    static Long tech1Id;
    static Long tech2Id;
    static Long tech3Id;
    static String adminToken;
    static String tech1Token;
    static String customerToken;
    static String superToken;
    static String tenantBToken;
    static Long tenantBId;
    static Long tenantBCustomerId;
    static Long orderId;
    static Long quoteId;
    static Long payment1Id;
    static Long contractId;
    static Long plan1Id;

    // ------------------------- helpers -------------------------

    private MvcResult perform(String method, String token, String url, Object body) throws Exception {
        MockHttpServletRequestBuilder b = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url);
            case "PUT" -> put(url);
            case "DELETE" -> delete(url);
            default -> throw new IllegalArgumentException("unsupported method " + method);
        };
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            String content = body instanceof String s ? s : objectMapper.writeValueAsString(body);
            b.contentType(MediaType.APPLICATION_JSON).characterEncoding("UTF-8").content(content);
        }
        return mockMvc.perform(b).andReturn();
    }

    private String raw(MvcResult r) throws Exception {
        return new String(r.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    /** 断言 HTTP 200 且业务 code=200，返回 data 节点。 */
    private JsonNode ok(MvcResult r) throws Exception {
        String body = raw(r);
        assertEquals(200, r.getResponse().getStatus(), "HTTP status not 200: " + body);
        JsonNode root = objectMapper.readTree(body);
        assertEquals(200, root.path("code").asInt(), "business code not 200: " + body);
        return root.path("data");
    }

    /** 断言错误状态码与业务码，并检查消息包含指定文本。 */
    private JsonNode err(MvcResult r, int status, String messagePart) throws Exception {
        String body = raw(r);
        assertEquals(status, r.getResponse().getStatus(), "unexpected HTTP status, body=" + body);
        JsonNode root = objectMapper.readTree(body);
        assertEquals(status, root.path("code").asInt(), "unexpected business code, body=" + body);
        if (messagePart != null) {
            assertTrue(root.path("message").asText().contains(messagePart),
                    "message [" + root.path("message").asText() + "] should contain [" + messagePart + "]");
        }
        return root;
    }

    private MvcResult loginResult(String tenantCode, String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "tenantCode", tenantCode, "username", username, "password", password));
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8")
                .content(body)).andReturn();
    }

    private String login(String tenantCode, String username, String password) throws Exception {
        JsonNode data = ok(loginResult(tenantCode, username, password));
        String token = data.path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private String orderStatus(String token, long id) throws Exception {
        return ok(perform("GET", token, "/api/work-orders/" + id, null))
                .path("order").path("status").asText();
    }

    private BigDecimal decimal(JsonNode node) {
        return new BigDecimal(node.asText());
    }

    private void assertAmount(String expected, JsonNode node) {
        assertEquals(0, decimal(node).compareTo(new BigDecimal(expected)),
                "expected " + expected + " but was " + node.asText());
    }

    // ------------------------- 1. Flyway 空库初始化 -------------------------

    @Test
    @Order(1)
    void flywayInitializesSchemaAndSeedData() {
        Integer migrations = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success = true", Integer.class);
        assertNotNull(migrations);
        assertEquals(5, migrations);

        demoTenantId = jdbc.queryForObject("select id from tnt_tenant where code = 'demo'", Long.class);
        assertNotNull(demoTenantId);
        assertEquals("ACTIVE", jdbc.queryForObject(
                "select status from tnt_tenant where code = 'demo'", String.class));

        Integer menus = jdbc.queryForObject("select count(*) from sys_menu", Integer.class);
        assertTrue(menus != null && menus > 30);
        Integer plans = jdbc.queryForObject("select count(*) from tnt_plan", Integer.class);
        assertEquals(3, plans);
        Integer materials = jdbc.queryForObject(
                "select count(*) from inv_material where tenant_id = ?", Integer.class, demoTenantId);
        assertEquals(6, materials);
        Integer stock = jdbc.queryForObject(
                "select s.quantity from inv_stock s join inv_material m on m.id = s.material_id " +
                        "where s.tenant_id = ? and m.material_no = 'MAT-0001'", Integer.class, demoTenantId);
        assertEquals(20, stock);

        tech1Id = jdbc.queryForObject(
                "select id from sys_user where tenant_id = ? and username = 'tech1'", Long.class, demoTenantId);
        tech2Id = jdbc.queryForObject(
                "select id from sys_user where tenant_id = ? and username = 'tech2'", Long.class, demoTenantId);
        tech3Id = jdbc.queryForObject(
                "select id from sys_user where tenant_id = ? and username = 'tech3'", Long.class, demoTenantId);
        assertNotNull(tech1Id);
    }

    // ------------------------- 2. 认证、权限与登出 -------------------------

    @Test
    @Order(2)
    void authPermissionsLogoutAndLockout() throws Exception {
        adminToken = login("demo", "admin", "123456");
        tech1Token = login("demo", "tech1", "123456");
        customerToken = login("demo", "customer1", "123456");

        // 错误密码
        err(loginResult("demo", "admin", "wrong-pass"), 400, "用户名或密码错误");

        // 未携带令牌
        err(perform("GET", null, "/api/system/users", null), 401, "未登录或登录已过期");

        // 技师无权访问用户管理
        err(perform("GET", tech1Token, "/api/system/users", null), 403, "没有权限执行该操作");

        // 客户无权访问用户管理，但可查看工单列表（数据范围受限）
        err(perform("GET", customerToken, "/api/system/users", null), 403, "没有权限执行该操作");
        ok(perform("GET", customerToken, "/api/work-orders?current=1&size=5", null));

        // 登出后旧令牌进入黑名单
        String tempToken = login("demo", "admin", "123456");
        ok(perform("POST", tempToken, "/api/auth/logout", null));
        err(perform("GET", tempToken, "/api/auth/me", null), 401, "未登录或登录已过期");

        // 连续失败锁定（使用 tech3，测试后清理计数键避免影响其它用例）
        for (int i = 0; i < 5; i++) {
            err(loginResult("demo", "tech3", "bad-pass"), 400, "用户名或密码错误");
        }
        err(loginResult("demo", "tech3", "123456"), 400, "登录失败次数过多");
        redisTemplate.delete("login:fail:" + demoTenantId + ":tech3");
        login("demo", "tech3", "123456");
    }

    // ------------------------- 3. 多租户隔离 -------------------------

    @Test
    @Order(3)
    void tenantIsolation() throws Exception {
        superToken = login("platform", "superadmin", "123456");

        String createBody = objectMapper.writeValueAsString(Map.of(
                "name", "隔离测试企业B",
                "code", "tenant-b",
                "contactName", "李四",
                "contactPhone", "13900002222",
                "adminUsername", "admin",
                "adminPassword", "123456",
                "trialDays", 14));
        JsonNode created = ok(perform("POST", superToken, "/api/platform/tenants", createBody));
        tenantBId = created.path("id").asLong();
        assertTrue(tenantBId > 0);

        // 待审核租户不能登录
        err(loginResult("tenant-b", "admin", "123456"), 400, "尚未通过审核");
        ok(perform("POST", superToken, "/api/platform/tenants/" + tenantBId + "/approve", null));
        tenantBToken = login("tenant-b", "admin", "123456");

        JsonNode c = ok(perform("POST", tenantBToken, "/api/customers",
                Map.of("name", "IsolationCustomerB", "phone", "13900001111")));
        tenantBCustomerId = c.path("id").asLong();

        // 演示租户不能读取租户 B 的客户
        err(perform("GET", adminToken, "/api/customers/" + tenantBCustomerId, null), 404, null);
        assertEquals(0, ok(perform("GET", adminToken,
                "/api/customers?keyword=IsolationCustomerB", null)).path("total").asInt());
        // 演示租户仍能看到自己的演示客户
        assertEquals(1, ok(perform("GET", adminToken,
                "/api/customers?keyword=13800000009", null)).path("total").asInt());

        // 租户 B 不能读取演示租户客户
        err(perform("GET", tenantBToken, "/api/customers/1", null), 404, null);
        assertEquals(1, ok(perform("GET", tenantBToken, "/api/customers", null)).path("total").asInt());
        // 租户 B 不能引用其他租户客户创建工单
        err(perform("POST", tenantBToken, "/api/work-orders",
                Map.of("customerId", 1, "faultDesc", "跨租户测试")), 400, "客户不存在");
    }

    // ------------------------- 4. 工单全流程 + 派单推荐 + 财务幂等 -------------------------

    @Test
    @Order(4)
    void workOrderFullFlowDispatchQuotePaymentRefund() throws Exception {
        // 创建工单
        JsonNode created = ok(perform("POST", adminToken, "/api/work-orders", Map.of(
                "customerId", 1,
                "deviceId", 1,
                "faultCategory", "AIR_CONDITIONER",
                "faultDesc", "空调不制冷，室外机不启动",
                "priority", "HIGH")));
        orderId = created.path("id").asLong();
        assertEquals("PENDING_AUDIT", orderStatus(adminToken, orderId));

        // 未审核直接完成应失败
        err(perform("POST", adminToken, "/api/work-orders/" + orderId + "/complete", null), 400, "不允许执行该操作");

        // 审核 -> 待派单
        ok(perform("POST", adminToken, "/api/work-orders/" + orderId + "/audit", null));
        assertEquals("PENDING_DISPATCH", orderStatus(adminToken, orderId));

        // 派单推荐：tech1 技能与区域双匹配应排第一
        JsonNode recs = ok(perform("GET", adminToken, "/api/dispatch/recommend/" + orderId, null));
        assertTrue(recs.isArray() && recs.size() >= 3);
        assertEquals(tech1Id, recs.get(0).path("technicianId").asLong(),
                "tech1 should rank first: " + recs);
        for (int i = 1; i < recs.size(); i++) {
            assertTrue(recs.get(i - 1).path("score").asDouble() >= recs.get(i).path("score").asDouble());
        }
        assertTrue(recs.get(0).path("breakdown").toString().contains("技能匹配"));

        // AI 派单辅助建议：未配置大模型时降级到本地知识库，且只建议不自动派单
        JsonNode advice = ok(perform("GET", adminToken, "/api/ai/dispatch/" + orderId, null));
        assertTrue(advice.path("fallback").asBoolean());
        assertEquals("local-knowledge", advice.path("provider").asText());
        assertEquals("PENDING_DISPATCH", orderStatus(adminToken, orderId));

        // 派单给 tech1
        ok(perform("POST", adminToken, "/api/work-orders/" + orderId + "/assign",
                Map.of("technicianId", tech1Id, "mode", "MANUAL", "reason", "技能区域匹配")));
        assertEquals("PENDING_ACCEPT", orderStatus(adminToken, orderId));

        // 技师接单 -> 出发 -> 到达签到
        ok(perform("POST", tech1Token, "/api/work-orders/" + orderId + "/accept", null));
        assertEquals("ACCEPTED", orderStatus(adminToken, orderId));
        ok(perform("POST", tech1Token, "/api/work-orders/" + orderId + "/depart", null));
        assertEquals("PENDING_VISIT", orderStatus(adminToken, orderId));
        ok(perform("POST", tech1Token, "/api/work-orders/" + orderId + "/arrive", null));
        assertEquals("IN_SERVICE", orderStatus(adminToken, orderId));

        // 保存服务记录
        JsonNode saved = ok(perform("PUT", tech1Token, "/api/service-records/order/" + orderId, Map.of(
                "orderId", orderId,
                "faultDiagnosis", "启动电容容量衰减",
                "repairSteps", "断电放电后更换同规格启动电容",
                "result", "更换电容后制冷恢复正常")));
        assertEquals("启动电容容量衰减", saved.path("faultDiagnosis").asText());

        // 创建报价：150 + 100 = 250，优惠 20，税率 6% => 税 13.80，总计 243.80
        JsonNode quote = ok(perform("POST", adminToken, "/api/finance/quotes", Map.of(
                "orderId", orderId,
                "items", List.of(
                        Map.of("feeType", "LABOR", "name", "上门维修费", "quantity", 1, "unitPrice", 150),
                        Map.of("feeType", "MATERIAL", "name", "启动电容", "materialId", 2, "quantity", 1, "unitPrice", 100)),
                "discountAmount", 20,
                "taxRate", 0.06,
                "remark", "首次报价")));
        quoteId = quote.path("id").asLong();
        assertEquals("DRAFT", quote.path("status").asText());
        assertEquals(1, quote.path("version").asInt());
        assertAmount("250.00", quote.path("subtotal"));
        assertAmount("13.80", quote.path("taxAmount"));
        assertAmount("243.80", quote.path("totalAmount"));
        assertEquals("PENDING_QUOTE", orderStatus(adminToken, orderId));

        // 报价审批流：提交 -> 审批 -> 发送 -> 客户确认
        ok(perform("POST", adminToken, "/api/finance/quotes/" + quoteId + "/submit", null));
        err(perform("POST", adminToken, "/api/finance/quotes/" + quoteId + "/send", null), 400, "仅审批通过");
        ok(perform("POST", adminToken, "/api/finance/quotes/" + quoteId + "/approve", null));
        ok(perform("POST", adminToken, "/api/finance/quotes/" + quoteId + "/send", null));
        assertEquals("PENDING_CONFIRM", orderStatus(adminToken, orderId));
        err(perform("POST", adminToken, "/api/work-orders/" + orderId + "/submit-review", null), 400, "不允许执行该操作");
        ok(perform("POST", adminToken, "/api/finance/quotes/" + quoteId + "/confirm", null));
        assertEquals("IN_SERVICE", orderStatus(adminToken, orderId));

        // 维修完成提交复核 -> 复核通过 -> 待收款
        ok(perform("POST", tech1Token, "/api/work-orders/" + orderId + "/submit-review", null));
        assertEquals("PENDING_REVIEW", orderStatus(adminToken, orderId));
        ok(perform("POST", adminToken, "/api/work-orders/" + orderId + "/approve-review", null));
        assertEquals("PENDING_PAYMENT", orderStatus(adminToken, orderId));

        // 未收齐款项不能完成工单
        err(perform("POST", adminToken, "/api/work-orders/" + orderId + "/complete", null), 400, "未收款金额");

        // 部分收款 + 幂等
        JsonNode pay1 = ok(perform("POST", adminToken, "/api/finance/payments", Map.of(
                "orderId", orderId, "amount", new BigDecimal("100.00"),
                "method", "CASH", "idempotencyKey", "it-pay-1")));
        payment1Id = pay1.path("id").asLong();
        JsonNode pay1Dup = ok(perform("POST", adminToken, "/api/finance/payments", Map.of(
                "orderId", orderId, "amount", new BigDecimal("100.00"),
                "method", "CASH", "idempotencyKey", "it-pay-1")));
        assertEquals(payment1Id, pay1Dup.path("id").asLong());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from fin_payment where order_id = ? and idempotency_key = 'it-pay-1'",
                Integer.class, orderId));

        JsonNode finance1 = ok(perform("GET", adminToken, "/api/finance/orders/" + orderId, null));
        assertAmount("100.00", finance1.path("paid"));
        assertAmount("143.80", finance1.path("outstanding"));
        assertEquals("PENDING_PAYMENT", finance1.path("orderStatus").asText());

        // 超额收款拒绝；未接入的在线支付明确失败，不伪造成功
        err(perform("POST", adminToken, "/api/finance/payments", Map.of(
                "orderId", orderId, "amount", new BigDecimal("200.00"),
                "method", "CASH", "idempotencyKey", "it-pay-over")), 400, "超过未收金额");
        err(perform("POST", adminToken, "/api/finance/payments", Map.of(
                "orderId", orderId, "amount", new BigDecimal("10.00"),
                "method", "WECHAT", "idempotencyKey", "it-pay-wechat")), 400, null);
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from fin_payment where order_id = ?", Integer.class, orderId));

        // 收齐尾款自动完成工单
        ok(perform("POST", adminToken, "/api/finance/payments", Map.of(
                "orderId", orderId, "amount", new BigDecimal("143.80"),
                "method", "BANK", "idempotencyKey", "it-pay-2")));
        assertEquals("COMPLETED", orderStatus(adminToken, orderId));

        // 已结束工单不允许领料
        err(perform("POST", adminToken, "/api/inventory/stock/out", Map.of(
                "materialId", 1, "warehouseId", 1, "quantity", 1, "orderId", orderId)),
                400, "已结束的工单不允许领料或退料");

        // 客户可评价已完成工单，且不能重复评价
        ok(perform("POST", customerToken, "/api/after-sales/reviews", Map.of(
                "orderId", orderId,
                "ratingOverall", 5, "ratingAttitude", 5, "ratingQuality", 5, "ratingSpeed", 4,
                "content", "响应及时，维修专业")));
        err(perform("POST", customerToken, "/api/after-sales/reviews", Map.of(
                "orderId", orderId,
                "ratingOverall", 4, "ratingAttitude", 4, "ratingQuality", 4, "ratingSpeed", 4,
                "content", "重复评价")), 409, "已评价");

        // 退款幂等 + 超额拒绝 + 已完成工单退款后回到待收款
        JsonNode refund = ok(perform("POST", adminToken, "/api/finance/refunds", Map.of(
                "paymentId", payment1Id, "amount", 50,
                "reason", "部分费用减免", "idempotencyKey", "it-refund-1")));
        long refundId = refund.path("id").asLong();
        JsonNode refundDup = ok(perform("POST", adminToken, "/api/finance/refunds", Map.of(
                "paymentId", payment1Id, "amount", 50,
                "reason", "部分费用减免", "idempotencyKey", "it-refund-1")));
        assertEquals(refundId, refundDup.path("id").asLong());
        assertEquals("PENDING_PAYMENT", orderStatus(adminToken, orderId));

        err(perform("POST", adminToken, "/api/finance/refunds", Map.of(
                "paymentId", payment1Id, "amount", 60,
                "reason", "超额退款", "idempotencyKey", "it-refund-over")), 400, "超过可退金额");

        JsonNode finance2 = ok(perform("GET", adminToken, "/api/finance/orders/" + orderId, null));
        assertAmount("50.00", finance2.path("refunded"));
        assertAmount("50.00", finance2.path("outstanding"));
    }

    // ------------------------- 5. 库存并发扣减（行锁不超卖） -------------------------

    @Test
    @Order(5)
    void inventoryConcurrentDeductionNeverOversells() throws Exception {
        // 新建一个未结束工单关联领料
        long activeOrderId = ok(perform("POST", adminToken, "/api/work-orders", Map.of(
                "customerId", 1, "faultDesc", "并发领料测试工单"))).path("id").asLong();

        long materialId = ok(perform("POST", adminToken, "/api/inventory/materials", Map.of(
                "materialNo", "MAT-CONC-001",
                "name", "并发测试配件",
                "unit", "个",
                "purchasePrice", 10,
                "salePrice", 20,
                "safetyStock", 2))).path("id").asLong();

        ok(perform("POST", adminToken, "/api/inventory/stock/in", Map.of(
                "materialId", materialId, "warehouseId", 1, "quantity", 20, "remark", "并发测试入库")));

        int threads = 12;
        int perDeduct = 2; // 库存 20，最多成功 10 次
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    TenantContext.runWith(demoTenantId, () -> inventoryService.stockOut(
                            new StockOutDTO(materialId, 1L, perDeduct, activeOrderId, "CONC", "并发领料")));
                    success.incrementAndGet();
                } catch (BizException e) {
                    if (e.getMessage() != null && e.getMessage().contains("库存不足")) {
                        insufficient.incrementAndGet();
                    } else {
                        throw e;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }));
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        start.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(10, success.get(), "exactly 10 deductions should succeed");
        assertEquals(2, insufficient.get(), "remaining 2 should fail with insufficient stock");

        Integer remaining = jdbc.queryForObject(
                "select quantity from inv_stock where tenant_id = ? and material_id = ? and warehouse_id = 1",
                Integer.class, demoTenantId, materialId);
        assertEquals(0, remaining);
        Integer outLogs = jdbc.queryForObject(
                "select count(*) from inv_stock_log where tenant_id = ? and material_id = ? and type = 'OUT'",
                Integer.class, demoTenantId, materialId);
        assertEquals(10, outLogs);
        Integer negative = jdbc.queryForObject(
                "select count(*) from inv_stock where tenant_id = ? and quantity < 0", Integer.class, demoTenantId);
        assertEquals(0, negative);
    }

    // ------------------------- 6. 合同保修优先级与保养计划 -------------------------

    @Test
    @Order(6)
    void contractWarrantyPriorityAndMaintenancePlans() throws Exception {
        LocalDate beforeContract = LocalDate.now().minusDays(30);
        LocalDate beyondDeviceWarranty = LocalDate.of(2030, 6, 1); // 设备保修至 2030-03-15
        LocalDate contractEnd = LocalDate.of(2031, 12, 31);

        // 无合同时：设备保修期内保修
        JsonNode w1 = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + beforeContract, null));
        assertTrue(w1.path("covered").asBoolean());
        assertEquals("DEVICE_WARRANTY", w1.path("source").asText());

        // 无合同时：超出设备保修期 => 不保修
        JsonNode w2 = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + beyondDeviceWarranty, null));
        assertFalse(w2.path("covered").asBoolean());
        assertEquals("NONE", w2.path("source").asText());

        // 创建合同并生效：自动生成服务周期保养计划
        JsonNode created = ok(perform("POST", adminToken, "/api/contracts", Map.ofEntries(
                Map.entry("customerId", 1),
                Map.entry("name", "年度维保合同"),
                Map.entry("type", "ANNUAL"),
                Map.entry("amount", 12000),
                Map.entry("startDate", LocalDate.now().minusDays(10).toString()),
                Map.entry("endDate", contractEnd.toString()),
                Map.entry("serviceScope", "空调清洗保养"),
                Map.entry("serviceTimes", 2),
                Map.entry("serviceCycle", "YEAR"),
                Map.entry("warrantyPolicy", "合同期内免费上门"),
                Map.entry("deviceIds", List.of(1)))));
        contractId = created.path("id").asLong();

        JsonNode plansBefore = ok(perform("GET", adminToken, "/api/contracts/" + contractId + "/plans", null));
        assertEquals(0, plansBefore.size());
        ok(perform("POST", adminToken, "/api/contracts/" + contractId + "/activate", null));
        JsonNode plans = ok(perform("GET", adminToken, "/api/contracts/" + contractId + "/plans", null));
        assertEquals(2, plans.size());
        assertEquals("PENDING", plans.get(0).path("status").asText());
        plan1Id = plans.get(0).path("id").asLong();

        // 有效合同优先于设备保修期判定，并可覆盖设备保修期外的日期
        JsonNode w3 = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + LocalDate.now(), null));
        assertTrue(w3.path("covered").asBoolean());
        assertEquals("CONTRACT", w3.path("source").asText());
        assertFalse(w3.path("contractNo").asText().isBlank());

        // 合同生效期之前仍按设备自身保修期判断
        JsonNode w3b = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + beforeContract, null));
        assertTrue(w3b.path("covered").asBoolean());
        assertEquals("DEVICE_WARRANTY", w3b.path("source").asText());

        JsonNode w4 = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + beyondDeviceWarranty, null));
        assertTrue(w4.path("covered").asBoolean());
        assertEquals("CONTRACT", w4.path("source").asText());

        // 保养计划生成工单（进入待派单，来源 CONTRACT）
        long mainOrderId = ok(perform("POST", adminToken,
                "/api/contracts/plans/" + plan1Id + "/generate-order", null)).path("orderId").asLong();
        JsonNode order = ok(perform("GET", adminToken, "/api/work-orders/" + mainOrderId, null)).path("order");
        assertEquals("PENDING_DISPATCH", order.path("status").asText());
        assertEquals("CONTRACT", order.path("source").asText());

        // 终止合同：剩余保养计划取消，合同不再提供保障
        ok(perform("POST", adminToken, "/api/contracts/" + contractId + "/terminate",
                Map.of("reason", "客户提前终止")));
        JsonNode plansAfter = ok(perform("GET", adminToken, "/api/contracts/" + contractId + "/plans", null));
        assertEquals("CANCELLED", plansAfter.get(1).path("status").asText());
        JsonNode w5 = ok(perform("GET", adminToken,
                "/api/contracts/warranty-check?deviceId=1&date=" + beyondDeviceWarranty, null));
        assertFalse(w5.path("covered").asBoolean());
        assertEquals("NONE", w5.path("source").asText());
    }

    // ------------------------- 7. AI 未配置时降级本地知识库 -------------------------

    @Test
    @Order(7)
    void aiFallsBackToLocalKnowledgeBase() throws Exception {
        JsonNode status = ok(perform("GET", adminToken, "/api/ai/status", null));
        assertFalse(status.path("configured").asBoolean());
        assertEquals("none", status.path("provider").asText());
        assertEquals("local-knowledge", status.path("fallbackProvider").asText());
        assertTrue(status.path("aiFeatureEnabled").asBoolean());

        JsonNode rec = ok(perform("POST", adminToken, "/api/ai/recommend", Map.of(
                "deviceType", "空调", "faultCategory", "AIR_CONDITIONER",
                "faultDesc", "空调不制冷，室外机不启动")));
        assertTrue(rec.path("fallback").asBoolean());
        assertEquals("local-knowledge", rec.path("provider").asText());
        assertEquals("RECOMMEND", rec.path("scene").asText());
        assertTrue(rec.path("content").asText().contains("本地知识库"));
        JsonNode structured = rec.path("structured");
        assertTrue(structured.path("articles").size() >= 1);
        assertTrue(structured.path("checkSteps").size() >= 1);
        assertFalse(structured.path("recommendedParts").asText().isBlank());
        assertTrue(structured.path("estimatedMinutes").asInt() > 0);

        JsonNode unknown = ok(perform("POST", adminToken, "/api/ai/recommend", Map.of(
                "faultDesc", "量子纠缠咖啡机")));
        assertTrue(unknown.path("fallback").asBoolean());
        assertTrue(unknown.path("structured").path("repairSolution").asText().contains("暂无匹配"));

        JsonNode qa = ok(perform("POST", adminToken, "/api/ai/qa", Map.of("question", "空调不制冷")));
        assertTrue(qa.path("fallback").asBoolean());
        assertEquals("QA", qa.path("scene").asText());
        assertTrue(qa.path("content").asText().contains("本地知识库"));

        Integer fallbackRecords = jdbc.queryForObject(
                "select count(*) from knw_ai_record where tenant_id = ? and fallback_used = 1",
                Integer.class, demoTenantId);
        assertNotNull(fallbackRecords);
        assertTrue(fallbackRecords >= 3);
    }

    // ------------------------- 8. 公开在线报修与查询 -------------------------

    @Test
    @Order(8)
    void publicOnlineRepairAndProgressQuery() throws Exception {
        JsonNode info = ok(perform("GET", null, "/api/public/demo/info", null));
        assertTrue(info.path("name").asText().contains("FixFlow"));

        // 错误验证码
        JsonNode cap1 = ok(perform("GET", null, "/api/public/demo/captcha", null));
        String capId1 = cap1.path("captchaId").asText();
        assertTrue(cap1.path("captchaImage").asText().startsWith("data:image/svg+xml;base64,"));
        String wrongBody = objectMapper.writeValueAsString(Map.of(
                "name", "PublicRepairUser", "phone", "13912345678",
                "address", "上海市浦东新区测试路 1 号", "deviceType", "空调", "deviceModel", "KFR-TEST",
                "faultCategory", "AIR_CONDITIONER", "faultDesc", "空调漏水", "urgency", "HIGH",
                "captchaId", capId1, "captchaCode", "999"));
        err(perform("POST", null, "/api/public/demo/repair", wrongBody), 400, "验证码不正确");

        // 正确验证码：从 Redis 读取 SVG 算术验证码答案
        JsonNode cap2 = ok(perform("GET", null, "/api/public/demo/captcha", null));
        String capId2 = cap2.path("captchaId").asText();
        String answer = redisTemplate.opsForValue().get("public:captcha:" + capId2);
        assertNotNull(answer);
        String repairBody = objectMapper.writeValueAsString(Map.of(
                "name", "PublicRepairUser", "phone", "13912345678",
                "address", "上海市浦东新区测试路 1 号", "deviceType", "空调", "deviceModel", "KFR-TEST",
                "faultCategory", "AIR_CONDITIONER", "faultDesc", "空调漏水", "urgency", "HIGH",
                "captchaId", capId2, "captchaCode", answer));
        JsonNode repair = ok(perform("POST", null, "/api/public/demo/repair", repairBody));
        String ticketNo = repair.path("ticketNo").asText();
        String queryToken = repair.path("queryToken").asText();
        assertEquals("PENDING_AUDIT", repair.path("status").asText());
        assertFalse(ticketNo.isBlank());
        assertFalse(queryToken.isBlank());

        // 自动建档客户与设备，并生成在线来源工单
        Map<String, Object> customer = jdbc.queryForMap(
                "select id, source from cus_customer where tenant_id = ? and phone = '13912345678'", demoTenantId);
        assertEquals("在线报修", customer.get("source"));
        Integer devices = jdbc.queryForObject(
                "select count(*) from ast_device where tenant_id = ? and customer_id = ?",
                Integer.class, demoTenantId, customer.get("id"));
        assertEquals(1, devices);
        String source = jdbc.queryForObject(
                "select source from wko_order where tenant_id = ? and order_no = ?",
                String.class, demoTenantId, ticketNo);
        assertEquals("ONLINE", source);

        // 凭查询凭证查询进度；错误凭证拒绝
        JsonNode progress = ok(perform("POST", null, "/api/public/demo/query",
                Map.of("ticketNo", ticketNo, "queryToken", queryToken)));
        assertEquals("PENDING_AUDIT", progress.path("status").asText());
        assertTrue(progress.path("timeline").size() >= 1);
        err(perform("POST", null, "/api/public/demo/query",
                Map.of("ticketNo", ticketNo, "queryToken", "wrong-token")), 403, null);
        err(perform("POST", null, "/api/public/demo/query",
                Map.of("ticketNo", ticketNo)), 400, null);
    }

    // ------------------------- 9. 看板统计、租户信息与导出 -------------------------

    @Test
    @Order(9)
    void dashboardTenantInfoAndExport() throws Exception {
        JsonNode overview = ok(perform("GET", adminToken, "/api/dashboard/overview", null));
        assertTrue(overview.path("totalOrders").asLong() >= 1);
        assertNotNull(overview.path("completionRate"));

        JsonNode all = ok(perform("GET", adminToken, "/api/dashboard", null));
        assertTrue(all.path("overview").path("totalOrders").asLong() >= 1);
        assertTrue(all.path("orderTrend").size() >= 1);
        assertTrue(all.path("revenueTrend").size() >= 1);
        assertNotNull(all.path("statusDistribution"));
        assertNotNull(all.path("technicianWorkload"));

        // 租户 B 的看板不应看到演示租户的工单（验证子查询/关联查询租户隔离）
        JsonNode bOverview = ok(perform("GET", tenantBToken, "/api/dashboard/overview", null));
        assertEquals(0, bOverview.path("totalOrders").asLong());
        JsonNode bAll = ok(perform("GET", tenantBToken, "/api/dashboard", null));
        assertEquals(0, bAll.path("statusDistribution").size());

        JsonNode tenant = ok(perform("GET", adminToken, "/api/tenant", null));
        assertTrue(tenant.toString().contains("demo"));

        MvcResult export = perform("GET", adminToken, "/api/tenant/export", null);
        assertEquals(200, export.getResponse().getStatus());
        assertTrue(export.getResponse().getContentType() != null
                && export.getResponse().getContentType().contains("application/zip"));
        assertTrue(export.getResponse().getContentAsByteArray().length > 100);
    }
}
