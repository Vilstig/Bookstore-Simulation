<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import Select from 'primevue/select'
import { FilterService } from '@primevue/core/api'
import type { AxiosResponse } from 'axios'
import type { PageResponse } from '@/types'
import { useErrorHandler } from '@/composables/useErrorHandler'

interface SelectOption {
  label: string
  value: string
}

const PAGE_SIZE = 20
const MAX_SCROLL_HEIGHT = 14 * 16
const FILTER_NAME = 'lazySelectPassThrough'

FilterService.register(FILTER_NAME, () => true)

const props = defineProps<{
  modelValue: string | null
  fetcher: (page: number, size: number, search?: string) => Promise<AxiosResponse<PageResponse<any>>>
  labelFn: (item: any) => string
  optionValue?: string
  placeholder?: string
  initialItem?: any
}>()

const emit = defineEmits<{ 'update:modelValue': [value: string | null] }>()
const { handleError } = useErrorHandler()

const options = ref<SelectOption[]>([])
const loadedPages = new Set<number>()
const injectedIdx = ref(-1)
const searchTerm = ref('')

const itemSize = ref(38)
const listGap = ref(2)
const listPadding = ref(8)

let filterTimer: ReturnType<typeof setTimeout> | null = null

function measureThemeValues() {
  const root = document.documentElement
  const style = getComputedStyle(root)

  const optionPadY = parseFloat(style.getPropertyValue('--p-select-option-padding')?.split(' ')[0]) || 0.5
  const fontSize = parseFloat(style.fontSize) || 16
  const lineHeight = fontSize * 1.2

  itemSize.value = Math.ceil(lineHeight + optionPadY * fontSize * 2)

  const gap = style.getPropertyValue('--p-select-list-gap')
  if (gap) listGap.value = parseFloat(gap) || 2

  const pad = style.getPropertyValue('--p-select-list-padding')
  if (pad) {
    const topBottom = parseFloat(pad.split(' ')[0]) || 0
    const unit = pad.includes('rem') ? fontSize : 1
    listPadding.value = Math.ceil(topBottom * unit * 2)
  }
}

const scrollHeight = computed(() => {
  const n = options.value.length
  const totalHeight = n * itemSize.value + Math.max(0, n - 1) * listGap.value + listPadding.value
  return `${Math.min(totalHeight, MAX_SCROLL_HEIGHT)}px`
})

function ensureInitialItem() {
  if (!props.initialItem || !props.modelValue) return
  const valueKey = props.optionValue || 'id'
  const alreadyLoaded = options.value.some(o => o.value === props.modelValue)
  if (alreadyLoaded) return

  const idx = options.value.findIndex(o => o.value === '')
  if (idx !== -1) {
    options.value[idx] = {
      label: props.labelFn(props.initialItem),
      value: props.initialItem[valueKey],
    }
    injectedIdx.value = idx
  }
}

watch([() => props.modelValue, () => props.initialItem], () => {
  ensureInitialItem()
})

async function reloadOptions() {
  loadedPages.clear()
  injectedIdx.value = -1
  try {
    const search = searchTerm.value || undefined
    const { data } = await props.fetcher(0, PAGE_SIZE, search)
    const total = data.totalElements
    const placeholder: SelectOption = { label: 'Loading...', value: '' }
    options.value = Array.from({ length: total }, () => ({ ...placeholder }))
    fillPage(0, data.content)
    ensureInitialItem()
  } catch (err) {
    handleError(err, 'Failed to load options')
  }
}

onMounted(() => {
  measureThemeValues()
  reloadOptions()
})

function fillPage(page: number, content: any[]) {
  const start = page * PAGE_SIZE
  const valueKey = props.optionValue || 'id'

  content.forEach((item, i) => {
    const value = item[valueKey]

    if (injectedIdx.value !== -1 && options.value[injectedIdx.value]?.value === value) {
      options.value[injectedIdx.value] = { label: 'Loading...', value: '' }
      injectedIdx.value = -1
    }

    options.value[start + i] = {
      label: props.labelFn(item),
      value: value,
    }
  })
  loadedPages.add(page)
}

async function onLazyLoad(event: { first: number; last: number }) {
  const firstPage = Math.floor(event.first / PAGE_SIZE)
  const lastPage = Math.floor(event.last / PAGE_SIZE)

  for (let p = firstPage; p <= lastPage; p++) {
    if (loadedPages.has(p)) continue
    loadedPages.add(p)
    try {
      const { data } = await props.fetcher(p, PAGE_SIZE, searchTerm.value || undefined)
      fillPage(p, data.content)
    } catch {
      loadedPages.delete(p)
    }
  }
}

function onFilter(event: { value: string }) {
  searchTerm.value = event.value
  if (filterTimer) clearTimeout(filterTimer)
  filterTimer = setTimeout(() => reloadOptions(), 300)
}
</script>

<template>
  <Select
    :modelValue="modelValue"
    @update:modelValue="emit('update:modelValue', $event)"
    :options="options"
    optionLabel="label"
    optionValue="value"
    :placeholder="placeholder"
    :scrollHeight="scrollHeight"
    :virtualScrollerOptions="{
      lazy: true,
      itemSize: itemSize,
      onLazyLoad,
    }"
    filter
    :filterMatchMode="FILTER_NAME"
    @filter="onFilter"
    fluid
  />
</template>
