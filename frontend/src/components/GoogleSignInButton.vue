<script setup lang="ts">
import { ref, computed } from 'vue'
import { GoogleLogin } from 'vue3-google-login'
import { useToast } from 'primevue/usetoast'
import { useAuth } from '@/composables/useAuth'
import { useErrorHandler } from '@/composables/useErrorHandler'

const props = withDefaults(
  defineProps<{ size?: 'small' | 'medium' | 'large' }>(),
  { size: 'medium' },
)

const emit = defineEmits<{ 'signed-in': [] }>()

const { loginWithGoogleIdToken, loginInFlight: loading } = useAuth()
const { handleError } = useErrorHandler()
const toast = useToast()

// Google's iframe is sized exactly by `width` (px) + a fixed height per size.
// We mirror these on our visible button so the iframe overlay aligns perfectly.
const DIMENSIONS: Record<'small' | 'medium' | 'large', { w: number; h: number; font: string }> = {
  small: { w: 180, h: 32, font: '0.8125rem' },
  medium: { w: 220, h: 38, font: '0.875rem' },
  large: { w: 260, h: 44, font: '0.95rem' },
}

const dim = computed(() => DIMENSIONS[props.size])

const buttonConfig = computed(() => ({
  type: 'standard' as const,
  size: props.size,
  text: 'signin_with' as const,
  shape: 'pill' as const,
  logo_alignment: 'left' as const,
  width: dim.value.w,
  theme: 'outline' as const,
}))

const isHover = ref(false)

async function onCredential(response: { credential?: string }) {
  if (!response.credential) return
  // Loading flag is owned by useAuth and flipped around loginWithGoogleIdToken,
  // so every <GoogleSignInButton> instance on the page shows the spinner —
  // not just the one the user clicked.
  try {
    await loginWithGoogleIdToken(response.credential)
    toast.add({ severity: 'success', summary: 'Signed in', life: 2000 })
    emit('signed-in')
  } catch (err) {
    handleError(err, 'Failed to sign in with Google')
  }
}
</script>

<template>
  <div
    class="g-wrap"
    :style="{ width: dim.w + 'px', height: dim.h + 'px' }"
    :aria-busy="loading || undefined"
    @mouseenter="isHover = true"
    @mouseleave="isHover = false"
  >
    <button
      type="button"
      class="g-btn"
      :class="{ 'is-hover': isHover && !loading, 'is-loading': loading }"
      :style="{ fontSize: dim.font }"
      tabindex="-1"
      aria-hidden="true"
    >
      <i v-if="loading" class="pi pi-spinner pi-spin" />
      <i v-else class="pi pi-google" />
      <span>{{ loading ? 'Signing in…' : 'Sign in with Google' }}</span>
    </button>
    <div class="g-overlay" :class="{ 'is-locked': loading }">
      <GoogleLogin :callback="onCredential" :button-config="buttonConfig" />
    </div>
  </div>
</template>

<style scoped>
.g-wrap {
  position: relative;
  display: inline-block;
}
.g-btn {
  width: 100%;
  height: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  padding: 0 1rem;
  border: 1px solid var(--p-button-secondary-border-color);
  border-radius: 9999px;
  background: var(--p-button-secondary-background);
  color: var(--p-button-secondary-color);
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.15s, border-color 0.15s, color 0.15s;
}
.g-btn.is-hover {
  background: var(--p-button-secondary-hover-background);
  border-color: var(--p-button-secondary-hover-border-color);
  color: var(--p-button-secondary-hover-color);
}
.g-btn .pi-google,
.g-btn .pi-spinner {
  font-size: 1em;
}
.g-btn.is-loading {
  cursor: progress;
}
.g-overlay.is-locked {
  pointer-events: none;
}
.g-overlay {
  position: absolute;
  inset: 0;
  opacity: 0;
}
</style>
