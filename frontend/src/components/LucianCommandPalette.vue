<!-- Lucian UX/UI Prompt #471 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#471 -->
<!-- Lucian UX/UI Prompt #046 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#046 -->
<!-- Lucian UX/UI Prompt #429 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#429 -->
<!-- Lucian UX/UI Prompt #027 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#027 -->
<template>
  <!-- #471 晶透胶囊快捷搜索栏 + 3D 物理双层键帽触发器 -->
  <div
    ref="triggerRootRef"
    class="ux u471-inline"
    :class="{ 'is-compact': compact }"
    @pointerenter="hovered = true"
    @pointerleave="onTriggerLeave"
  >
    <button
      ref="btnRef"
      type="button"
      class="u471-b"
      :class="{
        'is-compact': compact,
        'is-down': btnDown,
        'is-hit': btnHit,
        'is-pop': btnPop
      }"
      :aria-keyshortcuts="isMac ? 'Meta+K' : 'Control+K'"
      aria-label="打开全局快捷搜索与命令面板"
      @pointerdown="onBtnPointerDown"
      @pointerup="onBtnRelease"
      @pointerleave="onBtnRelease"
      @pointercancel="onBtnRelease"
      @click="onBtnClick"
    >
      <span class="u471-lens" aria-hidden="true">
        <svg class="u471-ic" viewBox="0 0 24 24">
          <circle cx="10.8" cy="10.8" r="6.3" />
          <path d="m15.6 15.6 4.4 4.4" />
        </svg>
      </span>

      <template v-if="!compact">
        <span class="u471-l">
          <span class="u471-l-full">搜索功能、主题或快捷指令...</span>
          <span class="u471-l-short">快捷搜索</span>
        </span>
        <span ref="keysWrapRef" class="u471-ks" aria-hidden="true">
          <kbd class="u471-k" :class="{ 'is-wide': !isMac, 'is-down': modDown }">
            <span class="u471-t">{{ isMac ? '⌘' : 'Ctrl' }}</span>
          </kbd>
          <kbd class="u471-k" :class="{ 'is-down': keyDown, 'is-ask': keyAsk }">
            <span class="u471-t">K</span>
          </kbd>
        </span>
      </template>
    </button>
  </div>

  <!-- #046 + #429 + #027 展开式磨砂雕塑搜索框与弹簧高亮全局命令面板 -->
  <teleport to="body">
    <transition name="u046-mask-fade">
      <div
        v-if="paletteOpen"
        class="ux u046-overlay"
        @mousedown.self="closePalette"
      >
        <div class="u046" :class="{ 'is-closed': paletteFolding }">
          <div class="u046-pal" role="dialog" aria-modal="true" aria-label="全局快捷搜索与页面导航">
            <!-- 顶部雕塑感内嵌搜索舱 (#429 .u429-f + #027 .u027-x) -->
            <div class="u046-head">
              <label class="u429-f" :class="{ 'has-query': queryText.length > 0 }">
                <span class="u429-lens" aria-hidden="true">
                  <svg viewBox="0 0 24 24">
                    <circle cx="11" cy="11" r="6.4" />
                    <path d="m15.8 15.8 4.4 4.4" />
                  </svg>
                </span>

                <input
                  ref="inputRef"
                  v-model="queryText"
                  class="u429-in"
                  type="text"
                  role="combobox"
                  :aria-expanded="!paletteFolding"
                  aria-autocomplete="list"
                  :aria-controls="`${uid}-listbox`"
                  :aria-activedescendant="activeOptionId"
                  autocomplete="off"
                  spellcheck="false"
                  placeholder="输入关键词搜索页面、6 大主题换肤或快捷操作..."
                  aria-label="搜索平台功能与命令"
                  @input="onQueryInput"
                  @keydown="onInputKeydown"
                />

                <span v-if="queryText.trim()" class="u429-cnt tabular-nums" aria-hidden="true">
                  {{ filteredCommands.length }} 项
                </span>

                <button
                  type="button"
                  class="u027-x"
                  :class="{ 'is-visible': queryText.length > 0 }"
                  :tabindex="queryText.length > 0 ? 0 : -1"
                  aria-label="清空搜索关键词"
                  title="清空输入"
                  @mousedown.prevent
                  @click.prevent="clearQuery"
                >
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M7.5 7.5l9 9M16.5 7.5l-9 9" />
                  </svg>
                </button>

                <span class="u429-sep" aria-hidden="true"></span>

                <button
                  type="button"
                  class="u429-kb"
                  title="关闭面板 (Esc)"
                  @mousedown.prevent
                  @click.prevent="closePalette"
                >
                  ESC
                </button>
              </label>

              <!-- 分类快筛胶囊栏 (#027 .u027-recent 交互延伸，支持点击或 Tab 键秒切) -->
              <div class="u046-scopes" role="tablist" aria-label="指令分类筛选">
                <div class="u046-scope-pills">
                  <button
                    v-for="sc in scopeTabs"
                    :key="sc.key"
                    type="button"
                    role="tab"
                    class="u046-chip"
                    :class="{ 'is-active': activeScope === sc.key }"
                    :aria-selected="activeScope === sc.key"
                    @mousedown.prevent
                    @click="selectScope(sc.key)"
                  >
                    <span>{{ sc.label }}</span>
                    <em class="tabular-nums">{{ sc.count }}</em>
                  </button>
                </div>
                <span class="u046-tab-hint" aria-hidden="true">
                  <kbd class="u046-kbd">Tab</kbd>切换分类
                </span>
              </div>
            </div>

            <!-- 结果列表区：零原生灰箭头悬浮胶囊滚动条 + #046 弹簧跟随滑块 -->
            <div ref="bodyRef" class="u046-body">
              <span
                ref="hlRef"
                class="u046-hl"
                :style="{ opacity: filteredCommands.length ? '1' : '0' }"
                aria-hidden="true"
              ></span>

              <ul
                :id="`${uid}-listbox`"
                ref="listRef"
                class="u046-list"
                role="listbox"
                aria-label="可用命令列表"
              >
                <template v-if="filteredCommands.length > 0">
                  <template v-for="entry in groupedRenderedRows" :key="entry.key">
                    <li v-if="entry.type === 'group'" class="u046-g" role="presentation">
                      <span>{{ entry.label }}</span>
                    </li>
                    <li
                      v-else
                      :id="`${uid}-${entry.flatIdx}`"
                      :ref="(el) => setOptionRef(el as HTMLLIElement | null, entry.flatIdx!)"
                      class="u046-op"
                      role="option"
                      :style="{ '--i': Math.min(entry.flatIdx ?? 0, 14) }"
                      :aria-selected="activeIndex === entry.flatIdx"
                      @pointermove="onOptionHover(entry.flatIdx!)"
                      @click="onOptionClick(entry.flatIdx!, $event)"
                    >
                      <span
                        class="u046-ic"
                        :class="{ plain: !entry.item!.swatch }"
                        :style="entry.item!.swatch ? { '--c': entry.item!.swatch } : undefined"
                        aria-hidden="true"
                      >
                        <el-icon v-if="entry.item!.elIcon" :size="16">
                          <component :is="entry.item!.elIcon" />
                        </el-icon>
                        <svg v-else viewBox="0 0 24 24" v-html="ICON_PATHS[entry.item!.iconKey]"></svg>
                      </span>

                      <span class="u046-title-wrap">
                        <span class="u046-main-line">
                          <span
                            class="u046-item-title"
                            v-html="highlightMatch(entry.item!.label, queryText)"
                          ></span>
                          <span v-if="entry.item!.active" class="u046-cur-tag">
                            {{ entry.item!.activeLabel || '当前' }}
                          </span>
                        </span>
                        <small
                          v-if="entry.item!.sub"
                          class="u046-sub"
                          v-html="highlightMatch(entry.item!.sub, queryText)"
                        ></small>
                      </span>

                      <span class="u046-right-meta" aria-hidden="true">
                        <kbd v-if="entry.item!.shortcut" class="u046-kbd">{{ entry.item!.shortcut }}</kbd>
                        <span class="u429-en">↵</span>
                      </span>
                    </li>
                  </template>
                </template>
                <li v-else class="u046-empty" role="presentation">
                  <div class="u046-empty-ic" aria-hidden="true">
                    <svg viewBox="0 0 24 24">
                      <circle cx="11" cy="11" r="6.5" />
                      <path d="m16 16 4.2 4.2M8.8 11h4.4" />
                    </svg>
                  </div>
                  <b>未找到“{{ queryText.trim() || currentScopeLabel }}”相关指令</b>
                  <span>请尝试输入菜单名（如：手册、活动、年度回顾）或主题名（如：黑金、天青）</span>
                  <button
                    v-if="queryText || activeScope !== 'all'"
                    type="button"
                    class="u046-reset-btn"
                    @mousedown.prevent
                    @click="resetFilters"
                  >
                    重置筛选条件
                  </button>
                </li>
              </ul>
            </div>

            <div class="u046-foot" aria-hidden="true">
              <span><kbd class="u046-kbd">↑</kbd><kbd class="u046-kbd">↓</kbd>移动选择</span>
              <span><kbd class="u046-kbd">↵</kbd>立即直达</span>
              <span><kbd class="u046-kbd">Esc</kbd>收起面板</span>
              <span class="u046-done" :class="{ show: Boolean(doneMessage) }">{{ doneMessage }}</span>
            </div>
          </div>
        </div>
      </div>
    </transition>
  </teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import type { AuraThemeSpec } from '@/config/themes'

export type CommandScopeCategory = 'nav' | 'theme' | 'util'

export interface CommandPaletteAction {
  id: string
  category?: CommandScopeCategory
  group: string
  label: string
  sub?: string
  keywords?: string
  iconKey: 'nav' | 'spark' | 'palette' | 'panel' | 'user' | 'logout'
  elIcon?: string
  swatch?: string
  shortcut?: string
  active?: boolean
  activeLabel?: string
  run: (origin?: { clientX: number; clientY: number }) => void
}

const props = withDefaults(
  defineProps<{
    commands: CommandPaletteAction[]
    themes?: AuraThemeSpec[]
    compact?: boolean
    enableGlobalShortcut?: boolean
  }>(),
  {
    compact: false,
    enableGlobalShortcut: true
  }
)

const ICON_PATHS: Record<CommandPaletteAction['iconKey'], string> = {
  nav: '<rect x="3.5" y="4" width="7" height="7" rx="2"/><rect x="13.5" y="4" width="7" height="7" rx="2"/><rect x="3.5" y="13" width="7" height="7" rx="2"/><rect x="13.5" y="13" width="7" height="7" rx="2"/>',
  spark: '<path d="M12 3l2.2 5.8L20 11l-5.8 2.2L12 19l-2.2-5.8L4 11l5.8-2.2z"/>',
  palette:
    '<circle cx="12" cy="12" r="8.5"/><circle cx="9" cy="10" r="1.2"/><circle cx="15" cy="10" r="1.2"/><circle cx="12" cy="15" r="1.2"/>',
  panel: '<rect x="3.5" y="4.5" width="17" height="15" rx="2.5"/><path d="M9 4.5v15"/>',
  user: '<circle cx="12" cy="8.5" r="3.5"/><path d="M5 19.5c1-3.4 3.6-5 7-5s6 1.6 7 5"/>',
  logout:
    '<path d="M15 16l4-4-4-4M19 12H9M12 19H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2h6"/>'
}

const uid = `u046-${Math.random().toString(36).slice(2, 7)}`
const plat =
  typeof navigator !== 'undefined'
    ? ((navigator as unknown as { userAgentData?: { platform?: string } }).userAgentData
        ?.platform ||
        navigator.platform ||
        navigator.userAgent ||
        '')
    : ''
const isMac = /mac|iphone|ipad|ipod/i.test(plat)

// #471 button refs & states
const triggerRootRef = ref<HTMLDivElement | null>(null)
const btnRef = ref<HTMLButtonElement | null>(null)
const keysWrapRef = ref<HTMLSpanElement | null>(null)
const hovered = ref(false)
const modHeld = ref(false)
const modDown = ref(false)
const keyDown = ref(false)
const keyAsk = ref(false)
const btnDown = ref(false)
const btnHit = ref(false)
const btnPop = ref(false)
let pressed = false
let modDownAt = 0
let keyDownAt = 0
const timers: Array<ReturnType<typeof setTimeout>> = []

// #046 + #429 palette refs & states
type ScopeKey = 'all' | CommandScopeCategory
const paletteOpen = ref(false)
const paletteFolding = ref(false)
const queryText = ref('')
const activeScope = ref<ScopeKey>('all')
const activeIndex = ref(0)
const doneMessage = ref('')
const inputRef = ref<HTMLInputElement | null>(null)
const bodyRef = ref<HTMLDivElement | null>(null)
const listRef = ref<HTMLUListElement | null>(null)
const hlRef = ref<HTMLSpanElement | null>(null)
const optionEls = ref<Array<HTMLLIElement | null>>([])

function inferCategory(cmd: CommandPaletteAction): CommandScopeCategory {
  if (cmd.category) return cmd.category
  if (cmd.id.startsWith('theme-')) return 'theme'
  if (cmd.id.startsWith('util-')) return 'util'
  return 'nav'
}

const queryMatchedCommands = computed(() => {
  const q = queryText.value.trim().toLowerCase()
  if (!q) return props.commands
  return props.commands.filter((c) => {
    const hay = `${c.label} ${c.sub || ''} ${c.group} ${c.keywords || ''}`.toLowerCase()
    return hay.includes(q)
  })
})

const scopeTabs = computed<Array<{ key: ScopeKey; label: string; count: number }>>(() => {
  const base = queryMatchedCommands.value
  return [
    { key: 'all', label: '全部', count: base.length },
    { key: 'nav', label: '页面直达', count: base.filter((c) => inferCategory(c) === 'nav').length },
    { key: 'theme', label: '主题换肤', count: base.filter((c) => inferCategory(c) === 'theme').length },
    { key: 'util', label: '快捷操作', count: base.filter((c) => inferCategory(c) === 'util').length }
  ]
})

const currentScopeLabel = computed(
  () => scopeTabs.value.find((s) => s.key === activeScope.value)?.label || '全部'
)

const filteredCommands = computed(() => {
  if (activeScope.value === 'all') return queryMatchedCommands.value
  return queryMatchedCommands.value.filter((c) => inferCategory(c) === activeScope.value)
})

function later(fn: () => void, ms: number) {
  const t = setTimeout(fn, ms)
  timers.push(t)
  return t
}

function isReducedMotion(): boolean {
  return (
    typeof window !== 'undefined' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )
}

function pressCap(which: 'mod' | 'key') {
  if (which === 'mod') {
    modDown.value = true
    modDownAt = performance.now()
  } else {
    keyDown.value = true
    keyDownAt = performance.now()
  }
}

function releaseCap(which: 'mod' | 'key') {
  const since = performance.now() - (which === 'mod' ? modDownAt : keyDownAt)
  const left = 150 - since
  if (left > 0) {
    later(() => {
      if (which === 'mod') modDown.value = false
      else keyDown.value = false
    }, left)
  } else {
    if (which === 'mod') modDown.value = false
    else keyDown.value = false
  }
}

function fireKeycapRippleAndOpen() {
  const b = btnRef.value
  const ks = keysWrapRef.value
  if (b && !isReducedMotion()) {
    const br = b.getBoundingClientRect()
    const cx = ks ? ks.getBoundingClientRect().left + ks.getBoundingClientRect().width / 2 - br.left : br.width / 2
    const cy = ks ? ks.getBoundingClientRect().top + ks.getBoundingClientRect().height / 2 - br.top : br.height / 2
    const rp = document.createElement('span')
    rp.className = 'u471-rp'
    rp.style.left = `${cx}px`
    rp.style.top = `${cy}px`
    b.appendChild(rp)
    later(() => rp.remove(), 800)
  }
  btnPop.value = false
  requestAnimationFrame(() => {
    btnHit.value = true
    btnPop.value = true
    later(() => {
      btnHit.value = false
    }, 420)
    later(() => {
      btnPop.value = false
    }, 600)
  })
  togglePalette()
}

function playChordAndToggle() {
  const rm = isReducedMotion()
  keyAsk.value = false
  const wasHeld = modDown.value
  if (!wasHeld) pressCap('mod')
  later(
    () => {
      pressCap('key')
      fireKeycapRippleAndOpen()
      later(
        () => {
          releaseCap('key')
          if (!modHeld.value) releaseCap('mod')
        },
        rm ? 120 : 170
      )
    },
    wasHeld || rm ? 0 : 65
  )
}

function onBtnPointerDown(ev: PointerEvent) {
  if (ev.button !== 0) return
  pressed = true
  btnDown.value = true
  pressCap('mod')
  later(() => {
    if (pressed) pressCap('key')
  }, isReducedMotion() ? 0 : 50)
}

function onBtnRelease() {
  if (!pressed) return
  pressed = false
  btnDown.value = false
  releaseCap('key')
  later(() => {
    if (!modHeld.value) releaseCap('mod')
  }, isReducedMotion() ? 0 : 40)
}

function onBtnClick(ev: MouseEvent) {
  if (ev.detail === 0) {
    playChordAndToggle()
  } else {
    fireKeycapRippleAndOpen()
  }
}

function onTriggerLeave() {
  hovered.value = false
  if (modHeld.value) {
    modHeld.value = false
    keyAsk.value = false
    releaseCap('mod')
  }
}

interface RenderedRow {
  key: string
  type: 'group' | 'option'
  label?: string
  item?: CommandPaletteAction
  flatIdx?: number
}

const groupedRenderedRows = computed<RenderedRow[]>(() => {
  const rows: RenderedRow[] = []
  let currentGroup = ''
  let idx = 0
  for (const cmd of filteredCommands.value) {
    if (cmd.group !== currentGroup) {
      currentGroup = cmd.group
      rows.push({ key: `g-${currentGroup}`, type: 'group', label: currentGroup })
    }
    rows.push({ key: cmd.id, type: 'option', item: cmd, flatIdx: idx })
    idx++
  }
  return rows
})

const activeOptionId = computed(() =>
  filteredCommands.value.length > 0 ? `${uid}-${activeIndex.value}` : undefined
)

function setOptionRef(el: HTMLLIElement | null, idx: number) {
  optionEls.value[idx] = el
}

function escapeHtml(s: string): string {
  return s.replace(
    /[&<>"]/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c] || c)
  )
}

function highlightMatch(name: string, rawQuery: string): string {
  const q = rawQuery.trim().toLowerCase()
  if (!q) return escapeHtml(name)
  const idx = name.toLowerCase().indexOf(q)
  if (idx < 0) return escapeHtml(name)
  return (
    escapeHtml(name.slice(0, idx)) +
    '<mark>' +
    escapeHtml(name.slice(idx, idx + q.length)) +
    '</mark>' +
    escapeHtml(name.slice(idx + q.length))
  )
}

function syncHighlightBar(instant = false) {
  const hl = hlRef.value
  const body = bodyRef.value
  const list = listRef.value
  const targetEl = optionEls.value[activeIndex.value]
  if (!hl || !body || !targetEl || !filteredCommands.value.length) return

  if (instant) hl.style.transition = 'none'
  const listOffset = list ? list.offsetTop : 6
  const top = targetEl.offsetTop + listOffset
  hl.style.setProperty('--y', `${top}px`)
  hl.style.height = `${targetEl.offsetHeight}px`
  if (instant) {
    void hl.offsetWidth
    hl.style.transition = ''
  }

  if (top + targetEl.offsetHeight > body.scrollTop + body.clientHeight - 6) {
    body.scrollTo({
      top: top + targetEl.offsetHeight - body.clientHeight + 10,
      behavior: instant ? 'auto' : 'smooth'
    })
  } else if (top < body.scrollTop + 36) {
    body.scrollTo({
      top: activeIndex.value === 0 ? 0 : Math.max(0, top - 36),
      behavior: instant ? 'auto' : 'smooth'
    })
  }
}

function markOption(nextIdx: number, instant = false) {
  const total = filteredCommands.value.length
  if (!total) return
  activeIndex.value = ((nextIdx % total) + total) % total
  nextTick(() => syncHighlightBar(instant))
}

function openPalette() {
  queryText.value = ''
  activeScope.value = 'all'
  doneMessage.value = ''
  optionEls.value = []
  paletteOpen.value = true
  paletteFolding.value = true
  activeIndex.value = 0
  nextTick(() => {
    requestAnimationFrame(() => {
      paletteFolding.value = false
      inputRef.value?.focus({ preventScroll: true })
      syncHighlightBar(true)
    })
  })
}

function closePalette() {
  if (!paletteOpen.value) return
  paletteFolding.value = true
  later(() => {
    paletteOpen.value = false
    paletteFolding.value = false
    doneMessage.value = ''
  }, 220)
}

function togglePalette() {
  if (paletteOpen.value && !paletteFolding.value) {
    closePalette()
  } else {
    openPalette()
  }
}

function clearQuery() {
  queryText.value = ''
  optionEls.value = []
  markOption(0, true)
  inputRef.value?.focus({ preventScroll: true })
}

function resetFilters() {
  queryText.value = ''
  activeScope.value = 'all'
  optionEls.value = []
  markOption(0, true)
  inputRef.value?.focus({ preventScroll: true })
}

function selectScope(nextScope: ScopeKey) {
  if (activeScope.value === nextScope) return
  activeScope.value = nextScope
  optionEls.value = []
  activeIndex.value = 0
  nextTick(() => {
    if (bodyRef.value) bodyRef.value.scrollTop = 0
    syncHighlightBar(true)
    inputRef.value?.focus({ preventScroll: true })
  })
}

function cycleScope(step: 1 | -1) {
  const order: ScopeKey[] = ['all', 'nav', 'theme', 'util']
  const cur = order.indexOf(activeScope.value)
  const next = order[(cur + step + order.length) % order.length]
  selectScope(next)
}

function onQueryInput() {
  optionEls.value = []
  if (bodyRef.value) bodyRef.value.scrollTop = 0
  markOption(0, true)
}

function onOptionHover(idx: number) {
  if (activeIndex.value !== idx) {
    markOption(idx, false)
  }
}

function executeActive(clickOrigin?: { clientX: number; clientY: number }) {
  const cmd = filteredCommands.value[activeIndex.value]
  if (!cmd) return
  const el = optionEls.value[activeIndex.value]
  let origin = clickOrigin
  if (!origin && el) {
    const r = el.getBoundingClientRect()
    origin = { clientX: Math.round(r.left + 28), clientY: Math.round(r.top + r.height / 2) }
  }
  el?.animate?.([{ transform: 'scale(.978)' }, { transform: 'none' }], {
    duration: 220,
    easing: 'ease-out'
  })
  doneMessage.value = `已执行 · ${cmd.label}`
  later(() => {
    paletteOpen.value = false
    paletteFolding.value = false
    cmd.run(origin)
  }, 150)
}

function onOptionClick(idx: number, ev: MouseEvent) {
  activeIndex.value = idx
  syncHighlightBar(false)
  executeActive({ clientX: ev.clientX, clientY: ev.clientY })
}

function onInputKeydown(ev: KeyboardEvent) {
  if (ev.key === 'ArrowDown' || ev.key === 'ArrowUp') {
    ev.preventDefault()
    markOption(activeIndex.value + (ev.key === 'ArrowDown' ? 1 : -1))
  } else if (ev.key === 'Tab') {
    ev.preventDefault()
    cycleScope(ev.shiftKey ? -1 : 1)
  } else if (ev.key === 'Enter' && !ev.isComposing) {
    ev.preventDefault()
    executeActive()
  } else if (ev.key === 'Escape') {
    ev.preventDefault()
    ev.stopPropagation()
    if (queryText.value) {
      clearQuery()
    } else {
      closePalette()
    }
  }
}

function isModKey(e: KeyboardEvent) {
  return e.key === 'Meta' || e.key === 'Control' || e.key === 'OS'
}

function onWindowKeydown(e: KeyboardEvent) {
  if (!props.enableGlobalShortcut) return
  if (isModKey(e) && hovered.value && !e.repeat) {
    modHeld.value = true
    pressCap('mod')
    keyAsk.value = true
    return
  }
  if ((e.metaKey || e.ctrlKey) && (e.key === 'k' || e.key === 'K') && !e.altKey && !e.shiftKey) {
    e.preventDefault()
    if (!e.repeat) {
      playChordAndToggle()
    }
  }
}

function onWindowKeyup(e: KeyboardEvent) {
  if (!props.enableGlobalShortcut) return
  if (isModKey(e) && modHeld.value) {
    modHeld.value = false
    keyAsk.value = false
    releaseCap('mod')
  }
}

function onWindowBlur() {
  modHeld.value = false
  hovered.value = false
  keyAsk.value = false
  modDown.value = false
  keyDown.value = false
  btnDown.value = false
}

onMounted(() => {
  window.addEventListener('keydown', onWindowKeydown, true)
  window.addEventListener('keyup', onWindowKeyup, true)
  window.addEventListener('blur', onWindowBlur)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onWindowKeydown, true)
  window.removeEventListener('keyup', onWindowKeyup, true)
  window.removeEventListener('blur', onWindowBlur)
  timers.forEach((t) => clearTimeout(t))
})
</script>

<style>
/* ==================== #471 顶栏晶透胶囊快捷搜索栏 + 3D 物理键帽 ==================== */
.u471-inline {
  position: relative;
  display: inline-flex;
  align-items: center;
}

.u471-inline .u471-b {
  --u471-k: 1;
  position: relative;
  display: flex;
  align-items: center;
  gap: 9px;
  height: 36px;
  min-width: 232px;
  padding: 0 7px 0 8px;
  border: 0;
  border-radius: 999px;
  overflow: hidden;
  isolation: isolate;
  background: var(--ux-surface-2);
  color: var(--ux-ink-2);
  text-align: left;
  box-shadow:
    0 0 0 1px var(--ux-line),
    inset 0 1px 0 var(--ux-glass-line),
    0 2px 6px -2px var(--ux-shadow);
  transform: scale(var(--u471-k));
  transition:
    transform 0.5s cubic-bezier(0.34, 1.7, 0.5, 1),
    box-shadow 0.28s var(--ux-ease),
    background-color 0.25s var(--ux-ease),
    color 0.2s;
}

.u471-inline .u471-b.is-compact {
  min-width: 32px;
  width: 32px;
  height: 32px;
  padding: 0;
  justify-content: center;
}

.u471-inline .u471-b:focus-visible {
  outline: none !important;
  box-shadow:
    0 0 0 1.5px var(--ux-accent),
    0 0 0 4px var(--ux-accent-soft);
}

.u471-inline .u471-b:hover {
  background: var(--ux-surface);
  color: var(--ux-ink);
  box-shadow:
    0 0 0 1px var(--ux-accent),
    0 0 0 3px var(--ux-accent-soft),
    0 6px 16px -6px var(--border-glow);
}

.u471-inline .u471-b.is-down {
  --u471-k: 0.974;
  transition:
    transform 0.14s var(--ux-ease),
    box-shadow 0.28s var(--ux-ease),
    color 0.2s;
}

.u471-inline .u471-b.is-hit {
  box-shadow:
    0 0 0 1.5px var(--ux-accent),
    0 0 0 4px var(--ux-accent-soft);
}

.u471-inline .u471-b.is-pop {
  animation: u471-pop 0.55s cubic-bezier(0.34, 1.6, 0.5, 1);
}

@keyframes u471-pop {
  0% {
    transform: scale(0.974);
  }
  45% {
    transform: scale(1.022);
  }
  100% {
    transform: scale(1);
  }
}

.u471-inline .u471-lens {
  flex: none;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  transition:
    background-color 0.25s var(--ux-ease),
    color 0.25s var(--ux-ease),
    transform 0.45s cubic-bezier(0.34, 1.8, 0.5, 1);
}

.u471-inline .u471-b.is-compact .u471-lens {
  background: transparent;
}

.u471-inline .u471-b:hover .u471-lens {
  transform: scale(1.06);
}

.u471-inline .u471-ic {
  width: 13.5px;
  height: 13.5px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.2;
  stroke-linecap: round;
  transition: transform 0.5s cubic-bezier(0.34, 1.8, 0.5, 1);
}

.u471-inline .u471-b.is-hit .u471-ic {
  transform: rotate(-14deg) scale(1.12);
}

.u471-inline .u471-l {
  flex: 1;
  min-width: 0;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--ux-ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  padding-right: 4px;
  transition: color 0.2s var(--ux-ease);
}

.u471-inline .u471-b:hover .u471-l {
  color: var(--ux-ink-2);
}

.u471-inline .u471-l-short {
  display: none;
}

@media (max-width: 1260px) {
  .u471-inline .u471-b:not(.is-compact) {
    min-width: 152px;
  }
  .u471-inline .u471-l-full {
    display: none;
  }
  .u471-inline .u471-l-short {
    display: inline;
  }
}

@media (max-width: 1040px) {
  .u471-inline .u471-b:not(.is-compact) {
    min-width: 0;
  }
  .u471-inline .u471-l {
    display: none;
  }
}

.u471-inline .u471-ks {
  position: relative;
  z-index: 1;
  flex: none;
  display: flex;
  align-items: center;
  gap: 3px;
  padding-right: 2px;
}

.u471-inline .u471-k {
  position: relative;
  display: block;
  font-family: inherit;
  min-width: 21px;
  height: 22px;
}

.u471-inline .u471-k.is-wide {
  min-width: 30px;
}

.u471-inline .u471-k::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: 2.5px;
  bottom: 0;
  border-radius: 7px;
  background: var(--ux-surface-3);
  box-shadow:
    0 1.5px 2px -1px var(--ux-shadow),
    0 0 0 1px var(--ux-line);
  transition: box-shadow 0.2s var(--ux-ease);
}

.u471-inline .u471-t {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 19.5px;
  display: grid;
  place-items: center;
  padding: 0 5px;
  border-radius: 7px;
  background: var(--ux-surface);
  box-shadow:
    inset 0 0 0 1px var(--ux-line-2),
    inset 0 1px 0 rgba(255, 255, 255, 0.35);
  color: var(--ux-ink-2);
  font-size: 10.5px;
  font-weight: 700;
  line-height: 1;
  transform: translateY(0);
  transition:
    transform 0.42s cubic-bezier(0.3, 1.9, 0.5, 1),
    color 0.25s,
    box-shadow 0.25s;
}

.u471-inline .u471-k.is-wide .u471-t {
  font-size: 9.5px;
}

.u471-inline .u471-k.is-down .u471-t {
  transform: translateY(2.5px);
  color: var(--ux-accent);
  box-shadow: inset 0 0 0 1px var(--ux-accent);
  transition:
    transform 0.07s var(--ux-ease),
    color 0.1s,
    box-shadow 0.1s;
}

.u471-inline .u471-k.is-ask .u471-t {
  animation: u471-ask 1.1s ease-in-out infinite;
}

@keyframes u471-ask {
  50% {
    transform: translateY(1px);
    box-shadow:
      inset 0 0 0 1px var(--ux-accent),
      0 0 0 3px var(--ux-accent-soft);
  }
}

.u471-inline .u471-rp {
  position: absolute;
  z-index: 0;
  width: 18px;
  height: 18px;
  margin: -9px 0 0 -9px;
  border-radius: 50%;
  background: var(--ux-accent);
  opacity: 0;
  pointer-events: none;
  animation: u471-rp 0.75s cubic-bezier(0.2, 0.7, 0.3, 1) forwards;
}

@keyframes u471-rp {
  0% {
    opacity: 0.28;
    transform: scale(0.4);
  }
  100% {
    opacity: 0;
    transform: scale(24);
  }
}

/* ==================== #046 + #429 + #027 全局展开式搜索与命令面板 ==================== */
.u046-overlay {
  position: fixed;
  inset: 0;
  z-index: 4100;
  background: rgba(6, 10, 22, 0.46);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  display: flex;
  justify-content: center;
  padding: 10vh 14px 20px;
}

.u046-mask-fade-enter-active,
.u046-mask-fade-leave-active {
  transition: opacity 0.22s ease;
}

.u046-mask-fade-enter-from,
.u046-mask-fade-leave-to {
  opacity: 0;
}

.u046-overlay .u046 {
  position: relative;
  width: min(568px, 100%);
  height: min(516px, 78vh);
}

.u046-overlay .u046-pal {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  border-radius: 22px;
  background: var(--ux-surface);
  backdrop-filter: blur(30px) saturate(190%);
  -webkit-backdrop-filter: blur(30px) saturate(190%);
  box-shadow:
    0 0 0 1px var(--ux-line-2),
    inset 0 1px 0 var(--ux-glass-line),
    0 36px 80px -20px var(--ux-shadow-strong);
  clip-path: inset(0 0 0 0 round 22px);
  overflow: hidden;
  transition:
    clip-path 0.5s var(--ux-ease),
    box-shadow 0.45s;
}

.u046-overlay .u046-pal::before {
  content: '';
  position: absolute;
  top: 0;
  left: 12%;
  right: 12%;
  height: 1.5px;
  background: linear-gradient(
    90deg,
    transparent,
    var(--ux-accent),
    var(--ux-accent-2),
    transparent
  );
  opacity: 0.72;
  pointer-events: none;
  z-index: 3;
}

.u046-overlay .u046.is-closed .u046-pal {
  clip-path: inset(0 0 calc(100% - 76px) 0 round 22px);
  transition: clip-path 0.32s var(--ux-ease);
}

/* 顶部搜索头部区域 */
.u046-overlay .u046-head {
  flex: none;
  padding: 14px 14px 11px;
  border-bottom: 1px solid var(--ux-line);
  background: linear-gradient(180deg, var(--ux-glass) 0%, transparent 100%);
}

/* #429 雕塑感内嵌磨砂搜索胶囊框（彻底消除原生蓝色矩形焦点轮廓线） */
.u046-overlay .u429-f {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 48px;
  padding: 0 10px 0 10px;
  border-radius: 14px;
  background: var(--ux-surface-2);
  box-shadow:
    0 0 0 1px var(--ux-line-2),
    inset 0 1px 2px rgba(15, 23, 42, 0.04);
  cursor: text;
  transition:
    background-color 0.22s var(--ux-ease),
    box-shadow 0.22s var(--ux-ease);
}

.u046-overlay .u429-f:focus-within {
  background: var(--ux-surface);
  box-shadow:
    0 0 0 1.5px var(--ux-accent),
    0 0 0 4.5px var(--ux-accent-soft),
    0 10px 24px -14px var(--ux-shadow-strong);
}

.u046-overlay .u429-lens {
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  transition:
    transform 0.35s var(--ux-spring),
    background-color 0.2s var(--ux-ease),
    color 0.2s var(--ux-ease);
}

.u046-overlay .u429-f:focus-within .u429-lens {
  transform: scale(1.04);
}

.u046-overlay .u429-lens svg {
  width: 15.5px;
  height: 15.5px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.15;
  stroke-linecap: round;
}

.u046-overlay .u429-in {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0 2px;
  border: 0 !important;
  background: transparent !important;
  outline: none !important;
  box-shadow: none !important;
  font-size: 14.5px;
  font-weight: 560;
  letter-spacing: 0.01em;
  color: var(--ux-ink);
}

.u046-overlay .u429-in:focus,
.u046-overlay .u429-in:focus-visible {
  outline: none !important;
  box-shadow: none !important;
}

.u046-overlay .u429-in::placeholder {
  color: var(--ux-ink-3);
  font-weight: 450;
  opacity: 0.88;
}

.u046-overlay .u429-cnt {
  flex: none;
  height: 22px;
  padding: 0 8px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  font-size: 11px;
  font-weight: 700;
}

/* #027 弹簧旋转一键清空按钮 */
.u046-overlay .u027-x {
  flex: none;
  width: 24px;
  height: 24px;
  border: 0;
  padding: 0;
  border-radius: 50%;
  background: var(--ux-surface-3);
  color: var(--ux-ink-2);
  display: grid;
  place-items: center;
  opacity: 0;
  pointer-events: none;
  transform: scale(0.55) rotate(-90deg);
  transition:
    opacity 0.2s var(--ux-ease),
    transform 0.45s var(--ux-spring),
    background-color 0.18s,
    color 0.18s;
}

.u046-overlay .u027-x.is-visible {
  opacity: 1;
  pointer-events: auto;
  transform: none;
}

.u046-overlay .u027-x:hover {
  background: var(--ux-accent);
  color: var(--ux-accent-ink);
}

.u046-overlay .u027-x:focus-visible {
  outline: none !important;
  box-shadow: 0 0 0 2px var(--ux-accent);
}

.u046-overlay .u027-x svg {
  width: 12.5px;
  height: 12.5px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.2;
  stroke-linecap: round;
}

.u046-overlay .u429-sep {
  flex: none;
  width: 1px;
  height: 18px;
  background: var(--ux-line);
}

.u046-overlay .u429-kb {
  flex: none;
  height: 25px;
  padding: 0 8px;
  border: 0;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--ux-surface-2);
  box-shadow:
    inset 0 0 0 1px var(--ux-line-2),
    0 1px 0 var(--ux-line);
  font-family: inherit;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--ux-ink-3);
  transition:
    background-color 0.18s var(--ux-ease),
    color 0.18s var(--ux-ease),
    box-shadow 0.18s var(--ux-ease);
}

