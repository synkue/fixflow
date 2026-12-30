export interface MenuNode {
  id: number
  parentId: number
  name: string
  path: string
  component?: string
  perms?: string
  type: string
  icon?: string
  sort?: number
  visible?: number
  children?: MenuNode[]
}

export interface UserInfo {
  userId: number
  tenantId: number
  username: string
  nickname: string
  phone?: string
  email?: string
  deptId?: number
  tenantName?: string
  tenantCode?: string
  tenantLogo?: string
  planName?: string
  roles: string[]
  perms: string[]
  menus: MenuNode[]
  dataScope?: string
  platform?: boolean
  customer?: boolean
}

export interface LoginResult {
  token: string
  expireSeconds: number
  user: UserInfo
}
