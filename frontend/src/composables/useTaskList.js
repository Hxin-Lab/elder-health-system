import { getCurrentScope, onScopeDispose, reactive, ref } from 'vue'

export function useTaskList(loadPage, onError, { pageSize = 12 } = {}) {
  const loading = ref(false)
  const tasks = ref([])
  const total = ref(0)
  const pagination = reactive({ page: 1, pageSize })
  let version = 0

  async function fetchTasks() {
    const current = ++version
    loading.value = true
    try {
      const { data } = await loadPage({ ...pagination })
      if (current !== version) return
      const lastPage = Math.max(1, Math.ceil(data.total / pagination.pageSize))
      if (pagination.page > lastPage) {
        pagination.page = lastPage
        return await fetchTasks()
      }
      tasks.value = data.records
      total.value = data.total
    } catch (error) {
      if (current === version) onError(error)
    } finally {
      if (current === version) loading.value = false
    }
  }

  function resetTasks() {
    pagination.page = 1
    return fetchTasks()
  }

  if (getCurrentScope()) onScopeDispose(() => { version++ })
  return { loading, tasks, total, pagination, fetchTasks, resetTasks }
}
