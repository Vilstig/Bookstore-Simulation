import { ref, computed, onMounted, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'primevue/usetoast'
import type { AxiosResponse } from 'axios'
import type { PageResponse } from '@/types'

export function usePagination<T>(
  fetcher: (page: number, size: number, search?: string) => Promise<AxiosResponse<PageResponse<T>>>,
  errorMessage: string,
) {
  const route = useRoute()
  const router = useRouter()
  const toast = useToast()
  const items = ref<T[]>([]) as Ref<T[]>
  const totalRecords = ref(0)
  const loading = ref(false)
  const page = ref(Number(route.query.page) || 0)
  const rows = ref(Number(route.query.rows) || 10)
  const search = ref((route.query.search as string) || '')

  let debounceTimer: ReturnType<typeof setTimeout> | null = null

  function syncQueryParam() {
    const query: Record<string, string> = {}
    if (search.value) query.search = search.value
    if (page.value > 0) query.page = String(page.value)
    if (rows.value !== 10) query.rows = String(rows.value)
    router.replace({ query })
  }

  async function load() {
    loading.value = true
    try {
      const { data } = await fetcher(page.value, rows.value, search.value || undefined)
      items.value = data.content
      totalRecords.value = data.totalElements
    } catch {
      toast.add({ severity: 'error', summary: 'Error', detail: errorMessage, life: 3000 })
    } finally {
      loading.value = false
    }
  }

  function onPage(event: { page: number; rows: number }) {
    page.value = event.page
    rows.value = event.rows
    syncQueryParam()
    load()
  }

  function onSearch() {
    if (debounceTimer) clearTimeout(debounceTimer)
    debounceTimer = setTimeout(() => {
      page.value = 0
      syncQueryParam()
      load()
    }, 300)
  }

  onMounted(load)

  const first = computed(() => page.value * rows.value)

  return { items, totalRecords, first, loading, rows, search, load, onPage, onSearch }
}
