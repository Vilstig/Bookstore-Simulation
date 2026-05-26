<script setup lang="ts">
import Button from 'primevue/button'
import Tag from 'primevue/tag'
import Avatar from 'primevue/avatar'
import { useToast } from 'primevue/usetoast'
import GoogleSignInButton from '@/components/GoogleSignInButton.vue'
import { useTheme } from '@/composables/useTheme'
import { useAuth } from '@/composables/useAuth'
import { computed, ref, useTemplateRef, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import type { Role } from '@/types'

const { dark, toggle } = useTheme()
const { user, isAuthenticated, hasRole, logout, role } = useAuth()
const router = useRouter()
const toast = useToast()

interface MenuItem {
  label: string
  icon: string
  routeName: string
  roles?: Role[]
  admin?: boolean
}

const allMenuItems: MenuItem[] = [
  { label: 'Home', icon: 'pi pi-home', routeName: 'home' },
  { label: 'Authors', icon: 'pi pi-users', routeName: 'authors', roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] },
  { label: 'Books', icon: 'pi pi-book', routeName: 'books', roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] },
  { label: 'Readers', icon: 'pi pi-id-card', routeName: 'readers', roles: ['EMPLOYEE', 'ADMIN'] },
  { label: 'Rentals', icon: 'pi pi-calendar', routeName: 'rentals', roles: ['EMPLOYEE', 'ADMIN'] },
  { label: 'Users', icon: 'pi pi-shield', routeName: 'admin-users', roles: ['ADMIN'], admin: true },
  { label: 'Stats', icon: 'pi pi-chart-bar', routeName: 'admin-stats', roles: ['ADMIN'], admin: true },
  { label: 'Activity', icon: 'pi pi-bolt', routeName: 'admin-activity', roles: ['ADMIN'], admin: true },
]

const visibleMenuItems = computed(() =>
  allMenuItems.filter((item) => !item.roles || hasRole(...item.roles)),
)

const primaryMenuItems = computed(() => visibleMenuItems.value.filter((i) => !i.admin))
const adminMenuItems = computed(() => visibleMenuItems.value.filter((i) => i.admin))

const pictureError = ref(false)

// Content-aware navbar mode. CSS handles 1-row vs 2-row transition automatically
// (flex-wrap on the container). JS only decides whether to hide labels: if either
// part's natural full-label width exceeds the available container width, we hide
// labels (compact) — at which point the container may un-wrap because the rows
// are narrower. Visible nav + hidden full-label "ghost" rows are observed via
// a single ResizeObserver.
const compact = ref(false)
const navRef = useTemplateRef<HTMLElement>('nav-ref')
const ghostPrimaryRef = useTemplateRef<HTMLElement>('ghost-primary-ref')
const ghostSecondaryRef = useTemplateRef<HTMLElement>('ghost-secondary-ref')

let resizeObserver: ResizeObserver | null = null
let recalcRaf = 0
let navPadX: number | null = null

function recalculate() {
  recalcRaf = 0
  const nav = navRef.value
  const ghostP = ghostPrimaryRef.value
  const ghostS = ghostSecondaryRef.value
  if (!nav || !ghostP || !ghostS) return
  if (navPadX === null) {
    const cs = getComputedStyle(nav)
    navPadX = (parseFloat(cs.paddingLeft) || 0) + (parseFloat(cs.paddingRight) || 0)
  }
  // Compare against content-box width — rows live inside the padding.
  const navContentWidth = nav.clientWidth - navPadX
  compact.value = ghostP.scrollWidth > navContentWidth || ghostS.scrollWidth > navContentWidth
}

function scheduleRecalculate() {
  if (recalcRaf) return
  recalcRaf = requestAnimationFrame(recalculate)
}

function roleSeverity(r: Role | null): 'success' | 'info' | 'warn' | 'secondary' {
  if (r === 'ADMIN') return 'success'
  if (r === 'EMPLOYEE') return 'info'
  if (r === 'BASIC') return 'warn'
  return 'secondary'
}

function onLogout() {
  logout()
  toast.add({ severity: 'info', summary: 'Signed out', life: 2000 })
  router.push({ name: 'home' })
}

function onAccessDenied(ev: Event) {
  const detail = (ev as CustomEvent<{ message: string }>).detail
  toast.add({
    severity: 'warn',
    summary: 'Access denied',
    detail: detail?.message || "You don't have access to that page",
    life: 3000,
  })
}

