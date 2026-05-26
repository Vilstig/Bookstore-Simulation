<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, computed, watch } from 'vue'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import ProgressSpinner from 'primevue/progressspinner'
import Tag from 'primevue/tag'
import InputText from 'primevue/inputtext'
import IconField from 'primevue/iconfield'
import InputIcon from 'primevue/inputicon'
import type { VirtualScrollerProps } from 'primevue/virtualscroller'
import { getRecentEvents, openEventStream } from '@/api/events'
import type { UserEvent } from '@/types'
import { useErrorHandler } from '@/composables/useErrorHandler'

const { handleError } = useErrorHandler()

const events = ref<UserEvent[]>([])
const loading = ref(false)
const live = ref(false)
const searchQuery = ref('')
// Debounced mirror of searchQuery — driven by the watcher below. Filtering and
// the "X of Y" counter both read from this so they stop flickering on each
// keystroke; the input itself stays bound to searchQuery so the user sees
// what they're typing immediately.
const debouncedQuery = ref('')
const SEARCH_DEBOUNCE_MS = 200
// Cap on how many newest-end events the live SSE stream can prepend before we
// start dropping the oldest live arrivals. History fetched via scroll-to-load
// is exempt from this cap — we keep it all so the user can keep scrolling
// without their loaded window shrinking from the top.
const LIVE_PREPEND_CAP = 200
const HISTORY_PAGE = 50
// Events younger than this use the 1Hz tick so "5s ago" counts up smoothly.
// Older events use the 30s tick — granularity invisible at minute/hour scale.
const FRESH_THRESHOLD_MS = 5 * 60 * 1000

const historyExhausted = ref(false)
const historyLoaded = ref(false)
const loadingOlder = ref(false)

let searchDebounceId: number | null = null
watch(searchQuery, (value) => {
  if (searchDebounceId !== null) clearTimeout(searchDebounceId)
  searchDebounceId = window.setTimeout(() => {
    debouncedQuery.value = value
    searchDebounceId = null
  }, SEARCH_DEBOUNCE_MS)
})

const filteredEvents = computed(() => {
  const q = debouncedQuery.value.trim().toLowerCase()
  if (!q) return events.value
  return events.value.filter((ev) => {
    if (ev.userEmail?.toLowerCase().includes(q)) return true
    if (ev.type?.toLowerCase().includes(q)) return true
    if (ev.route?.toLowerCase().includes(q)) return true
    if (ev.target?.toLowerCase().includes(q)) return true
    if (ev.meta && JSON.stringify(ev.meta).toLowerCase().includes(q)) return true
    return false
  })
})

let controller: AbortController | null = null

// Two ticks instead of one. Fresh events count up second-by-second; old events
// only update every 30s — invisible at "5m ago" granularity but cuts the
// per-tick re-render rate by 30× when the table contains lots of older rows.
const nowFresh = ref(Date.now())
const nowOld = ref(Date.now())
let freshTicker: number | null = null
let oldTicker: number | null = null

function relTimeFor(data: UserEvent): string {
  const t = Date.parse(data.timestamp)
  if (Number.isNaN(t)) return data.timestamp
  // Reactive dependency flips when an event ages past the threshold: while
  // fresh, this row re-renders on every nowFresh tick (1s); once old, only
  // on nowOld ticks (30s). Vue tracks dependencies per execution, so the
  // crossover happens automatically on the next render.
  const isFresh = Date.now() - t < FRESH_THRESHOLD_MS
  const ref = isFresh ? nowFresh.value : nowOld.value
  const diffMs = ref - t
  const sec = Math.max(0, Math.round(diffMs / 1000))
  if (sec < 60) return `${sec}s ago`
  const min = Math.round(sec / 60)
  if (min < 60) return `${min}m ago`
  const hr = Math.round(min / 60)
  if (hr < 24) return `${hr}h ago`
  const day = Math.round(hr / 24)
  return `${day}d ago`
}

function metaCompact(meta: Record<string, unknown> | null): string {
  if (!meta || Object.keys(meta).length === 0) return ''
  return JSON.stringify(meta)
}

function metaFull(meta: Record<string, unknown> | null): string {
  if (!meta) return ''
  return JSON.stringify(meta, null, 2)
}

function typeSeverity(type: string): 'success' | 'info' | 'warn' | 'secondary' | 'danger' {
  switch (type) {
    case 'login':
    case 'create':
      return 'success'
    case 'logout':
      return 'warn'
    case 'update':
    case 'mutation':
      return 'info'
    case 'delete':
      return 'danger'
    case 'navigation':
    case 'period-change':
      return 'secondary'
    default:
      return 'secondary'
  }
}

