<script setup lang="ts">
import { ref, watch } from 'vue'
import Card from 'primevue/card'
import Button from 'primevue/button'
import ProgressSpinner from 'primevue/progressspinner'
import GoogleSignInButton from '@/components/GoogleSignInButton.vue'
import StatCard from '@/components/StatCard.vue'
import { getAuthors } from '@/api/authors'
import { getBooks } from '@/api/books'
import { getReaders } from '@/api/readers'
import { getRentals } from '@/api/rentals'
import { useAuth } from '@/composables/useAuth'
import { env } from '@/utils/env'

const { isAuthenticated, hasRole } = useAuth()

const LOCATION = env('LOCATION')
const mapSrc = `https://www.google.com/maps?q=${encodeURIComponent(LOCATION)}&output=embed`

const LOCATION_NAME = env('LOCATION_NAME', LOCATION)

const statsLoading = ref(false)
const stats = ref({
  authors: 0,
  books: 0,
  readers: 0,
  rentals: 0,
})

async function loadStats() {
  statsLoading.value = true
  const calls: Promise<unknown>[] = [getAuthors(0, 1), getBooks(0, 1)]
  const employeeOrAdmin = hasRole('EMPLOYEE', 'ADMIN')
  if (employeeOrAdmin) {
    calls.push(getReaders(0, 1), getRentals(0, 1))
  }
  const results = await Promise.allSettled(calls)
  const [a, b, r, rent] = results
  if (a && a.status === 'fulfilled') {
    stats.value.authors = (a.value as { data: { totalElements: number } }).data.totalElements
  }
  if (b && b.status === 'fulfilled') {
    stats.value.books = (b.value as { data: { totalElements: number } }).data.totalElements
  }
  if (r && r.status === 'fulfilled') {
    stats.value.readers = (r.value as { data: { totalElements: number } }).data.totalElements
  }
  if (rent && rent.status === 'fulfilled') {
    stats.value.rentals = (rent.value as { data: { totalElements: number } }).data.totalElements
  }
  statsLoading.value = false
}

watch(
  isAuthenticated,
  (authed) => {
    if (authed) loadStats()
  },
  { immediate: true },
)

const sections = [
  { title: 'Authors', icon: 'pi pi-users', key: 'authors' as const, routeName: 'authors', color: 'var(--p-blue-500)', roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] as const },
  { title: 'Books', icon: 'pi pi-book', key: 'books' as const, routeName: 'books', color: 'var(--p-green-500)', roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] as const },
  { title: 'Readers', icon: 'pi pi-id-card', key: 'readers' as const, routeName: 'readers', color: 'var(--p-yellow-500)', roles: ['EMPLOYEE', 'ADMIN'] as const },
  { title: 'Rentals', icon: 'pi pi-calendar', key: 'rentals' as const, routeName: 'rentals', color: 'var(--p-red-500)', roles: ['EMPLOYEE', 'ADMIN'] as const },
]
</script>

<template>
  <div>
    <h1 class="home-title">Welcome to the Bookstore</h1>
    <p class="home-subtitle">Management system for books, authors, readers, and rentals</p>

    <div v-if="!isAuthenticated" class="home-cta">
      <Card class="home-cta-card">
        <template #title>Sign in to access the library system</template>
        <template #content>
          <div class="home-cta-button">
            <GoogleSignInButton size="large" />
          </div>
        </template>
      </Card>
    </div>

    <template v-else>
      <div v-if="statsLoading" class="home-loading">
        <ProgressSpinner />
      </div>
      <div v-else class="home-grid">
        <StatCard
          v-for="s in sections"
          :key="s.key"
          v-show="hasRole(...s.roles)"
          :label="s.title"
          :value="stats[s.key]"
          :icon-class="s.icon"
          :icon-color="s.color"
        >
          <RouterLink :to="{ name: s.routeName }" custom v-slot="{ navigate }">
            <Button :label="'Go to ' + s.title.toLowerCase()" severity="secondary" text @click="navigate" />
          </RouterLink>
        </StatCard>
      </div>
    </template>

    <section v-if="LOCATION" class="home-map-section">
      <h2 class="home-map-title">Visit us at {{ LOCATION_NAME }}</h2>
      <div class="home-map">
        <iframe
          :src="mapSrc"
          class="home-map-iframe"
          referrerpolicy="no-referrer-when-downgrade"
          :title="`Map of ${LOCATION_NAME}`"
          allowfullscreen
        />
        </div>
    </section>
  </div>
</template>

<style scoped>
.home-title {
  text-align: center;
  margin-bottom: 0.5rem;
}
.home-subtitle {
  text-align: center;
  color: var(--p-text-muted-color);
  margin-bottom: 2rem;
}
.home-loading {
  display: flex;
  justify-content: center;
  padding: 3rem 0;
}
.home-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 1.5rem;
}
.home-cta {
  display: flex;
  justify-content: center;
}
.home-cta-card {
  max-width: 480px;
  text-align: center;
}
.home-cta-button {
  display: flex;
  justify-content: center;
  margin-top: 1rem;
}
.home-map-section {
  margin-top: 3rem;
}
.home-map-title {
  text-align: center;
  margin-bottom: 1rem;
}
.home-map {
  border-radius: 0.5rem;
  overflow: hidden;
  border: 1px solid var(--p-content-border-color);
  background: var(--p-content-background);
}
.home-map-iframe {
  width: 100%;
  height: 360px;
  border: 0;
  display: block;
}
</style>