onMounted(() => {
  window.addEventListener('app:access-denied', onAccessDenied)
  resizeObserver = new ResizeObserver(scheduleRecalculate)
  if (navRef.value) resizeObserver.observe(navRef.value)
  if (ghostPrimaryRef.value) resizeObserver.observe(ghostPrimaryRef.value)
  if (ghostSecondaryRef.value) resizeObserver.observe(ghostSecondaryRef.value)
  scheduleRecalculate()
})
onBeforeUnmount(() => {
  window.removeEventListener('app:access-denied', onAccessDenied)
  resizeObserver?.disconnect()
  resizeObserver = null
  if (recalcRaf) {
    cancelAnimationFrame(recalcRaf)
    recalcRaf = 0
  }
})
</script>

<template>
  <div class="main-layout">
    <nav ref="nav-ref" class="navbar" :class="{ 'nav-compact': compact }">
      <div class="navbar-row navbar-row-primary">
        <RouterLink :to="{ name: 'home' }" class="navbar-brand">
          <img src="/stack-of-books.png" alt="Bookstore" class="layout-logo">
          <span class="layout-title">Bookstore</span>
        </RouterLink>
        <div class="navbar-menu">
          <RouterLink
            v-for="item in primaryMenuItems"
            :key="item.routeName"
            :to="{ name: item.routeName }"
            class="menu-item"
            active-class="menu-item-active"
            v-tooltip="compact ? item.label : undefined"
          >
            <span :class="item.icon" />
            <span class="menu-item-label">{{ item.label }}</span>
          </RouterLink>
        </div>
      </div>

      <div class="navbar-row navbar-row-secondary">
        <div v-if="adminMenuItems.length" class="navbar-menu navbar-menu-admin">
          <RouterLink
            v-for="item in adminMenuItems"
            :key="item.routeName"
            :to="{ name: item.routeName }"
            class="menu-item"
            active-class="menu-item-active"
            v-tooltip="compact ? item.label : undefined"
          >
            <span :class="item.icon" />
            <span class="menu-item-label">{{ item.label }}</span>
          </RouterLink>
        </div>
        <div class="navbar-end">
          <template v-if="isAuthenticated && user">
            <img
              v-if="user.pictureUrl && !pictureError"
              :src="user.pictureUrl"
              :alt="user.name || user.email"
              referrerpolicy="no-referrer"
              class="user-avatar-img"
              @error="pictureError = true"
            />
            <Avatar v-else :label="(user.name || user.email || '?').charAt(0).toUpperCase()" shape="circle" />
            <span class="user-name">{{ user.name || user.email }}</span>
            <Tag
              :value="compact ? (role?.charAt(0) ?? '') : (role ?? '')"
              :severity="roleSeverity(role)"
              v-tooltip="compact && role ? role : undefined"
            />
            <Button
              icon="pi pi-sign-out"
              text
              rounded
              severity="secondary"
              @click="onLogout"
              v-tooltip="'Sign out'"
            />
          </template>
          <template v-else>
            <GoogleSignInButton size="medium" />
          </template>
          <Button
            :icon="dark ? 'pi pi-sun' : 'pi pi-moon'"
            text
            rounded
            @click="toggle"
            v-tooltip="dark ? 'Light mode' : 'Dark mode'"
          />
        </div>
      </div>
    </nav>

    <!-- Ghost: off-screen, always full-label, single line, no wrap. Only the
         scrollWidth of its two rows is read. The visible heavy components
         (Google sign-in, PrimeVue Buttons) are replaced by fixed-size
         placeholders to avoid double-mounting (especially the GIS iframe).
         Approximate widths are good enough for the compact threshold. -->
    <nav class="navbar-ghost" aria-hidden="true">
      <div ref="ghost-primary-ref" class="navbar-row">
        <span class="navbar-brand">
          <img src="/stack-of-books.png" alt="" class="layout-logo">
          <span class="layout-title">Bookstore</span>
        </span>
        <div class="navbar-menu">
          <span
            v-for="item in primaryMenuItems"
            :key="item.routeName"
            class="menu-item"
          >
            <span :class="item.icon" />
            <span class="menu-item-label">{{ item.label }}</span>
          </span>
        </div>
      </div>
      <div ref="ghost-secondary-ref" class="navbar-row">
        <div v-if="adminMenuItems.length" class="navbar-menu">
          <span
            v-for="item in adminMenuItems"
            :key="item.routeName"
            class="menu-item"
          >
            <span :class="item.icon" />
            <span class="menu-item-label">{{ item.label }}</span>
          </span>
        </div>
        <div class="navbar-end">
          <template v-if="isAuthenticated && user">
            <span class="user-avatar-img" />
            <span class="user-name">{{ user.name || user.email }}</span>
            <span class="ghost-tag">{{ role ?? '' }}</span>
            <span class="ghost-icon-button" />
          </template>
          <template v-else>
            <span class="ghost-google" />
          </template>
          <span class="ghost-icon-button" />
        </div>
      </div>
    </nav>

    <div class="layout-scroll">
      <main class="layout-content">
        <slot />
      </main>
    </div>
  </div>