.u046-overlay .u429-kb:hover {
  background: var(--ux-surface);
  color: var(--ux-ink);
  box-shadow: inset 0 0 0 1px var(--ux-accent);
}

.u046-overlay .u429-kb:focus-visible {
  outline: none !important;
  box-shadow: 0 0 0 2px var(--ux-accent);
}

/* 分类快筛胶囊栏 */
.u046-overlay .u046-scopes {
  margin-top: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.u046-overlay .u046-scope-pills {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.u046-overlay .u046-chip {
  height: 26px;
  padding: 0 10px;
  border: 0;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: var(--ux-surface-2);
  box-shadow: inset 0 0 0 1px var(--ux-line);
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ux-ink-2);
  transition:
    background-color 0.2s var(--ux-ease),
    color 0.2s var(--ux-ease),
    box-shadow 0.2s var(--ux-ease),
    transform 0.2s var(--ux-spring);
}

.u046-overlay .u046-chip:hover:not(.is-active) {
  color: var(--ux-ink);
  box-shadow: inset 0 0 0 1px var(--ux-line-2);
}

.u046-overlay .u046-chip.is-active {
  background: var(--ux-accent);
  color: var(--ux-accent-ink);
  box-shadow: 0 4px 12px -3px var(--border-glow);
}

.u046-overlay .u046-chip:focus-visible {
  outline: none !important;
  box-shadow: 0 0 0 2px var(--ux-accent);
}

.u046-overlay .u046-chip em {
  font-style: normal;
  font-size: 10.5px;
  font-weight: 700;
  opacity: 0.78;
}

.u046-overlay .u046-tab-hint {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 600;
  color: var(--ux-ink-3);
}

@media (max-width: 540px) {
  .u046-overlay {
    padding: 6vh 10px 14px;
  }
  .u046-overlay .u046-tab-hint {
    display: none;
  }
  .u046-overlay .u429-sep {
    display: none;
  }
}

.u046-overlay .u046-kbd {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 21px;
  padding: 0 6px;
  border-radius: 6px;
  background: var(--ux-surface-2);
  box-shadow:
    inset 0 0 0 1px var(--ux-line),
    inset 0 -1px 0 var(--ux-line-2);
  font-size: 10.5px;
  font-weight: 700;
  color: var(--ux-ink-3);
  white-space: nowrap;
}

/* 列表容器：自定义极简无箭头悬浮细胶囊滚动条（避免 Chromium Windows 原生灰轨道与上下三角箭头） */
.u046-overlay .u046-body {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 6px 12px 10px;
}

.u046-overlay .u046-body::-webkit-scrollbar {
  width: 5px;
  height: 5px;
}

.u046-overlay .u046-body::-webkit-scrollbar-button {
  display: none;
  width: 0;
  height: 0;
}

.u046-overlay .u046-body::-webkit-scrollbar-track {
  background: transparent;
  margin: 8px 0;
}

.u046-overlay .u046-body::-webkit-scrollbar-thumb {
  background: rgba(148, 163, 184, 0.24);
  border-radius: 999px;
}

.u046-overlay .u046-body:hover::-webkit-scrollbar-thumb {
  background: rgba(148, 163, 184, 0.44);
}

@supports not selector(::-webkit-scrollbar) {
  .u046-overlay .u046-body {
    scrollbar-width: thin;
    scrollbar-color: rgba(148, 163, 184, 0.32) transparent;
  }
}

/* #046 弹簧跟随高亮选中胶囊底座 */
.u046-overlay .u046-hl {
  position: absolute;
  left: 12px;
  right: 12px;
  top: 0;
  height: 50px;
  border-radius: 13px;
  background: var(--ux-accent-soft);
  box-shadow:
    inset 3px 0 0 var(--ux-accent),
    inset 0 0 0 1px rgba(148, 163, 184, 0.14);
  transform: translateY(var(--y, 0));
  transition:
    transform 0.36s var(--ux-spring),
    height 0.2s var(--ux-ease),
    opacity 0.2s;
  pointer-events: none;
}

.u046-overlay .u046-list {
  position: relative;
  margin: 0;
  padding: 0;
  list-style: none;
}

.u046-overlay .u046-g {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 11px 10px 5px;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.06em;
  color: var(--ux-ink-3);
}

.u046-overlay .u046-op {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 50px;
  padding: 0 11px;
  border-radius: 13px;
  font-size: 13.8px;
  font-weight: 600;
  color: var(--ux-ink-2);
  cursor: pointer;
  animation: u046-in 0.38s var(--ux-spring) backwards;
  animation-delay: calc(var(--i, 0) * 18ms);
}

.u046-overlay .u046-op[aria-selected='true'] {
  color: var(--ux-ink);
}

.u046-overlay .u046-op mark {
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  font-weight: 800;
  padding: 0 2px;
  border-radius: 4px;
}

.u046-overlay .u046-ic {
  width: 32px;
  height: 32px;
  flex: none;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: var(--c, var(--ux-surface-2));
  color: #ffffff;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.28),
    0 2px 6px -2px rgba(0, 0, 0, 0.22);
  transition:
    transform 0.25s var(--ux-spring),
    background-color 0.2s var(--ux-ease),
    color 0.2s var(--ux-ease),
    box-shadow 0.2s var(--ux-ease);
}

.u046-overlay .u046-ic.plain {
  background: var(--ux-surface-2);
  color: var(--ux-ink-2);
  box-shadow: inset 0 0 0 1px var(--ux-line);
}

.u046-overlay .u046-op[aria-selected='true'] .u046-ic.plain {
  background: var(--ux-surface);
  color: var(--ux-accent);
  box-shadow:
    0 3px 10px -3px var(--ux-shadow),
    inset 0 0 0 1px var(--ux-line-2);
  transform: scale(1.04);
}

.u046-overlay .u046-op[aria-selected='true'] .u046-ic:not(.plain) {
  transform: scale(1.05);
}

.u046-overlay .u046-ic svg {
  width: 15.5px;
  height: 15.5px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.u046-overlay .u046-title-wrap {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 1.5px;
}

.u046-overlay .u046-main-line {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
}

.u046-overlay .u046-item-title {
  font-size: 13.8px;
  font-weight: 650;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.u046-overlay .u046-cur-tag {
  flex: none;
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--ux-surface);
  color: var(--ux-accent);
  box-shadow: inset 0 0 0 1px var(--ux-line-2);
  line-height: 1.4;
}

.u046-overlay .u046-sub {
  font-size: 11.5px;
  font-weight: 480;
  color: var(--ux-ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.25;
}

.u046-overlay .u046-right-meta {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

/* #429 选中项弹簧浮现回车键角标 (.u429-en) */
.u046-overlay .u429-en {
  width: 22px;
  height: 22px;
  border-radius: 7px;
  display: grid;
  place-items: center;
  background: var(--ux-surface);
  box-shadow:
    inset 0 0 0 1px var(--ux-line-2),
    0 1px 2px var(--ux-shadow);
  font-size: 11.5px;
  font-weight: 700;
  color: var(--ux-accent);
  opacity: 0;
  transform: scale(0.6);
  transition:
    opacity 0.15s,
    transform 0.35s cubic-bezier(0.34, 1.7, 0.5, 1);
}

.u046-overlay .u046-op[aria-selected='true'] .u429-en {
  opacity: 1;
  transform: none;
}

/* 空状态 */
.u046-overlay .u046-empty {
  padding: 42px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  text-align: center;
  font-size: 12.5px;
  color: var(--ux-ink-3);
}

.u046-overlay .u046-empty-ic {
  width: 42px;
  height: 42px;
  margin-bottom: 4px;
  border-radius: 13px;
  display: grid;
  place-items: center;
  background: var(--ux-surface-2);
  color: var(--ux-ink-3);
  box-shadow: inset 0 0 0 1px var(--ux-line);
}

.u046-overlay .u046-empty-ic svg {
  width: 20px;
  height: 20px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.9;
  stroke-linecap: round;
}

.u046-overlay .u046-empty b {
  font-size: 14.5px;
  color: var(--ux-ink);
}

.u046-overlay .u046-reset-btn {
  margin-top: 8px;
  height: 30px;
  padding: 0 14px;
  border: 0;
  border-radius: 999px;
  background: var(--ux-accent-soft);
  color: var(--ux-accent);
  font-size: 12px;
  font-weight: 700;
  transition:
    background-color 0.2s,
    color 0.2s;
}

.u046-overlay .u046-reset-btn:hover {
  background: var(--ux-accent);
  color: var(--ux-accent-ink);
}

@keyframes u046-in {
  from {
    opacity: 0;
    transform: translateY(7px);
  }
}

.u046-overlay .u046-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  height: 40px;
  flex: none;
  padding: 0 16px;
  border-top: 1px solid var(--ux-line);
  background: var(--ux-glass);
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ux-ink-3);
}

.u046-overlay .u046-foot > span {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.u046-overlay .u046-foot .u046-kbd {
  height: 19px;
  min-width: 19px;
  padding: 0 5px;
  font-size: 10px;
}

.u046-overlay .u046-done {
  margin-left: auto;
  color: var(--ux-mint);
  font-weight: 700;
  opacity: 0;
  transform: translateY(4px);
  transition:
    opacity 0.25s,
    transform 0.35s var(--ux-spring);
}

.u046-overlay .u046-done.show {
  opacity: 1;
  transform: none;
}
</style>
