<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useToast } from 'primevue/usetoast'
import InputText from 'primevue/inputtext'
import Button from 'primevue/button'
import { getAuthor, createAuthor, updateAuthor } from '@/api/authors'
import { useErrorHandler } from '@/composables/useErrorHandler'

const props = defineProps<{ editId?: string }>()
const emit = defineEmits<{ saved: []; cancel: [] }>()

const toast = useToast()
const { handleError } = useErrorHandler()

const isEdit = computed(() => !!props.editId)

const name = ref('')
const surname = ref('')
const loading = ref(false)

onMounted(async () => {
  if (isEdit.value) {
    try {
      const { data } = await getAuthor(props.editId!)
      name.value = data.name
      surname.value = data.surname
    } catch (err) {
      handleError(err, 'Failed to load author')
    }
  }
})

async function submit() {
  if (!name.value.trim() || !surname.value.trim()) {
    toast.add({ severity: 'warn', summary: 'Warning', detail: 'Please fill in all fields', life: 3000 })
    return
  }
  loading.value = true
  try {
    const payload = { name: name.value.trim(), surname: surname.value.trim() }
    if (isEdit.value) {
      await updateAuthor(props.editId!, payload)
      toast.add({ severity: 'success', summary: 'Success', detail: 'Author updated', life: 3000 })
    } else {
      await createAuthor(payload)
      toast.add({ severity: 'success', summary: 'Success', detail: 'Author added', life: 3000 })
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
      <label for="author-name">First name</label>
      <InputText id="author-name" v-model="name" fluid />
    </div>
    <div class="field">
      <label for="author-surname">Last name</label>
      <InputText id="author-surname" v-model="surname" fluid />
    </div>
    <div class="form-actions">
      <Button type="submit" :label="isEdit ? 'Save' : 'Add'" icon="pi pi-check" :loading="loading" />
      <Button label="Cancel" severity="secondary" icon="pi pi-times" @click="emit('cancel')" />
    </div>
  </form>
</template>