const totalCount = computed(() => events.value.length)
const filteredCount = computed(() => filteredEvents.value.length)
const isFiltering = computed(() => debouncedQuery.value.trim().length > 0)

async function startStream() {
  controller = new AbortController()
  try {
    await openEventStream({
      signal: controller.signal,
      onConnected() {
        live.value = true
      },
      onMessage(ev) {
        // Avoid duplicates if the seed list already contained this event.
        if (events.value.some((e) => e.id === ev.id)) return
        events.value.unshift(ev)
        // Trim only when no history has been loaded — once the user has
        // scrolled to load older events, we don't want a flurry of live
        // activity to evict from the end (which would drop their history).
        if (!historyLoaded.value && events.value.length > LIVE_PREPEND_CAP) {
          events.value.length = LIVE_PREPEND_CAP
        }
      },
      onError(err) {
        // Don't surface aborts (caller-initiated tear down on unmount).
        const e = err as { name?: string }
        if (e?.name === 'AbortError') return
        live.value = false
      },
    })
  } catch (err) {
    const e = err as { name?: string }
    if (e?.name !== 'AbortError') {
      handleError(err, 'Live event stream disconnected')
    }
  }
}

async function load() {
  loading.value = true
  try {
    const { data } = await getRecentEvents(HISTORY_PAGE)
    events.value = data
    // If the very first fetch is short, the server has no more — skip future
    // scroll-fetches.
    if (data.length < HISTORY_PAGE) historyExhausted.value = true
  } catch (err) {
    handleError(err, 'Failed to load recent events')
  } finally {
    loading.value = false
  }
}

async function loadOlder() {
  if (loadingOlder.value || historyExhausted.value || events.value.length === 0) return
  const oldest = events.value[events.value.length - 1]
  loadingOlder.value = true
  try {
    const { data } = await getRecentEvents(HISTORY_PAGE, oldest.timestamp)
    if (data.length === 0) {
      historyExhausted.value = true
      return
    }
    // Dedupe by id — SSE prepends and history fetch could in theory overlap
    // (very unlikely with strictly-before semantics, but cheap insurance).
    const known = new Set(events.value.map((e) => e.id))
    const fresh = data.filter((e) => !known.has(e.id))
    if (fresh.length > 0) {
      events.value.push(...fresh)
      historyLoaded.value = true
    }
    if (data.length < HISTORY_PAGE) historyExhausted.value = true
  } catch (err) {
    handleError(err, 'Failed to load older events')
  } finally {
    loadingOlder.value = false
  }
}

function onScrollIndex({ last }: { first: number; last: number }) {
  // While filtering, the rendered array is `filteredEvents` and `last` indexes
  // into it. Loading older history wouldn't match the active filter anyway, so
  // just skip — the user can clear the search to keep digging.
  if (isFiltering.value) return
  if (last >= events.value.length - 5) {
    void loadOlder()
  }
}

// PrimeVue's VirtualScrollerProps type omits the `onSomeEvent` callback
// shorthand. At runtime DataTable spreads this object via mergeProps into the
// inner VirtualScroller, where Vue wires `onSomeEvent` props as listeners for
// the `some-event` emit — so the callback works. The intersection type below
// preserves type-checking for the official props (e.g. `itemSize`) while
// allowing the runtime-only listener.
type VirtualScrollerOpts = VirtualScrollerProps & {
  onScrollIndexChange: (event: { first: number; last: number }) => void
}
const virtualScrollerOpts: VirtualScrollerOpts = {
  itemSize: 48,
  onScrollIndexChange: onScrollIndex,
}

onMounted(async () => {
  await load()
  void startStream()
  freshTicker = window.setInterval(() => {
    nowFresh.value = Date.now()
  }, 1000)
  oldTicker = window.setInterval(() => {
    nowOld.value = Date.now()
  }, 30000)
})

onBeforeUnmount(() => {
  controller?.abort()
  controller = null
  if (freshTicker !== null) {
    window.clearInterval(freshTicker)
    freshTicker = null
  }
  if (oldTicker !== null) {
    window.clearInterval(oldTicker)
    oldTicker = null
  }
  if (searchDebounceId !== null) {
    clearTimeout(searchDebounceId)
    searchDebounceId = null
  }
})
</script>

