<script setup lang="ts">
import { ref } from 'vue'
import { useToast } from 'primevue/usetoast'
import DatePicker from 'primevue/datepicker'
import Button from 'primevue/button'
import LazySelect from '@/components/LazySelect.vue'
import { getFreeBooks } from '@/api/books'
import { getReaders } from '@/api/readers'
import { createRental } from '@/api/rentals'
import { useErrorHandler } from '@/composables/useErrorHandler'
import { formatLocalDate } from '@/utils/date'

const emit = defineEmits<{ saved: []; cancel: [] }>()

const toast = useToast()
const { handleError } = useErrorHandler()

const selectedBookId = ref<string | null>(null)
const selectedReaderId = ref<string | null>(null)
const rentalDate = ref(new Date())
const loading = ref(false)

function bookLabel(b: { title: string; author: { name: string; surname: string } }) {
  return `${b.title} (${b.author.name} ${b.author.surname})`
}

function readerLabel(r: { name: string; surname: string }) {
  return `${r.name} ${r.surname}`
}

async function submit() {
  if (!selectedBookId.value || !selectedReaderId.value || !rentalDate.value) {
    toast.add({ severity: 'warn', summary: 'Warning', detail: 'Please fill in all fields', life: 3000 })
    return
  }
  loading.value = true
  try {
    await createRental({
      bookId: selectedBookId.value,
      readerId: selectedReaderId.value,
      rentalDate: formatLocalDate(rentalDate.value),
    })
    toast.add({ severity: 'success', summary: 'Success', detail: 'Rental created', life: 3000 })
    emit('saved')
  } catch (err) {
    handleError(err, 'Operation failed')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <form @submit.prevent="submit" class="entity-form">
    <div class="field">
      <label for="rental-book">Book</label>
      <LazySelect
        v-model="selectedBookId"
        :fetcher="getFreeBooks"
        :labelFn="bookLabel"
        placeholder="Select book"
      />
    </div>
    <div class="field">
      <label for="rental-reader">Reader</label>
      <LazySelect
        v-model="selectedReaderId"
        :fetcher="getReaders"
        :labelFn="readerLabel"
        placeholder="Select reader"
      />
    </div>
    <div class="field">
      <label for="rental-date">Rental date</label>
      <DatePicker id="rental-date" v-model="rentalDate" dateFormat="yy-mm-dd" fluid />
    </div>
    <div class="form-actions">
      <Button type="submit" label="Rent" icon="pi pi-check" :loading="loading" />
      <Button label="Cancel" severity="secondary" icon="pi pi-times" @click="emit('cancel')" />
    </div>
  </form>
</template>
