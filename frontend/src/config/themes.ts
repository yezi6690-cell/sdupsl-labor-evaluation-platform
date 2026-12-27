import { computed, ref } from 'vue'

export type AuraThemeKey = 'sapphire' | 'celadon' | 'emerald' | 'sakura' | 'obsidian' | 'cyber'

export interface AuraThemeSpec {
  key: AuraThemeKey
  name: string
  shortName: string
  badge: string
  mode: 'light' | 'dark'
  description: string
  swatchGradient: string
  preview: {
    sidebar: string
    canvas: string
    card: string
    primary: string
    accent: string
    text: string
  }
}

export interface RippleOrigin {
  clientX: number
  clientY: number
}

export const AURA_THEMES: AuraThemeSpec[] = [
  {
    key: 'sapphire',
    name: '山政流金 · 皇家靛蓝',
    shortName: '山政流金',
    badge: '经典旗舰 · 冰晶磨砂',
    mode: 'light',
    description: '深海政法靛蓝碰撞鎏金勋章，冷白高透冰晶磨砂卡片，庄重典雅且富有现代通透感。',
    swatchGradient: 'linear-gradient(135deg, #1d4ed8 0%, #3b82f6 55%, #d4a853 100%)',
    preview: {
      sidebar: '#0b1933',
      canvas: '#edf2fa',
      card: '#ffffff',
      primary: '#2563eb',
      accent: '#d4a853',
      text: '#0f172a'
    }
  },
  {
    key: 'celadon',
    name: '宋韵天青 · 温润宣纸',
    shortName: '宋韵天青',
    badge: '东方人文 · 护眼拟纸',
    mode: 'light',
    description: '雨过天青汝窑釉色配古籍微暖宣纸底纹，黛墨侧栏与朱砂印泥点缀，长文编撰温润护眼。',
    swatchGradient: 'linear-gradient(135deg, #1f6f6d 0%, #529994 60%, #c85a48 100%)',
    preview: {
      sidebar: '#152728',
      canvas: '#f4efe4',
      card: '#fcfaf4',
      primary: '#1f6f6d',
      accent: '#c85a48',
      text: '#1f2928'
    }
  },
  {
    key: 'emerald',
    name: '森屿青岚 · 极光翡翠',
    shortName: '森屿青岚',
    badge: '自然鲜氧 · 水雾玻璃',
    mode: 'light',
    description: '雨后竹林与北欧极光翠绿交织，冰川薄荷半透水雾玻璃质感，焕发清新蓬勃的实践生机。',
    swatchGradient: 'linear-gradient(135deg, #059669 0%, #10b981 55%, #06b6d4 100%)',
    preview: {
      sidebar: '#09221d',
      canvas: '#e7f6f1',
      card: '#f8fffc',
      primary: '#059669',
      accent: '#06b6d4',
      text: '#08201b'
    }
  },
  {
    key: 'sakura',
    name: '暮云绯樱 · 霞光琥珀',
    shortName: '暮云绯樱',
    badge: '浪漫暖霞 · 丝绸柔光',
    mode: 'light',
    description: '落日余晖下的暮云玫瑰与暖珀霞光三色弥散，紫檀暗调侧栏配丝绸柔粉磨砂，温暖灵动。',
    swatchGradient: 'linear-gradient(135deg, #e11d48 0%, #ec4899 55%, #f59e0b 100%)',
    preview: {
      sidebar: '#231121',
      canvas: '#faf0f4',
      card: '#fffafc',
      primary: '#e11d48',
      accent: '#f59e0b',
      text: '#24121c'
    }
  },
  {
    key: 'obsidian',
    name: '曜石黑金 · 午夜高定',
    shortName: '曜石黑金',
    badge: '暗黑奢华 · 24K液态金',
    mode: 'dark',
    description: '纯粹深邃黑曜石午夜底色，流淌 24K 香槟液态金光效与烟熏黑丝绒毛玻璃，沉稳尊贵。',
    swatchGradient: 'linear-gradient(135deg, #141418 0%, #b8862d 55%, #f6d889 100%)',
    preview: {
      sidebar: '#08080b',
      canvas: '#0c0c10',
      card: '#17171f',
      primary: '#e5b95c',
      accent: '#f6d889',
      text: '#f5f5f7'
    }
  },
  {
    key: 'cyber',
    name: '深空星云 · 霓虹幻彩',
    shortName: '深空星云',
    badge: '未来先锋 · 赛博全息',
    mode: 'dark',
    description: '宇宙深空靛紫精密坐标网格，电光激光青与星云紫全息双色霓虹发光描边，先锋科技感拉满。',
    swatchGradient: 'linear-gradient(135deg, #06b6d4 0%, #3b82f6 50%, #a855f7 100%)',
    preview: {
      sidebar: '#050817',
      canvas: '#060a1c',
      card: '#0e1631',
      primary: '#22d3ee',
      accent: '#a855f7',
      text: '#eef6ff'
    }
  }
]

const STORAGE_KEY = 'sdupsl_aura_theme_v2'

// currentThemeKey: 驱动真实 DOM 主题属性与配色
const currentThemeKey = ref<AuraThemeKey>('sapphire')
// displayLabelKey: 扩散裁切动画期间冻结按钮上的主题文字/角标，确保圆弧扫过瞬间文字与图标零跳变、零位移
const displayLabelKey = ref<AuraThemeKey>('sapphire')

let initialized = false
let lastPointerDown: RippleOrigin | null = null
let activeViewTransition: { skipTransition?: () => void } | null = null

