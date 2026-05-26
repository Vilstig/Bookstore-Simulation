<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Drawer from 'primevue/drawer'
import Tag from 'primevue/tag'
import type { Book } from '@/types'
import { getBooks, deleteBook } from '@/api/books'
import { usePagination } from '@/composables/usePagination'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { useDrawer } from '@/composables/useDrawer'
import { useAuth } from '@/composables/useAuth'
import BookForm from './BookForm.vue'

const router = useRouter()
const toast = useToast()
const confirm = useConfirm()
const { handleError } = useErrorHandler()
const { hasRole } = useAuth()
const canWrite = () => hasRole('EMPLOYEE', 'ADMIN')

const { items: books, totalRecords, first, loading, rows, search, load, onPage, onSearch } =
  usePagination<Book>(getBooks, 'Failed to load books')

const { visible: drawerVisible, editId, key: drawerKey, openCreate, openEdit, onSaved } =
  useDrawer(load)

function confirmDelete(book: Book) {
  confirm.require({
    message: `Are you sure you want to delete book "${book.title}"?`,
    header: 'Confirm deletion',
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: 'Yes',
    rejectLabel: 'No',
    accept: async () => {
      try {
        await deleteBook(book.id)
        toast.add({ severity: 'success', summary: 'Success', detail: 'Book deleted', life: 3000 })
        load()
      } catch (err) {
        handleError(err, 'Failed to delete book')
      }
    },
  })
}
</script>

<template>
  <div class="page-header">
    <h1>Books</h1>
    <InputText v-model="search" placeholder="Search..." @input="onSearch" class="page-header-search" />
    <div class="page-header-actions" v-if="canWrite()">
      <Button label="Add book" icon="pi pi-plus" @click="openCreate" />
    </div>
  </div>
  <DataTable
    :value="books"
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
        <i class="pi pi-book empty-state-icon" />
        <p>No books found</p>
        <Button v-if="canWrite()" label="Add first book" icon="pi pi-plus" @click="openCreate" />
      </div>
    </template>
    <Column field="title" header="Title" />
    <Column header="Author">
      <template #body="{ data }">
        <span :class="{ 'deleted-entity': data.author.deletedAt }">{{ data.author.name }} {{ data.author.surname }}</span>
        <Tag v-if="data.author.deletedAt" value="deleted" severity="danger" class="deleted-tag" />
      </template>
    </Column>
    <Column field="pages" header="Pages" headerStyle="width: 8rem" />
    <Column header="Actions" headerStyle="width: 16rem">
      <template #body="{ data }">
        <Button v-if="hasRole('EMPLOYEE','ADMIN')" icon="pi pi-calendar" severity="secondary" text rounded v-tooltip="'Show rentals'" @click="router.push({ name: 'rentals', query: { search: data.title } })" />
        <Button v-if="canWrite()" icon="pi pi-pencil" severity="info" text rounded @click="openEdit(data.id)" />
        <Button v-if="canWrite()" icon="pi pi-trash" severity="danger" text rounded @click="confirmDelete(data)" />
      </template>
    </Column>
  </DataTable>

  <Drawer v-model:visible="drawerVisible" position="right" :header="editId ? 'Edit book' : 'Add book'">
    <BookForm :key="drawerKey" :editId="editId" @saved="onSaved" @cancel="drawerVisible = false" />
  </Drawer>
</template>
