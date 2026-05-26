<script setup lang="ts">
import { shallowRef, watch, type Component } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const layout = shallowRef<Component>()
const defaultLayout = 'MainLayout'

const layoutModules: Record<string, () => Promise<{ default: Component }>> = {
  MainLayout: () => import('./MainLayout.vue'),
  BlankLayout: () => import('./BlankLayout.vue'),
}

watch(
  () => route.meta.layout as string | undefined,
  async (metaLayout) => {
    const name = metaLayout || defaultLayout
    const loader = layoutModules[name] || layoutModules[defaultLayout]
    const mod = await loader()
    layout.value = mod.default
  },
  { immediate: true },
)
</script>

<template>
  <component :is="layout" v-if="layout">
    <slot />
  </component>
</template>