function syncThemeToDom(spec: AuraThemeSpec) {
  currentThemeKey.value = spec.key
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-aura', spec.key)
    document.documentElement.setAttribute('data-mode', spec.mode)
  }
  if (typeof localStorage !== 'undefined') {
    localStorage.setItem(STORAGE_KEY, spec.key)
  }
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('sdupsl-theme-change', { detail: spec }))
  }
}

function resolveOrigin(origin?: MouseEvent | PointerEvent | RippleOrigin | null): RippleOrigin {
  if (
    origin &&
    typeof origin.clientX === 'number' &&
    typeof origin.clientY === 'number' &&
    (origin.clientX !== 0 || origin.clientY !== 0)
  ) {
    return { clientX: origin.clientX, clientY: origin.clientY }
  }
  if (lastPointerDown) {
    return { ...lastPointerDown }
  }
  const vw = typeof window !== 'undefined' ? window.innerWidth : 1280
  const vh = typeof window !== 'undefined' ? window.innerHeight : 800
  return { clientX: Math.round(vw * 0.75), clientY: 32 }
}

type StartViewTransitionDoc = Document & {
  startViewTransition?: (cb: () => void | Promise<void>) => {
    ready: Promise<void>
    finished: Promise<void>
    skipTransition: () => void
  }
}

export function useAuraTheme() {
  if (!initialized && typeof window !== 'undefined') {
    initialized = true
    // 全局捕获鼠标按下/触控按下的精确屏幕坐标，确保任何菜单或快捷入口都能从真实触点发起扩散
    window.addEventListener(
      'pointerdown',
      (ev: PointerEvent) => {
        lastPointerDown = { clientX: ev.clientX, clientY: ev.clientY }
      },
      { capture: true, passive: true }
    )

    const saved = (localStorage.getItem(STORAGE_KEY) ||
      localStorage.getItem('sdupsl_aura_theme')) as AuraThemeKey | null
    const matched = AURA_THEMES.find((t) => t.key === saved) || AURA_THEMES[0]
    syncThemeToDom(matched)
    displayLabelKey.value = matched.key
  }

  const activeTheme = computed(
    () => AURA_THEMES.find((t) => t.key === currentThemeKey.value) || AURA_THEMES[0]
  )

  const displayTheme = computed(
    () => AURA_THEMES.find((t) => t.key === displayLabelKey.value) || activeTheme.value
  )

  function applyAuraTheme(
    key: AuraThemeKey,
    originEvent?: MouseEvent | PointerEvent | RippleOrigin | null,
    animate = true
  ) {
    const spec = AURA_THEMES.find((t) => t.key === key) || AURA_THEMES[0]
    if (spec.key === currentThemeKey.value && initialized) {
      displayLabelKey.value = spec.key
      return
    }

    if (typeof document === 'undefined' || typeof window === 'undefined' || !animate) {
      syncThemeToDom(spec)
      displayLabelKey.value = spec.key
      return
    }

    const doc = document as StartViewTransitionDoc
    const prefersReducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

    if (!doc.startViewTransition || prefersReducedMotion) {
      syncThemeToDom(spec)
      displayLabelKey.value = spec.key
      return
    }

    // 若上一次扩散动画仍在进行，先平滑跳过旧过渡，保证连续快速点击依旧丝滑
    if (activeViewTransition?.skipTransition) {
      try {
        activeViewTransition.skipTransition()
      } catch {
        // ignore
      }
    }

    const { clientX: x, clientY: y } = resolveOrigin(originEvent)
    const maxDx = Math.max(x, window.innerWidth - x)
    const maxDy = Math.max(y, window.innerHeight - y)
    // 扩散终止半径 = 鼠标按下触点到视口最远角落的精确欧氏几何距离
    const endRadius = Math.ceil(Math.hypot(maxDx, maxDy))

    const rootEl = document.documentElement
    rootEl.classList.add('is-theme-rippling')

    const transition = doc.startViewTransition(() => {
      // 同步切换真实 DOM 主题（全部 CSS 变量与组件真实换肤），文字与图标结构保持 100% 静止不变
      syncThemeToDom(spec)
    })
    activeViewTransition = transition

    transition.ready
      .then(() => {
        rootEl.animate(
          {
            clipPath: [
              `circle(0px at ${x}px ${y}px)`,
              `circle(${endRadius}px at ${x}px ${y}px)`
            ]
          },
          {
            duration: 660,
            easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
            pseudoElement: '::view-transition-new(root)'
          }
        )
      })
      .catch(() => {
        // ViewTransition was skipped or interrupted
      })

    transition.finished
      .catch(() => {
        // ignore skip rejection
      })
      .finally(() => {
        if (activeViewTransition === transition) {
          activeViewTransition = null
          rootEl.classList.remove('is-theme-rippling')
        }
        // 圆形完全覆盖全屏后再同步顶栏主题名称文字，确保圆弧边缘扫过时文字零改变、零抖动
        displayLabelKey.value = currentThemeKey.value
      })
  }

  function cycleNextTheme(originEvent?: MouseEvent | PointerEvent | RippleOrigin | null) {
    const idx = AURA_THEMES.findIndex((t) => t.key === currentThemeKey.value)
    const next = AURA_THEMES[(idx + 1) % AURA_THEMES.length]
    applyAuraTheme(next.key, originEvent, true)
  }

  return {
    themes: AURA_THEMES,
    currentThemeKey,
    displayLabelKey,
    activeTheme,
    displayTheme,
    applyAuraTheme,
    cycleNextTheme
  }
}
