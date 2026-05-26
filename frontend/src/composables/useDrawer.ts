import { ref } from 'vue'

export function useDrawer(reload: () => void) {
  const visible = ref(false)
  const editId = ref<string>()
  const key = ref(0)

  function openCreate() {
    editId.value = undefined
    key.value++
    visible.value = true
  }

  function openEdit(id: string) {
    editId.value = id
    key.value++
    visible.value = true
  }

  function onSaved() {
    visible.value = false
    reload()
  }

  return { visible, editId, key, openCreate, openEdit, onSaved }
}
