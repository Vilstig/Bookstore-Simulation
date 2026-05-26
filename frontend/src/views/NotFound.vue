<script setup lang="ts">
import { useRouter } from 'vue-router'
import Button from 'primevue/button'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <h1>404</h1>
    <p>Page not found</p>
    <Button label="Back to home" @click="router.push({ name: 'home' })" />
  </div>
</template>

<style scoped>
.not-found {
  text-align: center;
}
</style>
