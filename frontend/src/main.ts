import 'chart.js/auto'
import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import Aura from '@primevue/themes/aura'
import ToastService from 'primevue/toastservice'
import ConfirmationService from 'primevue/confirmationservice'
import Tooltip from 'primevue/tooltip'
import vue3GoogleLogin from 'vue3-google-login'
import 'primeicons/primeicons.css'
import './assets/main.css'

import App from './App.vue'
import router from './router'
import { useAuth } from './composables/useAuth'
import { env } from './utils/env'

const app = createApp(App)

app.use(router)
app.use(PrimeVue, {
  theme: {
    preset: Aura,
    options: {
      darkModeSelector: '.dark',
    },
  },
})
app.use(ToastService)
app.use(ConfirmationService)
app.use(vue3GoogleLogin, {
  clientId: env('GOOGLE_OAUTH_CLIENT_ID'),
})
app.directive('tooltip', Tooltip)

// Restore the user session (if any) before mounting. We mount whether or not
// restore succeeds, so the app starts even when offline / token expired.
useAuth()
  .restore()
  .finally(() => {
    app.mount('#app')
  })
