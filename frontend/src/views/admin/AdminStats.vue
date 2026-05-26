<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import Chart from 'primevue/chart'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import ProgressSpinner from 'primevue/progressspinner'
import Select from 'primevue/select'
import StatCard from '@/components/StatCard.vue'
import {
  getRentalsByMonth,
  getRentalsStatus,
  getSummary,
  getTopAuthors,
  getTopBooks,
  getTopReaders,
} from '@/api/stats'
import type {
  MonthlyBucket,
  Period,
  RentalsStatus,
  StatsSummary,
  TopAuthor,
  TopBook,
  TopReader,
} from '@/types'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { useTheme } from '@/composables/useTheme'
import { useEventTracking } from '@/composables/useEventTracking'
import { formatLocalDate } from '@/utils/date'

const { handleError } = useErrorHandler()
const { dark } = useTheme()
const { track } = useEventTracking()

const selectedPeriod = ref<Period>('LAST_MONTH')
const periodOptions: { label: string; value: Period }[] = [
  { label: 'Today', value: 'TODAY' },
  { label: 'Last week', value: 'LAST_WEEK' },
  { label: 'Last month', value: 'LAST_MONTH' },
  { label: 'Last year', value: 'LAST_YEAR' },
  { label: 'Total', value: 'TOTAL' },
]

const FALLBACK = {
  primary: '#10b981',
  text: '#374151',
  textMuted: '#6b7280',
  border: '#e5e7eb',
  orange: '#f97316',
  green: '#22c55e',
  surface: '#ffffff',
  // Dark-mode overrides — PrimeVue Aura's --p-text-color tints slightly with the
  // primary palette in dark mode, which reads as greenish on the chart cards.
  textDark: '#ffffff',
  textMutedDark: '#cbd5e1',
} as const

function chartText(): string {
  return dark.value ? FALLBACK.textDark : cssVar('--p-text-color', FALLBACK.text)
}

function chartMuted(): string {
  return dark.value ? FALLBACK.textMutedDark : cssVar('--p-text-muted-color', FALLBACK.textMuted)
}

// Start loading=true so the initial render is the spinner, not the
// chart shells with empty data. Otherwise the charts mount once with no
// data, fire chart.js/auto's dynamic import, then unmount when load()
// flips loading=true a tick later. The deferred Chart init then sees a
// null canvas ref and throws "Cannot read properties of null (reading 'id')".
const loading = ref(true)
const summary = ref<StatsSummary | null>(null)
const topBooks = ref<TopBook[]>([])
const topAuthors = ref<TopAuthor[]>([])
const topReaders = ref<TopReader[]>([])
const monthlyBuckets = ref<MonthlyBucket[]>([])
const rentalsStatus = ref<RentalsStatus | null>(null)

function cssVar(name: string, fallback: string): string {
  if (typeof document === 'undefined') return fallback
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

const summaryCards = computed(() => {
  const s = summary.value
  return [
    { label: 'Authors', value: s?.totalAuthors ?? 0, icon: 'pi pi-users', color: 'var(--p-blue-500)' },
    { label: 'Books', value: s?.totalBooks ?? 0, icon: 'pi pi-book', color: 'var(--p-green-500)' },
    { label: 'Readers', value: s?.totalReaders ?? 0, icon: 'pi pi-id-card', color: 'var(--p-yellow-500)' },
    { label: 'Rentals', value: s?.totalRentals ?? 0, icon: 'pi pi-calendar', color: 'var(--p-red-500)' },
    { label: 'Active rentals', value: s?.activeRentals ?? 0, icon: 'pi pi-clock', color: 'var(--p-orange-500)' },
    {
      label: 'Avg rental days',
      value: s ? Math.round((s.avgRentalDays ?? 0) * 10) / 10 : 0,
      icon: 'pi pi-hourglass',
      color: 'var(--p-purple-500)',
    },
  ]
})

const lineChartData = computed(() => {
  const primary = cssVar('--p-primary-color', FALLBACK.primary)
  const primary500 = cssVar('--p-primary-500', primary)
  return {
    labels: monthlyBuckets.value.map((b) => b.month),
    datasets: [
      {
        label: 'Rentals',
        data: monthlyBuckets.value.map((b) => b.count),
        borderColor: primary500,
        backgroundColor: primary500 + '33',
        tension: 0.3,
        fill: true,
      },
    ],
  }
})

const lineChartOptions = computed(() => {
  const text = chartText()
  const muted = chartMuted()
  const border = cssVar('--p-content-border-color', FALLBACK.border)
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { labels: { color: text } },
      title: { display: true, text: 'Rentals per month (last 12)', color: text },
    },
    scales: {
      x: { ticks: { color: muted }, grid: { color: border } },
      y: { beginAtZero: true, ticks: { color: muted, precision: 0 }, grid: { color: border } },
    },
  }
})