<template>
  <div class="page-header">
    <div class="page-header-text">
      <h1>Activity</h1>
      <p class="page-subtitle">
        Live feed of authenticated user actions
        <span v-if="live" class="live-dot" v-tooltip="'Live'" />
      </p>
    </div>
    <div class="page-header-actions">
      <IconField>
        <InputIcon class="pi pi-search" />
        <InputText v-model="searchQuery" placeholder="Search..." class="search-input" />
      </IconField>
      <span class="event-count">
        <template v-if="isFiltering">{{ filteredCount }} of {{ totalCount }}</template>
        <template v-else>{{ totalCount }}</template>
        recent event{{ totalCount === 1 ? '' : 's' }}
        <i
          v-if="!historyExhausted"
          class="pi pi-info-circle event-count-info"
          v-tooltip="'Scroll to the bottom to load older events'"
        />
      </span>
    </div>
  </div>

  <div v-if="loading" class="activity-loading">
    <ProgressSpinner />
  </div>

  <div v-else class="table-wrapper">
    <DataTable
      :value="filteredEvents"
      :scrollable="true"
      scrollHeight="70vh"
      :virtualScrollerOptions="virtualScrollerOpts"
      sortField="timestamp"
      :sortOrder="-1"
      stripedRows
    >
      <template #empty>
        <div class="empty-state">
          <i class="pi pi-bolt empty-state-icon" />
          <p>No events yet</p>
        </div>
      </template>
      <Column header="Time" sortable field="timestamp" headerStyle="width: 8rem">
        <template #body="{ data }">
          <span v-tooltip="new Date(data.timestamp).toLocaleString()">{{ relTimeFor(data) }}</span>
        </template>
      </Column>
      <Column field="userEmail" header="User" sortable />
      <Column header="Type" sortable field="type" headerStyle="width: 10rem">
        <template #body="{ data }">
          <Tag :value="data.type" :severity="typeSeverity(data.type)" />
        </template>
      </Column>
      <Column field="route" header="Route" sortable>
        <template #body="{ data }">
          <span class="mono">{{ data.route ?? '-' }}</span>
        </template>
      </Column>
      <Column field="target" header="Target" sortable headerStyle="width: 8rem">
        <template #body="{ data }">
          <span class="mono">{{ data.target ?? '-' }}</span>
        </template>
      </Column>
      <Column header="Meta">
        <template #body="{ data }">
          <span v-if="data.meta" class="mono meta-cell" v-tooltip="metaFull(data.meta)">
            {{ metaCompact(data.meta) }}
          </span>
          <span v-else>-</span>
        </template>
      </Column>
    </DataTable>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 1rem;
  margin-bottom: 1.5rem;
}
.page-header-text h1 {
  margin: 0;
}
.page-subtitle {
  color: var(--p-text-muted-color);
  margin-top: 0.25rem;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.live-dot {
  display: inline-block;
  width: 0.6rem;
  height: 0.6rem;
  border-radius: 50%;
  background: var(--p-green-500);
  box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7);
  animation: live-pulse 2s infinite;
}
@keyframes live-pulse {
  0% { box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7); }
  70% { box-shadow: 0 0 0 8px rgba(34, 197, 94, 0); }
  100% { box-shadow: 0 0 0 0 rgba(34, 197, 94, 0); }
}
.page-header-actions {
  display: flex;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
}
.search-input {
  min-width: 14rem;
}
.event-count {
  color: var(--p-text-muted-color);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.event-count-info {
  margin-left: 0.25rem;
  font-size: 0.9em;
  cursor: help;
}
.activity-loading {
  display: flex;
  justify-content: center;
  padding: 3rem 0;
}
.table-wrapper {
  border: 1px solid var(--p-content-border-color);
  border-radius: 0.5rem;
  background: var(--p-content-background);
  padding: 1rem;
  min-width: 0;
}
.table-wrapper :deep(.p-sortable-column.p-highlight),
.table-wrapper :deep(.p-sortable-column[data-p-highlight="true"]),
.table-wrapper :deep(.p-datatable-column-sorted) {
  color: var(--p-primary-color);
}
.empty-state {
  text-align: center;
  padding: 1.5rem 0;
  color: var(--p-text-muted-color);
}
.empty-state-icon {
  font-size: 1.5rem;
  display: block;
  margin-bottom: 0.5rem;
}
.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 0.85em;
}
.meta-cell {
  display: inline-block;
  max-width: 14rem;
  vertical-align: middle;
  white-space: nowrap;
  overflow-x: auto;
  /* Full text is in the DOM (not truncated in JS), so triple-click + Ctrl+C
     copies the whole compact JSON regardless of how much fits the viewport.
     The cell scrolls horizontally inside its own bounds — the table itself
     stays within its container. */
}
</style>
