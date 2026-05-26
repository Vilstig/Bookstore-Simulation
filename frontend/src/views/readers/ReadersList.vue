<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Drawer from 'primevue/drawer'
import type { Reader } from '@/types'
import { getReaders, deleteReader } from '@/api/readers'
import { usePagination } from '@/composables/usePagination'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { useDrawer } from '@/composables/useDrawer'
import ReaderForm from './ReaderForm.vue'

const router = useRouter()
const toast = useToast()
const confirm = useConfirm()
const { handleError } = useErrorHandler()

const { items: readers, totalRecords, first, loading, rows, search, load, onPage, onSearch } =
  usePagination<Reader>(getReaders, 'Failed to load readers')

const { visible: drawerVisible, editId, key: drawerKey, openCreate, openEdit, onSaved } =
  useDrawer(load)

function confirmDelete(reader: Reader) {
  confirm.require({
    message: `Are you sure you want to delete reader ${reader.name} ${reader.surname}?`,
    header: 'Confirm deletion',
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: 'Yes',
    rejectLabel: 'No',
    accept: async () => {
      try {
        await deleteReader(reader.id)
        toast.add({ severity: 'success', summary: 'Success', detail: 'Reader deleted', life: 3000 })
        load()
      } catch (err) {
        handleError(err, 'Failed to delete reader')
      }
    },
  })
}
</script>

<template>
  <div class="page-header">
    <h1>Readers</h1>
    <InputText v-model="search" placeholder="Search..." @input="onSearch" class="page-header-search" />
    <div class="page-header-actions">
      <Button label="Add reader" icon="pi pi-plus" @click="openCreate" />
    </div>
  </div>
  <DataTable
    :value="readers"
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
        <i class="pi pi-id-card empty-state-icon" />
        <p>No readers found</p>
        <Button label="Add first reader" icon="pi pi-plus" @click="openCreate" />
      </div>
    </template>
    <Column field="name" header="First name" />
    <Column field="surname" header="Last name" />
    <Column header="Actions" headerStyle="width: 16rem">
      <template #body="{ data }">
        <Button icon="pi pi-calendar" severity="secondary" text rounded v-tooltip="'Show rentals'" @click="router.push({ name: 'rentals', query: { search: data.name + ' ' + data.surname } })" />
        <Button icon="pi pi-pencil" severity="info" text rounded @click="openEdit(data.id)" />
        <Button icon="pi pi-trash" severity="danger" text rounded @click="confirmDelete(data)" />
      </template>
    </Column>
  </DataTable>

  <Drawer v-model:visible="drawerVisible" position="right" :header="editId ? 'Edit reader' : 'Add reader'">
    <ReaderForm :key="drawerKey" :editId="editId" @saved="onSaved" @cancel="drawerVisible = false" />
  </Drawer>
</template>