const doughnutChartData = computed(() => {
  const active = rentalsStatus.value?.active ?? 0
  const returned = rentalsStatus.value?.returned ?? 0
  return {
    labels: ['Active', 'Returned'],
    datasets: [
      {
        data: [active, returned],
        backgroundColor: [cssVar('--p-orange-500', FALLBACK.orange), cssVar('--p-green-500', FALLBACK.green)],
        borderWidth: 0,
      },
    ],
  }
})

const doughnutChartOptions = computed(() => {
  const text = chartText()
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { position: 'bottom' as const, labels: { color: text } },
      title: { display: true, text: 'Active vs returned', color: text },
    },
  }
})

function truncate(s: string, max = 20): string {
  if (s.length <= max) return s
  return s.slice(0, max - 1) + '…'
}

const barChartData = computed(() => {
  const primary500 = cssVar('--p-primary-500', cssVar('--p-primary-color', FALLBACK.primary))
  return {
    labels: topBooks.value.map((b) => truncate(b.title, 20)),
    datasets: [
      {
        label: 'Rentals',
        data: topBooks.value.map((b) => b.rentalCount),
        backgroundColor: primary500,
        borderColor: primary500,
        borderWidth: 1,
      },
    ],
  }
})

const barChartOptions = computed(() => {
  const text = chartText()
  const muted = chartMuted()
  const border = cssVar('--p-content-border-color', FALLBACK.border)
  const fullTitles = topBooks.value.map((b) => b.title)
  return {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      title: { display: true, text: 'Top 10 books by rentals', color: text },
      tooltip: {
        callbacks: {
          title: (items: { dataIndex: number }[]) => {
            const idx = items?.[0]?.dataIndex ?? 0
            return fullTitles[idx] ?? ''
          },
        },
      },
    },
    scales: {
      x: { ticks: { color: muted, autoSkip: false, maxRotation: 45, minRotation: 30 }, grid: { color: border } },
      y: { beginAtZero: true, ticks: { color: muted, precision: 0 }, grid: { color: border } },
    },
  }
})

let inFlight: AbortController | null = null

async function load() {
  // Cancel any previous in-flight load so only the latest period wins.
  inFlight?.abort()
  const controller = new AbortController()
  inFlight = controller
  const opts = { today: formatLocalDate(new Date()), signal: controller.signal }

  loading.value = true
  try {
    const period = selectedPeriod.value
    const results = await Promise.allSettled([
      getSummary(period, opts),
      getTopBooks(10, period, opts),
      getTopAuthors(10, period, opts),
      getTopReaders(10, period, opts),
      getRentalsByMonth(opts),
      getRentalsStatus(period, opts),
    ])

    // If a newer load() superseded this one, drop the results silently.
    if (controller.signal.aborted) return

    const [sumR, booksR, authorsR, readersR, monthlyR, statusR] = results

    if (sumR.status === 'fulfilled') summary.value = sumR.value.data
    if (booksR.status === 'fulfilled') topBooks.value = booksR.value.data
    if (authorsR.status === 'fulfilled') topAuthors.value = authorsR.value.data
    if (readersR.status === 'fulfilled') topReaders.value = readersR.value.data
    if (monthlyR.status === 'fulfilled') monthlyBuckets.value = monthlyR.value.data
    if (statusR.status === 'fulfilled') rentalsStatus.value = statusR.value.data

    const firstError = results.find((r) => r.status === 'rejected') as
      | PromiseRejectedResult
      | undefined
    if (firstError) {
      handleError(firstError.reason, 'Failed to load some statistics')
    }
  } finally {
    if (!controller.signal.aborted) {
      loading.value = false
    }
  }
}

onMounted(load)
watch(selectedPeriod, (newVal) => {
  track('period-change', { meta: { period: newVal } })
  load()
})
onBeforeUnmount(() => inFlight?.abort())
</script>

