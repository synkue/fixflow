import { reactive, ref, type Ref } from 'vue'

export interface PageResult<T = any> {
  records: T[]
  total: number
  current?: number
  size?: number
}

export function usePaged<T = any>(
  fetcher: (params: Record<string, any>) => Promise<PageResult<T>>,
  initial: Record<string, any> = {}
) {
  const defaults = { current: 1, size: 10, ...initial }
  const query = reactive<Record<string, any>>({ ...defaults })
  const rows = ref([]) as Ref<T[]>
  const total = ref(0)
  const loading = ref(false)

  async function load() {
    loading.value = true
    try {
      const params: Record<string, any> = {}
      Object.entries(query).forEach(([k, v]) => {
        if (v !== '' && v !== null && v !== undefined) params[k] = v
      })
      const res = await fetcher(params)
      rows.value = (res?.records || []) as T[]
      total.value = res?.total || 0
    } catch {
      rows.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  function search() {
    query.current = 1
    load()
  }

  function reset() {
    Object.assign(query, defaults)
    load()
  }

  function onSizeChange(val: number) {
    query.size = val
    query.current = 1
    load()
  }

  return { query, rows, total, loading, load, search, reset, onSizeChange }
}
