<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Select from 'primevue/select'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Tag from 'primevue/tag'
import { useToast } from 'primevue/usetoast'
import type { Role, User } from '@/types'
import { listUsers, updateUserRole } from '@/api/users'
import { usePagination } from '@/composables/usePagination'
import { useAuth } from '@/composables/useAuth'
import { useErrorHandler } from '@/composables/useErrorHandler'

const { user: currentUser } = useAuth()
const { handleError } = useErrorHandler()
const toast = useToast()

const { items: users, totalRecords, first, loading, rows, search, load, onPage, onSearch } =
  usePagination<User>(listUsers, 'Failed to load users')

const savingId = ref<string | null>(null)
const draftRoles = reactive<Record<string, Role>>({})

const roleOptions: { label: string; value: Role }[] = [
  { label: 'Basic', value: 'BASIC' },
  { label: 'Employee', value: 'EMPLOYEE' },
  { label: 'Admin', value: 'ADMIN' },
]

// Reset draft roles whenever the visible page or search results change.
// Drops any unsaved Select edits when paginating away — saving is explicit.
watch(users, (newUsers) => {
  for (const k of Object.keys(draftRoles)) delete draftRoles[k]
  for (const u of newUsers) draftRoles[u.id] = u.role
})

function isSelf(u: User) {
  return currentUser.value?.id === u.id
}

function isDirty(u: User) {
  return draftRoles[u.id] !== undefined && draftRoles[u.id] !== u.role
}

async function save(u: User) {
  const newRole = draftRoles[u.id]
  if (!newRole || newRole === u.role) return
  savingId.value = u.id
  try {
    const { data } = await updateUserRole(u.id, newRole)
    const idx = users.value.findIndex((x) => x.id === u.id)
    if (idx !== -1) users.value[idx] = data
    draftRoles[u.id] = data.role
    toast.add({
      severity: 'success',
      summary: 'Role updated',
      detail: `${data.email} is now ${data.role}`,
      life: 3000,
    })
  } catch (err) {
    handleError(err, 'Failed to update role')
  } finally {
    savingId.value = null
  }
}

function roleSeverity(role: Role): 'success' | 'info' | 'warn' {
  if (role === 'ADMIN') return 'success'
  if (role === 'EMPLOYEE') return 'info'
  return 'warn'
}

function formatDate(value?: string) {
  if (!value) return '-'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return d.toLocaleString()
}
</script>

<template>
  <div class="page-header">
    <h1>Users</h1>
    <InputText v-model="search" placeholder="Search..." @input="onSearch" class="page-header-search" />
    <div class="page-header-actions">
      <Button label="Refresh" icon="pi pi-refresh" severity="secondary" @click="load" />
    </div>
  </div>
  <DataTable
    :value="users"
    :lazy="true"
    :paginator="true"
    :first="first"
    :rows="rows"
    :totalRecords="totalRecords"
    :loading="loading"
    @page="onPage"
    :rowsPerPageOptions="[5, 10, 20]"
    stripedRows
  >
    <template #empty>
      <div class="empty-state" v-if="!loading">
        <i class="pi pi-users empty-state-icon" />
        <p>No users yet</p>
      </div>
    </template>
    <Column field="email" header="Email" />
    <Column field="name" header="Name" />
    <Column header="Current role" headerStyle="width: 9rem">
      <template #body="{ data }">
        <Tag :value="data.role" :severity="roleSeverity(data.role)" />
      </template>
    </Column>
    <Column header="Role" headerStyle="width: 12rem">
      <template #body="{ data }">
        <Select
          v-model="draftRoles[data.id]"
          :options="roleOptions"
          optionLabel="label"
          optionValue="value"
          :disabled="isSelf(data)"
        />
      </template>
    </Column>
    <Column header="Joined" headerStyle="width: 12rem">
      <template #body="{ data }">
        {{ formatDate(data.createdAt) }}
      </template>
    </Column>
    <Column header="Actions" headerStyle="width: 9rem">
      <template #body="{ data }">
        <Button
          label="Save"
          icon="pi pi-check"
          size="small"
          :loading="savingId === data.id"
          :disabled="isSelf(data) || !isDirty(data)"
          @click="save(data)"
        />
      </template>
    </Column>
  </DataTable>
</template>
