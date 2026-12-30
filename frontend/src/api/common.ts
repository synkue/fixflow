import { http } from '@/api/request'

export interface OptionItem {
  label: string
  value: any
  raw?: any
}

export async function loadCustomerOptions(): Promise<any[]> {
  try {
    return await http.get('/api/customers/options')
  } catch {
    return []
  }
}

export async function loadMaterialOptions(): Promise<any[]> {
  try {
    const res = await http.get('/api/inventory/materials', { current: 1, size: 100 })
    return res.records || []
  } catch {
    return []
  }
}

export async function loadWarehouseOptions(): Promise<any[]> {
  try {
    return await http.get('/api/inventory/warehouses')
  } catch {
    return []
  }
}

export async function loadUserOptions(): Promise<any[]> {
  try {
    const res = await http.get('/api/system/users', { current: 1, size: 100 })
    return res.records || []
  } catch {
    return []
  }
}

export async function loadDeptOptions(): Promise<any[]> {
  try {
    return await http.get('/api/system/depts')
  } catch {
    return []
  }
}

export function flattenTree(nodes: any[], out: any[] = []): any[] {
  for (const n of nodes || []) {
    out.push(n)
    if (n.children && n.children.length) flattenTree(n.children, out)
  }
  return out
}

export async function loadRoleOptions(): Promise<any[]> {
  try {
    return await http.get('/api/system/roles')
  } catch {
    return []
  }
}

export async function loadActiveOrders(keyword = ''): Promise<any[]> {
  try {
    const res = await http.get('/api/work-orders', { current: 1, size: 100, keyword: keyword || undefined })
    return res.records || []
  } catch {
    return []
  }
}
