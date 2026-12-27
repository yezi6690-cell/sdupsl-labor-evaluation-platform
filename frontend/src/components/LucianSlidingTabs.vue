<!-- Lucian UX/UI Prompt #416 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#416 -->
<template>
  <div class="ux u416-bar-host">
    <div
      ref="tablistRef"
      class="u416-tl"
      role="tablist"
      :aria-label="ariaLabel || '视图切换'"
      @keydown="onKeydown"
    >
      <span ref="thumbRef" class="u416-th" aria-hidden="true"></span>
      <button
        v-for="(item, idx) in items"
        :key="String(item.value)"
        :ref="(el) => setTabRef(el as HTMLButtonElement | null, idx)"
        class="u416-tab"
        type="button"
        role="tab"
        :aria-selected="modelValue === item.value"
        :tabindex="modelValue === item.value ? 0 : -1"
        @click="selectIndex(idx, false)"
      >
        <span>{{ item.label }}</span>
        <em v-if="item.badge !== undefined && item.badge !== null" class="u416-badge">
          {{ item.badge }}
        </em>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

export interface LucianTabOption<T = string> {
  value: T
  label: string
  badge?: string | number
}

const props = defineProps<{
  modelValue: string | number
  items: LucianTabOption<string | number>[]
  ariaLabel?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string | number): void
  (e: 'change', value: string | number, direction: 1 | -1): void
}>()

const tablistRef = ref<HTMLDivElement | null>(null)
const thumbRef = ref<HTMLSpanElement | null>(null)
const tabEls = ref<Array<HTMLButtonElement | null>>([])
let resizeObs: ResizeObserver | null = null

function setTabRef(el: HTMLButtonElement | null, idx: number) {
  tabEls.value[idx] = el
}

function currentIndex(): number {
  const idx = props.items.findIndex((i) => i.value === props.modelValue)
  return idx >= 0 ? idx : 0
}

function syncThumb(idx: number, dir: 1 | -1, instant = false) {
  const tl = tablistRef.value
  const th = thumbRef.value
  const tab = tabEls.value[idx]
  if (!tl || !th || !tab) return

  if (instant) th.style.transition = 'none'
  const totalW = tl.clientWidth
  th.style.setProperty('--tl', dir > 0 ? '.62s' : '.38s')
  th.style.setProperty('--tr', dir > 0 ? '.38s' : '.62s')
  th.style.setProperty('--l', `${tab.offsetLeft}px`)
  th.style.setProperty('--r', `${Math.max(4, totalW - tab.offsetLeft - tab.offsetWidth)}px`)
  if (instant) {
    void th.offsetWidth
    th.style.transition = ''
  }
}

function selectIndex(nextIdx: number, focusTab: boolean) {
  const prevIdx = currentIndex()
  const item = props.items[nextIdx]
  if (!item) return
  if (nextIdx === prevIdx) {
    if (focusTab) tabEls.value[nextIdx]?.focus({ preventScroll: true })
    return
  }
  const dir: 1 | -1 = nextIdx > prevIdx ? 1 : -1
  syncThumb(nextIdx, dir, false)
  emit('update:modelValue', item.value)
  emit('change', item.value, dir)
  if (focusTab) {
    nextTick(() => tabEls.value[nextIdx]?.focus({ preventScroll: true }))
  }
}

function onKeydown(ev: KeyboardEvent) {
  const n = props.items.length
  if (!n) return
  const cur = currentIndex()
  const to =
    ev.key === 'ArrowRight'
      ? cur + 1
      : ev.key === 'ArrowLeft'
        ? cur - 1
        : ev.key === 'Home'
          ? 0
          : ev.key === 'End'
            ? n - 1
            : null
  if (to === null) return
  ev.preventDefault()
  selectIndex(((to % n) + n) % n, true)
}

watch(
  () => [props.modelValue, props.items.length],
  ([newVal], [oldVal]) => {
    const newIdx = props.items.findIndex((i) => i.value === newVal)
    const oldIdx = props.items.findIndex((i) => i.value === oldVal)
    const dir: 1 | -1 = newIdx >= oldIdx ? 1 : -1
    nextTick(() => syncThumb(newIdx >= 0 ? newIdx : 0, dir, oldVal === undefined))
  }
)

onMounted(() => {
  nextTick(() => syncThumb(currentIndex(), 1, true))
  if (typeof ResizeObserver !== 'undefined' && tablistRef.value) {
    resizeObs = new ResizeObserver(() => {
      syncThumb(currentIndex(), 1, true)
    })
    resizeObs.observe(tablistRef.value)
  }
})

onBeforeUnmount(() => {
  resizeObs?.disconnect()
})
</script>

<style>
.u416-bar-host {
  display: inline-flex;
  max-width: 100%;
}

.u416-bar-host .u416-tl {
  position: relative;
  display: inline-flex;
  flex-wrap: nowrap;
  padding: 4px;
  border-radius: 14px;
  background: var(--ux-surface-2);
  box-shadow: inset 0 0 0 1px var(--ux-line);
  overflow-x: auto;
  scrollbar-width: none;
  max-width: 100%;
}

.u416-bar-host .u416-tl::-webkit-scrollbar {
  display: none;
}

.u416-bar-host .u416-th {
  position: absolute;
  top: 4px;
  bottom: 4px;
  left: var(--l, 4px);
  right: var(--r, 4px);
  border-radius: 10px;
  background: var(--ux-surface);
  box-shadow:
    0 0 0 1px var(--ux-line-2),
    0 2px 5px var(--ux-shadow),
    0 8px 18px -8px var(--border-glow);
  transition:
    left var(--tl, 0.5s) cubic-bezier(0.3, 1.25, 0.45, 1),
    right var(--tr, 0.5s) cubic-bezier(0.3, 1.25, 0.45, 1);
  pointer-events: none;
}

.u416-bar-host .u416-tab {
  position: relative;
  z-index: 1;
  height: 35px;
  padding: 0 16px;
  border: 0;
  border-radius: 10px;
  background: none;
  font-size: 13px;
  font-weight: 650;
  color: var(--ux-ink-3);
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
  transition: color 0.24s ease;
}

.u416-bar-host .u416-tab:hover {
  color: var(--ux-ink-2);
}

.u416-bar-host .u416-tab[aria-selected='true'] {
  color: var(--ux-accent);
  font-weight: 700;
}

.u416-bar-host .u416-badge {
  font-style: normal;
  font-size: 11px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  font-variant-numeric: tabular-nums;
}

@media (prefers-reduced-motion: reduce) {
  .u416-bar-host .u416-th {
    transition: none !important;
  }
}
</style>
