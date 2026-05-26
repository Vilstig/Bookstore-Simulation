<script setup lang="ts">
import Card from 'primevue/card'

defineProps<{
  label: string
  value: string | number
  iconClass: string
  iconColor?: string
}>()
</script>

<template>
  <Card class="stat-card">
    <template #title>
      <i :class="iconClass" class="stat-card-icon" :style="iconColor ? { color: iconColor } : undefined" />
      <div class="stat-card-label">{{ label }}</div>
    </template>
    <template #content>
      <div class="stat-card-value">{{ value }}</div>
      <slot />
    </template>
  </Card>
</template>

<style scoped>
.stat-card {
  text-align: center;
  background: var(--p-content-hover-background);
}
.stat-card-icon {
  font-size: 1.75rem;
  margin-bottom: 0.25rem;
  display: block;
}
.stat-card-label {
  font-size: 0.95rem;
  color: var(--p-text-muted-color);
}
.stat-card-value {
  font-size: 2.25rem;
  font-weight: 700;
  margin-bottom: 0.5rem;
}
</style>
