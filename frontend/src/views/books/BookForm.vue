<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useToast } from 'primevue/usetoast'
import InputText from 'primevue/inputtext'
import InputNumber from 'primevue/inputnumber'
import Button from 'primevue/button'
import LazySelect from '@/components/LazySelect.vue'
import type { Author } from '@/types'
import { getBook, createBook, updateBook } from '@/api/books'
import { getAuthors } from '@/api/authors'
import { useErrorHandler } from '@/composables/useErrorHandler'

const props = defineProps<{ editId?: string }>()
const emit = defineEmits<{ saved: []; cancel: [] }>()

const toast = useToast()
const { handleError } = useErrorHandler()

const isEdit = computed(() => !!props.editId)

const title = ref('')
const pages = ref<number | null>(null)
const authorId = ref<string | null>(null)
const initialAuthor = ref<Author>()
const loading = ref(false)

onMounted(async () => {
  if (isEdit.value) {
    try {
      const { data } = await getBook(props.editId!)
      title.value = data.title
      pages.value = data.pages
      authorId.value = data.author.id
      initialAuthor.value = data.author
    } catch (err) {
      handleError(err, 'Failed to load book')
    }
  }
})

function authorLabel(a: { name: string; surname: string }) {
  return `${a.name} ${a.surname}`
}

async function submit() {
  if (!title.value.trim() || !authorId.value || !pages.value || pages.value < 1) {
    toast.add({ severity: 'warn', summary: 'Warning', detail: 'Please fill in all fields correctly', life: 3000 })
    return
  }
  loading.value = true
  try {
    const payload = { title: title.value.trim(), authorId: authorId.value, pages: pages.value }
    if (isEdit.value) {
      await updateBook(props.editId!, payload)
      toast.add({ severity: 'success', summary: 'Success', detail: 'Book updated', life: 3000 })
    } else {
      await createBook(payload)
      toast.add({ severity: 'success', summary: 'Success', detail: 'Book added', life: 3000 })
    }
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
      <label for="book-title">Title</label>
      <InputText id="book-title" v-model="title" fluid />
    </div>
    <div class="field">
      <label for="book-author">Author</label>
      <LazySelect
        v-model="authorId"
        :fetcher="getAuthors"
        :labelFn="authorLabel"
        :initialItem="initialAuthor"
        placeholder="Select author"
      />
    </div>
    <div class="field">
      <label for="book-pages">Page count</label>
      <InputNumber id="book-pages" v-model="pages" :min="1" fluid />
    </div>
    <div class="form-actions">
      <Button type="submit" :label="isEdit ? 'Save' : 'Add'" icon="pi pi-check" :loading="loading" />
      <Button label="Cancel" severity="secondary" icon="pi pi-times" @click="emit('cancel')" />
    </div>
  </form>
</template>
