<script setup lang="ts">
import { useConfirm } from 'primevue/useconfirm'
import { useToast } from 'primevue/usetoast'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import Tag from 'primevue/tag'
import Drawer from 'primevue/drawer'
import type { Rental } from '@/types'
import { getRentals, returnRental } from '@/api/rentals'
import { usePagination } from '@/composables/usePagination'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { useDrawer } from '@/composables/useDrawer'
import RentalForm from './RentalForm.vue'

const toast = useToast()
const confirm = useConfirm()
const { handleError } = useErrorHandler()

const { items: rentals, totalRecords, first, loading, rows, search, load, onPage, onSearch } =
  usePagination<Rental>(getRentals, 'Failed to load rentals')

const { visible: drawerVisible, key: drawerKey, openCreate, onSaved } =
  useDrawer(load)

function confirmReturn(rental: Rental) {
  confirm.require({
    message: `Are you sure you want to return book "${rental.book.title}"?`,
    header: 'Confirm return',
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: 'Yes',
    rejectLabel: 'No',
    accept: async () => {
      try {
        await returnRental(rental.id)
        toast.add({ severity: 'success', summary: 'Success', detail: 'Book returned', life: 3000 })
        load()
      } catch (err) {
        handleError(err, 'Failed to return book')
      }
    },
  })
}
</script>

<template>
  <div class="page-header">
    <h1>Rentals</h1>
    <InputText v-model="search" placeholder="Search..." @input="onSearch" class="page-header-search" />
    <div class="page-header-actions">
      <Button label="New rental" icon="pi pi-plus" @click="openCreate" />
    </div>
  </div>
  <DataTable
    :value="rentals"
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
        <i class="pi pi-calendar empty-state-icon" />
        <p>No rentals found</p>
        <Button label="Create first rental" icon="pi pi-plus" @click="openCreate" />
      </div>
    </template>
    <Column header="Book">
      <template #body="{ data }">
        <span :class="{ 'deleted-entity': data.book.deletedAt }">{{ data.book.title }}</span>
        <Tag v-if="data.book.deletedAt" value="deleted" severity="danger" class="deleted-tag" />
      </template>
    </Column>
    <Column header="Reader">
      <template #body="{ data }">
        <span :class="{ 'deleted-entity': data.reader.deletedAt }">{{ data.reader.name }} {{ data.reader.surname }}</span>
        <Tag v-if="data.reader.deletedAt" value="deleted" severity="danger" class="deleted-tag" />
      </template>
    </Column>
    <Column field="rentalDate" header="Rental date" />
    <Column header="Status">
      <template #body="{ data }">
        <Tag v-if="data.returnDate" :value="'Returned ' + data.returnDate" severity="success" />
        <Tag v-else value="Rented" severity="warn" />
      </template>
    </Column>
    <Column header="Actions" headerStyle="width: 8rem">
      <template #body="{ data }">
        <Button
          v-if="!data.returnDate"
          icon="pi pi-replay"
          severity="success"
          text
          rounded
          v-tooltip="'Return'"
          @click="confirmReturn(data)"
        />
      </template>
    </Column>
  </DataTable>

  <Drawer v-model:visible="drawerVisible" position="right" header="New rental">
    <RentalForm :key="drawerKey" @saved="onSaved" @cancel="drawerVisible = false" />
  </Drawer>
</template>
