<!-- Lucian UX/UI Prompt #042 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#042 -->
<template>
  <div class="ux u042-bar-card">
    <ol class="u042-steps" aria-label="手册模块填报步骤">
      <li class="u042-line" :style="{ '--p': progressRatio.toFixed(3) }" aria-hidden="true">
        <i></i>
      </li>
      <li
        v-for="(step, idx) in steps"
        :key="step.idx"
        class="u042-st"
        :class="{
          cur: modelValue === step.idx,
          done: step.done && modelValue !== step.idx
        }"
        @click="selectStep(step.idx)"
      >
        <button
          class="u042-dot"
          type="button"
          :aria-current="modelValue === step.idx ? 'step' : undefined"
          :aria-label="`第 ${idx + 1} 步：${step.label}${step.done ? '（已达标）' : ''}`"
        >
          <span>{{ idx + 1 }}</span>
          <svg viewBox="0 0 16 16" aria-hidden="true">
            <path d="M3.5 8.4l3 3 6-6.4" />
          </svg>
        </button>
        <div class="u042-meta">
          <small>{{ step.label }}</small>
          <em class="u042-weight">{{ step.weight }}</em>
        </div>
      </li>
    </ol>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

export interface WizardStepMeta {
  idx: number
  label: string
  weight: string
  done: boolean
}

const props = defineProps<{
  modelValue: number
  steps: WizardStepMeta[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', nextStep: number): void
  (e: 'change', nextStep: number, direction: 1 | -1): void
}>()

const progressRatio = computed(() => {
  const total = Math.max(1, props.steps.length - 1)
  const activePos = Math.max(0, props.steps.findIndex((s) => s.idx === props.modelValue))
  return Math.min(1, Math.max(0, activePos / total))
})

function selectStep(nextStep: number) {
  if (nextStep === props.modelValue) return
  const dir: 1 | -1 = nextStep > props.modelValue ? 1 : -1
  emit('update:modelValue', nextStep)
  emit('change', nextStep, dir)
}
</script>

<style>
.u042-bar-card {
  position: relative;
  padding: 18px 24px 16px;
  border-radius: 16px;
  background: var(--bg-surface);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  border: 1px solid var(--border-outer);
  box-shadow: var(--glass-shadow);
}

.u042-bar-card .u042-steps {
  position: relative;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin: 0;
  padding: 0;
  list-style: none;
}

.u042-bar-card .u042-line {
  position: absolute;
  left: 12.5%;
  right: 12.5%;
  top: 17px;
  height: 3px;
  border-radius: 2px;
  background: var(--ux-surface-3);
  pointer-events: none;
}

.u042-bar-card .u042-line i {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: var(--ux-grad);
  transform-origin: 0 50%;
  transform: scaleX(var(--p, 0));
  transition: transform 0.6s var(--ux-ease);
}

.u042-bar-card .u042-st {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.u042-bar-card .u042-dot {
  position: relative;
  width: 36px;
  height: 36px;
  border: 0;
  padding: 0;
  border-radius: 50%;
  background: var(--ux-surface);
  box-shadow: inset 0 0 0 2px var(--ux-line-2);
  font-size: 13.5px;
  font-weight: 780;
  color: var(--ux-ink-3);
  display: grid;
  place-items: center;
  transition:
    box-shadow 0.35s,
    background-color 0.35s,
    color 0.35s,
    transform 0.45s var(--ux-spring);
}

.u042-bar-card .u042-st:hover .u042-dot {
  transform: translateY(-1px);
}

.u042-bar-card .u042-dot svg {
  position: absolute;
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.8;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0;
}

.u042-bar-card .u042-dot path {
  stroke-dasharray: 16;
  stroke-dashoffset: 16;
  transition: stroke-dashoffset 0.35s var(--ux-ease) 0.1s;
}

.u042-bar-card .u042-st.cur .u042-dot {
  box-shadow:
    inset 0 0 0 2px var(--ux-accent),
    0 0 0 6px var(--ux-accent-soft);
  color: var(--ux-accent);
  transform: scale(1.08);
}

.u042-bar-card .u042-st.done .u042-dot {
  background: var(--ux-mint);
  box-shadow: 0 4px 12px -2px rgba(16, 185, 129, 0.45);
  color: #ffffff;
}

.u042-bar-card .u042-st.done .u042-dot span {
  opacity: 0;
}

.u042-bar-card .u042-st.done .u042-dot svg {
  opacity: 1;
}

.u042-bar-card .u042-st.done .u042-dot path {
  stroke-dashoffset: 0;
}

.u042-bar-card .u042-meta {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
  justify-content: center;
}

.u042-bar-card .u042-st small {
  font-size: 13px;
  font-weight: 700;
  color: var(--ux-ink-3);
  white-space: nowrap;
  transition: color 0.3s;
}

.u042-bar-card .u042-st.cur small,
.u042-bar-card .u042-st.done small {
  color: var(--ux-ink);
}

.u042-bar-card .u042-weight {
  font-style: normal;
  font-size: 11px;
  font-weight: 600;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--ux-surface-2);
  color: var(--ux-ink-3);
}

.u042-bar-card .u042-st.cur .u042-weight {
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
}

@media (max-width: 720px) {
  .u042-bar-card {
    padding: 14px 10px 12px;
  }
  .u042-bar-card .u042-st small {
    font-size: 11.5px;
  }
  .u042-bar-card .u042-weight {
    display: none;
  }
}
</style>
