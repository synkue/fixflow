package com.fixflow.common;

/**
 * 工单状态常量与中文标签（状态流转必须由 Service 业务方法执行）。
 */
public final class OrderStatus {
    public static final String PENDING_AUDIT = "PENDING_AUDIT";
    public static final String PENDING_DISPATCH = "PENDING_DISPATCH";
    public static final String PENDING_ACCEPT = "PENDING_ACCEPT";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String PENDING_VISIT = "PENDING_VISIT";
    public static final String IN_SERVICE = "IN_SERVICE";
    public static final String PENDING_QUOTE = "PENDING_QUOTE";
    public static final String PENDING_CONFIRM = "PENDING_CONFIRM";
    public static final String PENDING_PARTS = "PENDING_PARTS";
    public static final String PENDING_REVIEW = "PENDING_REVIEW";
    public static final String PENDING_PAYMENT = "PENDING_PAYMENT";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";
    public static final String CLOSED = "CLOSED";

    private OrderStatus() {
    }

    public static String label(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING_AUDIT -> "待审核";
            case PENDING_DISPATCH -> "待派单";
            case PENDING_ACCEPT -> "待接单";
            case ACCEPTED -> "已接单";
            case PENDING_VISIT -> "待上门";
            case IN_SERVICE -> "服务中";
            case PENDING_QUOTE -> "待报价";
            case PENDING_CONFIRM -> "待客户确认";
            case PENDING_PARTS -> "待配件";
            case PENDING_REVIEW -> "待复核";
            case PENDING_PAYMENT -> "待收款";
            case COMPLETED -> "已完成";
            case CANCELLED -> "已取消";
            case CLOSED -> "已关闭";
            default -> status;
        };
    }

    public static boolean isTerminal(String status) {
        return COMPLETED.equals(status) || CANCELLED.equals(status) || CLOSED.equals(status);
    }
}
