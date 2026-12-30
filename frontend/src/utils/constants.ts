export interface Option {
  label: string
  value: string
  type?: string
}

export const ORDER_STATUS_OPTIONS: Option[] = [
  { label: '待审核', value: 'PENDING_AUDIT', type: 'info' },
  { label: '待派单', value: 'PENDING_DISPATCH', type: 'warning' },
  { label: '待接单', value: 'PENDING_ACCEPT', type: 'warning' },
  { label: '已接单', value: 'ACCEPTED', type: 'primary' },
  { label: '待上门', value: 'PENDING_VISIT', type: 'primary' },
  { label: '服务中', value: 'IN_SERVICE', type: 'primary' },
  { label: '待报价', value: 'PENDING_QUOTE', type: 'warning' },
  { label: '待客户确认', value: 'PENDING_CONFIRM', type: 'warning' },
  { label: '待复核', value: 'PENDING_REVIEW', type: 'warning' },
  { label: '待收款', value: 'PENDING_PAYMENT', type: 'danger' },
  { label: '已完成', value: 'COMPLETED', type: 'success' },
  { label: '已关闭', value: 'CLOSED', type: 'info' },
  { label: '已撤销', value: 'CANCELLED', type: 'info' }
]

export const ORDER_STATUS_MAP: Record<string, Option> = Object.fromEntries(
  ORDER_STATUS_OPTIONS.map((o) => [o.value, o])
)

export const PRIORITY_OPTIONS: Option[] = [
  { label: '低', value: 'LOW', type: 'info' },
  { label: '普通', value: 'NORMAL', type: 'primary' },
  { label: '高', value: 'HIGH', type: 'warning' },
  { label: '紧急', value: 'URGENT', type: 'danger' }
]

export const PRIORITY_MAP: Record<string, Option> = Object.fromEntries(
  PRIORITY_OPTIONS.map((o) => [o.value, o])
)

export const SERVICE_TYPE_OPTIONS: Option[] = [
  { label: '空调制冷/制热', value: 'AIR_CONDITIONER' },
  { label: '家电电路', value: 'APPLIANCE_CIRCUIT' },
  { label: '给排水/管道', value: 'PLUMBING' },
  { label: 'IT 设备', value: 'IT_DEVICE' },
  { label: '电梯/机电', value: 'ELECTROMECHANICAL' },
  { label: '其他', value: 'OTHER' }
]

export const SOURCE_OPTIONS: Option[] = [
  { label: '电话受理', value: 'PHONE' },
  { label: '在线报修', value: 'ONLINE' },
  { label: '门店受理', value: 'WALK_IN' },
  { label: '合同保养', value: 'CONTRACT' }
]

export const QUOTE_STATUS_OPTIONS: Option[] = [
  { label: '草稿', value: 'DRAFT', type: 'info' },
  { label: '待审批', value: 'PENDING_APPROVAL', type: 'warning' },
  { label: '已审批', value: 'APPROVED', type: 'primary' },
  { label: '已发送', value: 'SENT', type: 'warning' },
  { label: '客户已确认', value: 'CONFIRMED', type: 'success' },
  { label: '客户已拒绝', value: 'REJECTED', type: 'danger' },
  { label: '已被新版本替代', value: 'SUPERSEDED', type: 'info' }
]

export const QUOTE_STATUS_MAP: Record<string, Option> = Object.fromEntries(
  QUOTE_STATUS_OPTIONS.map((o) => [o.value, o])
)

export const CONTRACT_STATUS_OPTIONS: Option[] = [
  { label: '草稿', value: 'DRAFT', type: 'info' },
  { label: '生效中', value: 'ACTIVE', type: 'success' },
  { label: '已到期', value: 'EXPIRED', type: 'warning' },
  { label: '已终止', value: 'TERMINATED', type: 'danger' }
]

export const CONTRACT_STATUS_MAP: Record<string, Option> = Object.fromEntries(
  CONTRACT_STATUS_OPTIONS.map((o) => [o.value, o])
)

export const PLAN_STATUS_OPTIONS: Option[] = [
  { label: '待执行', value: 'PENDING', type: 'warning' },
  { label: '已完成', value: 'DONE', type: 'success' },
  { label: '已取消', value: 'CANCELLED', type: 'info' }
]

export const PLAN_STATUS_MAP: Record<string, Option> = Object.fromEntries(
  PLAN_STATUS_OPTIONS.map((o) => [o.value, o])
)

export const STOCK_LOG_TYPES: Option[] = [
  { label: '入库', value: 'IN' },
  { label: '出库/领料', value: 'OUT' },
  { label: '退料', value: 'RETURN' },
  { label: '报损', value: 'DAMAGE' },
  { label: '调拨出', value: 'TRANSFER_OUT' },
  { label: '调拨入', value: 'TRANSFER_IN' },
  { label: '盘点', value: 'CHECK' }
]

export const PAYMENT_METHOD_OPTIONS: Option[] = [
  { label: '现金', value: 'CASH' },
  { label: '银行转账', value: 'BANK' },
  { label: '其他线下方式', value: 'OTHER' },
  { label: '微信支付（需配置）', value: 'WECHAT' },
  { label: '支付宝（需配置）', value: 'ALIPAY' }
]

export const TENANT_STATUS_MAP: Record<string, Option> = {
  PENDING: { label: '待审核', value: 'PENDING', type: 'warning' },
  ACTIVE: { label: '正常', value: 'ACTIVE', type: 'success' },
  DISABLED: { label: '已禁用', value: 'DISABLED', type: 'danger' },
  REJECTED: { label: '已驳回', value: 'REJECTED', type: 'info' },
  CANCELLED: { label: '已注销', value: 'CANCELLED', type: 'info' },
  EXPIRED: { label: '已到期', value: 'EXPIRED', type: 'warning' }
}

export const TICKET_STAGE_LABEL: Record<string, string> = {
  BEFORE: '维修前',
  DURING: '维修中',
  AFTER: '维修后'
}

export const FAULT_CASE_LABELS: Record<string, string> = {
  AIR_CONDITIONER: '空调',
  APPLIANCE_CIRCUIT: '家电电路',
  PLUMBING: '给排水',
  IT_DEVICE: 'IT 设备',
  ELECTROMECHANICAL: '电梯/机电',
  OTHER: '其他'
}
