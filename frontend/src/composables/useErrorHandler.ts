import { AxiosError } from 'axios'
import { useToast } from 'primevue/usetoast'

export function useErrorHandler() {
  const toast = useToast()

  function handleError(err: unknown, fallbackMessage: string) {
    const msg =
      err instanceof AxiosError
        ? (err.response?.data as { message?: string })?.message || fallbackMessage
        : fallbackMessage
    toast.add({ severity: 'error', summary: 'Error', detail: msg, life: 3000 })
  }

  return { handleError }
}