</template>

<style scoped>
/* Pin the layout to the viewport so the document never scrolls; nav stays
   fixed at the top while only the content area below it scrolls. */
.main-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
}
.navbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  padding: 0.5rem 1rem;
  background: var(--p-content-hover-background);
  border-radius: 0 0 0.5rem 0.5rem;
  gap: 0.5rem;
  row-gap: 0.5rem;
  flex-shrink: 0;
}
.layout-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}
.navbar-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: nowrap;
  /* Each row wants its natural max-content width. If both rows together exceed
     the container, CSS auto-wraps them onto their own lines. min-width: 0 lets
     the row shrink if/when compact mode kicks in. */
  flex: 0 0 max-content;
  min-width: 0;
}
.navbar-row-secondary {
  margin-left: auto;
}
.navbar-brand {
  display: flex;
  align-items: center;
  color: inherit;
  text-decoration: none;
  flex-shrink: 0;
}
.navbar-menu {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 0.25rem;
}
.navbar-end {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-shrink: 0;
}

.navbar.nav-compact .layout-title,
.navbar.nav-compact .menu-item-label,
.navbar.nav-compact .user-name {
  display: none;
}
.navbar.nav-compact .menu-item {
  padding: 0.5rem;
}

.user-name {
  font-weight: 500;
}
.user-avatar-img {
  width: 2rem;
  height: 2rem;
  border-radius: 50%;
  object-fit: cover;
  display: block;
  flex-shrink: 0;
}
.layout-logo {
  height: 2rem;
  width: auto;
  margin-right: 0.5rem;
  flex-shrink: 0;
}
.layout-title {
  font-weight: 700;
  font-size: 1.2rem;
  margin-right: 1rem;
  color: inherit;
  text-decoration: none;
}
.layout-content {
  max-width: 1200px;
  margin: 2rem auto;
  padding: 0 1rem;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.5rem 0.75rem;
  border-radius: 0.375rem;
  cursor: pointer;
  color: inherit;
  text-decoration: none;
  transition: background-color 0.15s;
  white-space: nowrap;
}
.menu-item:hover {
  background-color: var(--p-content-background);
}
.menu-item-active {
  background-color: var(--p-primary-color);
  color: var(--p-primary-contrast-color);
}
.menu-item-active:hover {
  background-color: var(--p-primary-hover-color);
  color: var(--p-primary-contrast-color);
}

/* Hidden ghost — fixed off-screen, immune to wrap so each row's scrollWidth
   reports the natural full-label single-line width. */
.navbar-ghost {
  position: absolute;
  visibility: hidden;
  pointer-events: none;
  left: -9999px;
  top: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  white-space: nowrap;
}
.navbar-ghost .navbar-row {
  flex-wrap: nowrap;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 0.5rem;
}
.navbar-ghost .navbar-menu {
  flex-wrap: nowrap;
  gap: 0.25rem;
}
.navbar-ghost .navbar-end {
  flex-wrap: nowrap;
  gap: 0.5rem;
}
.navbar-ghost .ghost-icon-button {
  display: inline-block;
  width: 2.5rem;
  height: 2.5rem;
}
.navbar-ghost .ghost-google {
  display: inline-block;
  width: 220px;
  height: 2.375rem;
}
.navbar-ghost .ghost-tag {
  display: inline-flex;
  align-items: center;
  padding: 0.25rem 0.5rem;
  font-size: 0.875rem;
  border-radius: 1rem;
}
</style>
