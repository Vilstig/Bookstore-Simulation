import { createRouter, createWebHistory } from 'vue-router'
import type { Role } from '@/types'
import { useAuth } from '@/composables/useAuth'

declare module 'vue-router' {
  interface RouteMeta {
    layout?: string
    roles?: Role[]
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('@/views/HomeView.vue'),
    },
    {
      path: '/authors',
      name: 'authors',
      component: () => import('@/views/authors/AuthorsList.vue'),
      meta: { roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] },
    },
    {
      path: '/readers',
      name: 'readers',
      component: () => import('@/views/readers/ReadersList.vue'),
      meta: { roles: ['EMPLOYEE', 'ADMIN'] },
    },
    {
      path: '/books',
      name: 'books',
      component: () => import('@/views/books/BooksList.vue'),
      meta: { roles: ['BASIC', 'EMPLOYEE', 'ADMIN'] },
    },
    {
      path: '/rentals',
      name: 'rentals',
      component: () => import('@/views/rentals/RentalsList.vue'),
      meta: { roles: ['EMPLOYEE', 'ADMIN'] },
    },
    {
      path: '/admin/users',
      name: 'admin-users',
      component: () => import('@/views/admin/AdminUsers.vue'),
      meta: { roles: ['ADMIN'] },
    },
    {
      path: '/admin',
      redirect: '/admin/users',
    },
    {
      path: '/admin/stats',
      name: 'admin-stats',
      component: () => import('@/views/admin/AdminStats.vue'),
      meta: { roles: ['ADMIN'] },
    },
    {
      path: '/admin/activity',
      name: 'admin-activity',
      component: () => import('@/views/admin/AdminActivity.vue'),
      meta: { roles: ['ADMIN'] },
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFound.vue'),
      meta: { layout: 'BlankLayout' },
    },
  ],
})

router.beforeEach(async (to) => {
  // Wait for auth restore so the first navigation sees real auth state, not
  // the empty defaults. Subsequent navs hit the memoised promise and resolve
  // instantly.
  await useAuth().restore()

  const { isAuthenticated, role } = useAuth()

  const roles = to.meta.roles
  if (!roles || roles.length === 0) {
    return true
  }

  if (!isAuthenticated.value) {
    window.dispatchEvent(
      new CustomEvent('app:access-denied', {
        detail: { message: 'Sign in with Google to access that page' },
      }),
    )
    return { name: 'home' }
  }

  if (!role.value || !roles.includes(role.value)) {
    window.dispatchEvent(
      new CustomEvent('app:access-denied', {
        detail: { message: "You don't have access to that page" },
      }),
    )
    return { name: 'home' }
  }

  return true
})

router.afterEach((to) => {
  // Lazy-import to avoid an eager-evaluation cycle:
  //   useEventTracking -> useAuth -> api/auth -> client (and we want the
  //   router module to load even if the tracking module isn't ready yet).
  void import('@/composables/useEventTracking').then(({ useEventTracking }) => {
    useEventTracking().track('navigation', { route: to.fullPath })
  })
})

export default router