<template>
  <div class="page-header">
    <div class="page-header-text">
      <h1>Statistics</h1>
      <p class="page-subtitle">Library activity at a glance</p>
    </div>
    <Select
      v-model="selectedPeriod"
      :options="periodOptions"
      option-label="label"
      option-value="value"
      class="period-select"
    />
  </div>

  <div v-if="loading" class="stats-loading">
    <ProgressSpinner />
  </div>

  <template v-else>
    <div class="stats-grid">
      <StatCard
        v-for="card in summaryCards"
        :key="card.label"
        :label="card.label"
        :value="card.value"
        :icon-class="card.icon"
        :icon-color="card.color"
      />
    </div>

    <div class="charts-grid">
      <div class="chart-wrapper">
        <Chart
          :key="dark ? 'line-d' : 'line-l'"
          type="line"
          :data="lineChartData"
          :options="lineChartOptions"
          class="chart-canvas"
        />
      </div>
      <div class="chart-wrapper">
        <Chart
          :key="dark ? 'doughnut-d' : 'doughnut-l'"
          type="doughnut"
          :data="doughnutChartData"
          :options="doughnutChartOptions"
          class="chart-canvas"
        />
      </div>
      <div class="chart-wrapper">
        <Chart
          :key="dark ? 'bar-d' : 'bar-l'"
          type="bar"
          :data="barChartData"
          :options="barChartOptions"
          class="chart-canvas"
        />
      </div>
    </div>

    <div class="tables-grid">
      <div class="table-wrapper">
        <h2 class="table-title">Top readers</h2>
        <div class="table-scroll">
          <DataTable
            :value="topReaders"
            sortField="totalRentals"
            :sortOrder="-1"
            responsiveLayout="scroll"
            stripedRows
          >
            <template #empty>
              <div class="empty-state">
                <i class="pi pi-id-card empty-state-icon" />
                <p>No data</p>
              </div>
            </template>
            <Column field="name" header="Name" sortable />
            <Column field="surname" header="Surname" sortable />
            <Column field="totalRentals" header="Total rentals" sortable />
            <Column field="activeRentals" header="Active rentals" sortable />
          </DataTable>
        </div>
      </div>

      <div class="table-wrapper">
        <h2 class="table-title">Top authors</h2>
        <div class="table-scroll">
          <DataTable
            :value="topAuthors"
            sortField="rentalCount"
            :sortOrder="-1"
            responsiveLayout="scroll"
            stripedRows
          >
            <template #empty>
              <div class="empty-state">
                <i class="pi pi-users empty-state-icon" />
                <p>No data</p>
              </div>
            </template>
            <Column field="name" header="Name" sortable />
            <Column field="surname" header="Surname" sortable />
            <Column field="bookCount" header="Books" sortable />
            <Column field="rentalCount" header="Rentals" sortable />
          </DataTable>
        </div>
      </div>

      <div class="table-wrapper table-wrapper-full">
        <h2 class="table-title">Top books</h2>
        <div class="table-scroll">
          <DataTable
            :value="topBooks"
            sortField="rentalCount"
            :sortOrder="-1"
            responsiveLayout="scroll"
            stripedRows
          >
            <template #empty>
              <div class="empty-state">
                <i class="pi pi-book empty-state-icon" />
                <p>No data</p>
              </div>
            </template>
            <Column field="title" header="Title" sortable />
            <Column field="authorName" header="Author" sortable />
            <Column field="rentalCount" header="Rentals" sortable />
          </DataTable>
        </div>
      </div>
    </div>
  </template>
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
}
.period-select {
  min-width: 12rem;
}
.stats-loading {
  display: flex;
  justify-content: center;
  padding: 3rem 0;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 1rem;
}
.charts-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 1.5rem;
  margin-top: 2rem;
}
.chart-wrapper {
  border: 1px solid var(--p-content-border-color);
  border-radius: 0.5rem;
  background: var(--p-content-background);
  padding: 1rem;
  min-height: 320px;
  display: flex;
  align-items: stretch;
}
.chart-canvas {
  width: 100%;
  height: 300px;
}
.tables-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 1.5rem;
  margin-top: 2rem;
}
.table-wrapper-full {
  grid-column: 1 / -1;
}
@media (max-width: 1024px) {
  .tables-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
.table-wrapper {
  border: 1px solid var(--p-content-border-color);
  border-radius: 0.5rem;
  background: var(--p-content-background);
  padding: 1rem;
  min-width: 0;
}
.table-title {
  margin-top: 0;
  margin-bottom: 0.75rem;
  font-size: 1.1rem;
}
.table-scroll {
  overflow-x: auto;
  min-width: 0;
}
/* Force primary colour on the active sorted column header in both themes.
   PrimeVue 4 Aura applies it in light mode but the dark-mode token mapping
   leaves the header text at the default colour. */
.table-scroll :deep(.p-sortable-column.p-highlight),
.table-scroll :deep(.p-sortable-column[data-p-highlight="true"]),
.table-scroll :deep(.p-datatable-column-sorted) {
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
</style>
