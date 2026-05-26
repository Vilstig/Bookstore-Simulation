import { ref } from 'vue'

const dark = ref(false)

function apply() {
  document.documentElement.classList.toggle('dark', dark.value)
}

function init() {
  const stored = localStorage.getItem('theme')
  if (stored) {
    dark.value = stored === 'dark'
  } else {
    dark.value = window.matchMedia('(prefers-color-scheme: dark)').matches
  }
  apply()
}

function toggle() {
  dark.value = !dark.value
  localStorage.setItem('theme', dark.value ? 'dark' : 'light')
  apply()
}

init()

export function useTheme() {
  return { dark, toggle }
}
