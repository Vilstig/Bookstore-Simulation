<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Drawer from 'primevue/drawer'
import type { Author } from '@/types'
import { getAuthors, deleteAuthor } from '@/api/authors'
import { usePagination } from '@/composables/usePagination'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { useDrawer } from '@/composables/useDrawer'
import { useAuth } from '@/composables/useAuth'
import AuthorForm from './AuthorForm.vue'

const router = useRouter()
const toast = useToast()
const confirm = useConfirm()
const { handleError } = useErrorHandler()
const { hasRole } = useAuth()
const canWrite = () => hasRole('EMPLOYEE', 'ADMIN')

const { items: authors, totalRecords, first, loading, rows, search, load, onPage, onSearch } =
  usePagination<Author>(getAuthors, 'Failed to load authors')

const { visible: drawerVisible, editId, key: drawerKey, openCreate, openEdit, onSaved } =
  useDrawer(load)

function confirmDelete(author: Author) {
  confirm.require({
    message: `Are you sure you want to delete author ${author.name} ${author.surname}?`,
    header: 'Confirm deletion',
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: 'Yes',
    rejectLabel: 'No',
    accept: async () => {
      try {
        await deleteAuthor(author.id)
        toast.add({ severity: 'success', summary: 'Success', detail: 'Author deleted', life: 3000 })
        load()
      } catch (err) {
        handleError(err, 'Failed to delete author')
      }
    },
  })
}
</script>

<template>
  <div class="page-header">
    <h1>Authors</h1>
    <InputText v-model="search" placeholder="Search..." @input="onSearch" class="page-header-search" />
    <div class="page-header-actions" v-if="canWrite()">
      <Button label="Add author" icon="pi pi-plus" @click="openCreate" />
    </div>
  </div>
  <DataTable
    :value="authors"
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
        <p>No authors found</p>
        <Button v-if="canWrite()" label="Add first author" icon="pi pi-plus" @click="openCreate" />
      </div>
    </template>
    <Column field="name" header="First name" />
    <Column field="surname" header="Last name" />
    <Column header="Actions" headerStyle="width: 16rem">
      <template #body="{ data }">
        <Button icon="pi pi-book" severity="secondary" text rounded v-tooltip="'Show books'" @click="router.push({ name: 'books', query: { search: data.name + ' ' + data.surname } })" />
        <Button v-if="canWrite()" icon="pi pi-pencil" severity="info" text rounded @click="openEdit(data.id)" />
        <Button v-if="canWrite()" icon="pi pi-trash" severity="danger" text rounded @click="confirmDelete(data)" />
      </template>
    </Column>
  </DataTable>

  <Drawer v-model:visible="drawerVisible" position="right" :header="editId ? 'Edit author' : 'Add author'">
    <AuthorForm :key="drawerKey" :editId="editId" @saved="onSaved" @cancel="drawerVisible = false" />
  </Drawer>
</template>
