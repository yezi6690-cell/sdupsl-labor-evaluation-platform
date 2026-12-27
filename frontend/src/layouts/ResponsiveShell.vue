<template>
  <!-- PC 沉浸磨砂工作台模式 (视口 >= 768px) -->
  <div v-if="!isMobile" class="pc-shell">
    <!-- 全局呼吸流彩极光层（随 6 大主题平滑变色） -->
    <div class="shell-aurora-layer" aria-hidden="true">
      <div class="shell-orb orb-1"></div>
      <div class="shell-orb orb-2"></div>
      <div class="shell-orb orb-3"></div>
    </div>

    <aside
      class="pc-sidebar"
      :class="{ 'is-collapsed': sidebarCollapsed }"
      @mousemove="onSidebarMouseMove"
    >
      <!-- 侧栏顶部山政微光氛围层 + 鼠标跟随流体折射层 -->
      <div class="sidebar-ambient-glow" aria-hidden="true"></div>
      <div class="sidebar-cursor-sheen" aria-hidden="true"></div>

      <!-- 顶部精雕校徽与平台铭牌（随 6 大主题联动流光变色） -->
      <div class="brand-header" title="返回工作台首页" @click="goHome">
        <div class="brand-crest">
          <svg viewBox="0 0 40 40" class="crest-svg" aria-hidden="true">
            <defs>
              <linearGradient id="sdupslCrestGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stop-color="#ffffff" stop-opacity="0.96" />
                <stop offset="48%" style="stop-color: var(--aura-secondary)" />
                <stop offset="100%" style="stop-color: var(--aura-primary)" />
              </linearGradient>
            </defs>
            <!-- 双环学术徽章外圈 -->
            <circle cx="20" cy="20" r="18" fill="none" stroke="url(#sdupslCrestGrad)" stroke-width="1.45" opacity="0.92" />
            <circle cx="20" cy="20" r="14.6" fill="none" stroke="url(#sdupslCrestGrad)" stroke-width="0.75" stroke-dasharray="2.2 1.8" opacity="0.68" />
            <!-- 法治天平立柱与横梁 -->
            <path d="M20 9.5v16M12.5 14h15M16.2 25.8h7.6" stroke="url(#sdupslCrestGrad)" stroke-width="1.65" stroke-linecap="round" />
            <!-- 左右天平秤盘 -->
            <path d="M12.5 14l-2.3 5.2h4.6L12.5 14zM27.5 14l-2.3 5.2h4.6L27.5 14z" fill="url(#sdupslCrestGrad)" opacity="0.94" />
            <!-- 底部展开书卷弧线 -->
            <path d="M12 28.6c2.6-1.4 5.3-1.4 8 0 2.7-1.4 5.4-1.4 8 0" fill="none" stroke="url(#sdupslCrestGrad)" stroke-width="1.4" stroke-linecap="round" />
          </svg>
        </div>

        <div v-if="!sidebarCollapsed" class="brand-titles">
          <div class="school-row">
            <span class="school-name">山东政法学院</span>
            <span class="school-seal">SDUPSL</span>
          </div>
          <div class="platform-sub">劳动教育修养与实践平台</div>
        </div>
      </div>

      <!-- 分组语义化定制导航轨（彻底告别默认菜单焦点残留） -->
      <nav class="sdupsl-nav" aria-label="主工作台导航">
        <div
          v-for="(group, gIdx) in groupedNavSections"
          :key="group.label"
          class="nav-section"
        >
          <div v-if="!sidebarCollapsed" class="nav-section-header">
            <span class="nsh-dot"></span>
            <span class="nsh-text">{{ group.label }}</span>
            <span class="nsh-line"></span>
          </div>
          <div v-else-if="gIdx > 0" class="nav-collapsed-sep"></div>

          <el-tooltip
            v-for="item in group.items"
            :key="item.path"
            :content="`${item.title}${item.subtitle ? ' · ' + item.subtitle : ''}`"
            placement="right"
            :disabled="!sidebarCollapsed"
            :show-after="120"
          >
            <button
              type="button"
              class="nav-card-item"
              :class="{
                'is-active': isNavActive(item.path),
                'is-featured-item': item.path === '/student/annual-report',
                'is-milestone-item': item.isMilestone
              }"
              @click="navigateTo(item.path)"
            >
              <span class="nav-accent-rail" aria-hidden="true"></span>

              <span class="nav-icon-tile">
                <el-icon :size="17"><component :is="item.icon" /></el-icon>
              </span>

              <span v-if="!sidebarCollapsed" class="nav-text-col">
                <span class="nav-main-row">
                  <span class="nav-item-title">{{ item.title }}</span>
                  <span
                    v-if="item.badge"
                    class="nav-item-badge"
                    :class="{ 'is-muted': item.isMilestone }"
                  >
                    {{ item.badge }}
                  </span>
                </span>
                <span v-if="item.subtitle" class="nav-item-sub">{{ item.subtitle }}</span>
              </span>
            </button>
          </el-tooltip>
        </div>
      </nav>

      <!-- 底部晶透学籍/授课状态与学期停靠舱 -->
      <div class="sidebar-dock" :class="{ 'is-collapsed': sidebarCollapsed }">
        <div v-if="!sidebarCollapsed" class="dock-card">
          <div
            class="dock-scope-row is-clickable"
            title="查看个人档案与账号设置"
            @click="goProfileCenter"
          >
            <div class="dock-scope-main">
              <span class="dock-kicker">{{ sidebarScopeMeta.kicker }}</span>
              <span class="dock-primary" :title="sidebarScopeMeta.primary">
                {{ sidebarScopeMeta.primary }}
              </span>
            </div>
            <span class="dock-status-pill" :class="sidebarScopeMeta.tone">
              {{ sidebarScopeMeta.badge }}
            </span>
          </div>

          <div class="dock-divider"></div>

          <div class="dock-sem-row">
            <div class="dock-sem-info">
              <span class="sem-dot"></span>
              <span class="sem-footer-text">
                {{ authStore.currentSemester?.semesterName || '当前激活学期' }}
              </span>
            </div>
            <div class="dock-mini-actions">
              <button
                type="button"
                class="dock-collapse-trigger"
                :title="`顺次切换主题（当前：${displayTheme.shortName}）`"
                @click="cycleNextTheme($event)"
              >
                <span class="dock-theme-dot" :style="{ background: displayTheme.swatchGradient }"></span>
              </button>
              <button
                type="button"
                class="dock-collapse-trigger"
                title="收起左侧导航栏"
                @click="sidebarCollapsed = true"
              >
                <el-icon :size="14"><Fold /></el-icon>
              </button>
            </div>
          </div>
        </div>

        <!-- 折叠态精简底部状态舱 -->
        <div v-else class="dock-collapsed-stack">
          <el-tooltip
            :content="`${sidebarScopeMeta.primary} · ${authStore.currentSemester?.semesterName || ''}`"
            placement="right"
          >
            <div class="dock-mini-pulse">
              <span class="sem-dot"></span>
            </div>
          </el-tooltip>
          <el-tooltip content="展开左侧导航栏" placement="right">
            <button
              type="button"
              class="dock-mini-expand"
              @click="sidebarCollapsed = false"
            >
              <el-icon :size="15"><Expand /></el-icon>
            </button>
          </el-tooltip>
        </div>
      </div>
    </aside>

    <div class="pc-main-container">
      <header class="pc-topbar">
        <div class="topbar-left">
          <button
            type="button"
            class="collapse-btn"
            title="折叠或展开导航栏"
            @click="sidebarCollapsed = !sidebarCollapsed"
          >
            <el-icon :size="17">
              <Expand v-if="sidebarCollapsed" />
              <Fold v-else />
            </el-icon>
          </button>

          <div class="topbar-breadcrumb">
            <span class="crumb-root">劳动教育平台</span>
            <span class="crumb-sep">/</span>
            <span class="crumb-current">{{ currentTitle }}</span>
          </div>
        </div>

        <div class="topbar-right">
          <!-- #471 3D物理键帽触发器 + #046 全局展开式命令面板 -->
          <LucianCommandPalette :commands="commandPaletteActions" />

          <!-- 6大特色主题快捷宝石舱 + 可视化主题工坊入口 -->
          <div class="aura-capsule">
            <div class="aura-gems">
              <button
                v-for="t in themes"
                :key="t.key"
                type="button"
                class="gem-btn"
                :class="{ active: currentThemeKey === t.key }"
                :title="`${t.name}（${t.badge}）`"
                @click="applyAuraTheme(t.key, $event)"
              >
                <span class="gem-core" :style="{ background: t.swatchGradient }"></span>
              </button>
            </div>

            <button
              type="button"
              class="studio-trigger-btn"
              title="打开 6 大特色主题预览工坊"
              @click="themeDrawerOpen = true"
            >
              <span class="st-label">{{ displayTheme.shortName }}</span>
              <span class="st-tag">主题</span>
            </button>
          </div>

          <div v-if="authStore.currentSemester" class="semester-pill">
            <span class="dot"></span>
            <span>{{ authStore.currentSemester.semesterCode }}</span>
          </div>

          <el-dropdown trigger="click" @command="handleUserCommand">
            <div class="user-trigger">
              <el-avatar :size="30" :src="authStore.profile?.avatarUrl || undefined" class="u-avatar">
                {{ authStore.profile?.realName?.slice(0, 1) || 'U' }}
              </el-avatar>
              <div class="u-text">
                <div class="u-name">
                  {{ authStore.profile?.realName }}
                  <span class="role-inline">{{ authStore.profile?.roleLabel || authStore.profile?.roleType }}</span>
                </div>
                <div class="u-code tabular-nums">{{ authStore.profile?.username }}</div>
              </div>
              <el-icon class="u-caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="theme">切换视觉主题 ({{ displayTheme.shortName }})</el-dropdown-item>
                <el-dropdown-item command="profile">个人档案与密码设置</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="pc-content" :class="{ 'is-immersive': isImmersiveRoute }">
        <router-view v-slot="{ Component }">
          <transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>

  <!-- 移动端 H5 自适应模式 (视口 < 768px) -->
  <div v-else class="h5-shell">
    <div class="shell-aurora-layer" aria-hidden="true">
      <div class="shell-orb orb-1"></div>
      <div class="shell-orb orb-2"></div>
    </div>

    <header class="h5-topbar">
      <div class="h5-brand" @click="mobileMenuOpen = true">
        <el-icon :size="19"><Menu /></el-icon>
        <span class="h5-title">{{ currentTitle }}</span>
      </div>
      <div class="h5-right-tools">
        <LucianCommandPalette :commands="commandPaletteActions" compact />
        <button type="button" class="h5-aura-cycle" @click="themeDrawerOpen = true">
          <span class="h5-gem" :style="{ background: displayTheme.swatchGradient }"></span>
          <span>{{ displayTheme.shortName }}</span>
        </button>
        <div v-if="authStore.currentSemester" class="h5-sem-badge tabular-nums">
          {{ authStore.currentSemester.semesterCode }}
        </div>
      </div>
    </header>

    <main class="h5-content">
      <router-view v-slot="{ Component }">
        <transition name="page-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <van-tabbar v-model="activeTabPath" route fixed placeholder class="h5-tabbar">
      <van-tabbar-item
        v-for="tab in mobileTabItems"
        :key="tab.path"
        :name="tab.path"
        :to="tab.path"
        :icon="tab.vantIcon"
      >
        {{ tab.shortTitle }}
      </van-tabbar-item>
      <van-tabbar-item icon="apps-o" @click="mobileMenuOpen = true">
        导航
      </van-tabbar-item>
    </van-tabbar>

    <van-popup
      v-model:show="mobileMenuOpen"
      position="left"
      :style="{ width: '78%', maxWidth: '300px', height: '100%' }"
    >
      <div class="h5-drawer">
        <div class="h5-drawer-user">
          <div class="h5-avatar">
            <img
              v-if="authStore.profile?.avatarUrl"
              :src="authStore.profile.avatarUrl"
              alt="avatar"
            />
            <span v-else>{{ authStore.profile?.realName?.slice(0, 1) }}</span>
          </div>
          <div>
            <div class="h5-u-name">
              {{ authStore.profile?.realName }}
              <span class="h5-role">{{ authStore.profile?.roleLabel }}</span>
            </div>
            <div class="h5-u-id tabular-nums">{{ authStore.profile?.username }}</div>
          </div>
        </div>

        <div class="h5-nav-list">
          <div class="h5-nav-section">工作台导航</div>
          <div
            v-for="item in visibleCoreMenus"
            :key="item.path"
            class="h5-nav-item"
            :class="{ active: route.path === item.path }"
            @click="goMobilePath(item.path)"
          >
            <span class="h5-item-left">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </span>
            <el-icon class="h5-chevron"><ArrowRight /></el-icon>
          </div>

          <template v-if="visibleMilestoneMenus.length > 0">
            <div class="h5-nav-section">系统运维</div>
            <div
              v-for="item in visibleMilestoneMenus"
              :key="item.path"
              class="h5-nav-item"
              :class="{ active: route.path === item.path }"
              @click="goMobilePath(item.path)"
            >
              <span class="h5-item-left">
                <el-icon><component :is="item.icon" /></el-icon>
                <span>{{ item.title }}</span>
              </span>
              <span class="stage-chip">规划</span>
            </div>
          </template>
        </div>

        <div class="h5-drawer-footer">
          <van-button block plain type="primary" size="small" style="margin-bottom: 8px" @click="openMobileThemes">
            切换视觉主题（{{ displayTheme.shortName }}）
          </van-button>
          <van-button block plain type="danger" size="small" @click="onLogout">
            退出当前账号
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>

  <!-- ==================== 6大特色主题风格工坊抽屉 (PC / H5 共享) ==================== -->
  <el-drawer
    v-model="themeDrawerOpen"
    title="主题风格工坊 · 6 大特色视觉方案"
    :size="isMobile ? '94%' : '540px'"
    append-to-body
  >
    <div class="theme-studio-body">
      <div class="ts-intro">
        <div>
          <strong>当前激活：{{ displayTheme.name }}</strong>
          <p>点击任意方案即可从触点向全屏圆形扩散换肤，包含独立背景肌理、磨砂玻璃折射与发光描边。</p>
        </div>
        <button type="button" class="cycle-btn" @click="cycleNextTheme($event)">
          顺次切换 ↻
        </button>
      </div>

      <div class="theme-cards-grid">
        <article
          v-for="(t, idx) in themes"
          :key="t.key"
          class="theme-preview-card"
          :class="{ selected: displayLabelKey === t.key }"
          @click="applyAuraTheme(t.key, $event)"
        >
          <!-- 微缩实时界面质感模拟器 -->
          <div
            class="mini-window"
            :style="{ background: t.preview.canvas }"
          >
            <div class="mw-sidebar" :style="{ background: t.preview.sidebar }">
              <span class="mw-logo" :style="{ background: t.swatchGradient }"></span>
              <span class="mw-nav active" :style="{ background: t.preview.primary }"></span>
              <span class="mw-nav"></span>
              <span class="mw-nav"></span>
            </div>

            <div class="mw-workspace">
              <div class="mw-banner" :style="{ background: t.swatchGradient }">
                <span class="mw-mode-chip">{{ t.mode === 'dark' ? 'DARK' : 'LIGHT' }}</span>
              </div>
              <div class="mw-cards-row">
                <div
                  class="mw-card"
                  :style="{
                    background: t.preview.card,
                    borderColor: `${t.preview.primary}44`
                  }"
                >
                  <i :style="{ background: t.preview.primary }"></i>
                  <em :style="{ background: `${t.preview.text}28` }"></em>
                </div>
                <div
                  class="mw-card"
                  :style="{
                    background: t.preview.card,
                    borderColor: `${t.preview.accent}44`
                  }"
                >
                  <i :style="{ background: t.preview.accent }"></i>
                  <em :style="{ background: `${t.preview.text}28` }"></em>
                </div>
              </div>
            </div>

            <div v-if="displayLabelKey === t.key" class="active-ribbon">已启用</div>
          </div>

          <!-- 主题方案命名与特色说明 -->
          <div class="tpc-meta">
            <div class="tpc-head">
              <span class="tpc-seq tabular-nums">0{{ idx + 1 }}</span>
              <strong class="tpc-title">{{ t.name }}</strong>
            </div>
            <div class="tpc-badge-row">
              <span class="tpc-craft-badge">{{ t.badge }}</span>
              <div class="tpc-swatches">
                <i :style="{ background: t.preview.primary }"></i>
                <i :style="{ background: t.preview.accent }"></i>
                <i :style="{ background: t.preview.sidebar }"></i>
              </div>
            </div>
            <p class="tpc-desc">{{ t.description }}</p>
          </div>
        </article>
      </div>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  CORE_IMPLEMENTED_NAV_ITEMS,
  MILESTONE_NAV_ITEMS,
  type NavItem
} from '@/config/navigation'
import { useAuraTheme } from '@/config/themes'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import LucianCommandPalette, {
  type CommandPaletteAction
} from '@/components/LucianCommandPalette.vue'

const { isMobile } = useViewport()
const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const {
  themes,
  currentThemeKey,
  displayLabelKey,
  displayTheme,
  applyAuraTheme,
  cycleNextTheme
} = useAuraTheme()

const sidebarCollapsed = ref(false)
const mobileMenuOpen = ref(false)
const themeDrawerOpen = ref(false)
const activeTabPath = ref(route.path)

watch(
  () => route.path,
  (p) => {
    activeTabPath.value = p
  }
)

const visibleCoreMenus = computed(() => {
  const role = authStore.roleType
  if (!role) return []
  return CORE_IMPLEMENTED_NAV_ITEMS.filter((i) => i.roles.includes(role))
    .map((item) => {
      if (role === 'TEACHER' && item.path === '/student/activities') {
        return {
          ...item,
          title: '公开实践通知',
          shortTitle: '公开通知',
          subtitle: '山政官网实践动态查阅',
          tabBar: false
        }
      }
      return item
    })
    .sort((a, b) => (a.order?.[role] ?? 99) - (b.order?.[role] ?? 99))
})

const visibleMilestoneMenus = computed(() => {
  const role = authStore.roleType
  if (!role) return []
  return MILESTONE_NAV_ITEMS.filter((i) => i.roles.includes(role))
})

interface SidebarNavEntry extends NavItem {
  isMilestone?: boolean
}

const groupedNavSections = computed(() => {
  const role = authStore.roleType
  if (!role) return []
  const merged: SidebarNavEntry[] = [
    ...visibleCoreMenus.value.map((i) => ({ ...i, isMilestone: false })),
    ...visibleMilestoneMenus.value.map((i) => ({ ...i, isMilestone: true }))
  ]
  const sections: { label: string; items: SidebarNavEntry[] }[] = []
  for (const entry of merged) {
    const label = entry.group?.[role] || '工作台导航'
    let bucket = sections.find((s) => s.label === label)
    if (!bucket) {
      bucket = { label, items: [] }
      sections.push(bucket)
    }
    bucket.items.push(entry)
  }
  return sections
})

const sidebarScopeMeta = computed(() => {
  const p = authStore.profile
  const role = authStore.roleType
  if (role === 'STUDENT') {
    const cls = p?.studentClass
    const archived = cls && cls.lifecycleStatus !== 1
    return {
      kicker: p?.deptName || '学生修养档案',
      primary: cls?.className || p?.className || '在校本科生',
      badge: archived ? '封存只读' : '在校活跃',
      tone: archived ? 'is-amber' : 'is-emerald'
    }
  }
  if (role === 'TEACHER') {
    const count = p?.allowedClasses?.filter((c) => c.currentSemester).length ?? p?.allowedClasses?.length ?? 0
    return {
      kicker: p?.deptName ? `${p.deptName} · 任课教师` : '任课教师工作台',
      primary: `本学期所辖 ${count} 个授课班`,
      badge: '行级授权',
      tone: 'is-blue'
    }
  }
  return {
    kicker: '教务与实践管理中枢',
    primary: '全校二级学院数据权限',
    badge: '超级管理',
    tone: 'is-gold'
  }
})

function isNavActive(targetPath: string): boolean {
  return route.path === targetPath || route.path.startsWith(targetPath + '/')
}

function navigateTo(targetPath: string) {
  if (route.path !== targetPath) {
    router.push(targetPath)
  }
}

function goHome() {
  const home = authStore.defaultHomeRoute()
  if (home && route.path !== home) {
    router.push(home)
  }
}

function goProfileCenter() {
  const target = authStore.roleType === 'STUDENT' ? '/workspace' : '/profile'
  if (route.path !== target) {
    router.push(target)
  }
}

function onSidebarMouseMove(ev: MouseEvent) {
  const el = ev.currentTarget as HTMLElement | null
  if (!el) return
  const rect = el.getBoundingClientRect()
  el.style.setProperty('--sb-x', `${ev.clientX - rect.left}px`)
  el.style.setProperty('--sb-y', `${ev.clientY - rect.top}px`)
}

const mobileTabItems = computed(() => visibleCoreMenus.value.filter((i) => i.tabBar).slice(0, 3))

const currentTitle = computed(() => (route.meta.title as string) || '工作台')

const isImmersiveRoute = computed(() => route.path === '/student/annual-report')

const commandPaletteActions = computed<CommandPaletteAction[]>(() => {
  const navCmds: CommandPaletteAction[] = visibleCoreMenus.value.map((m) => ({
    id: `nav-${m.path}`,
    category: 'nav',
    group: '工作台页面直达',
    label: m.title,
    sub: m.subtitle,
    keywords: `${m.shortTitle} ${m.path}`,
    iconKey: m.path === '/student/annual-report' ? 'spark' : 'nav',
    elIcon: m.icon,
    swatch:
      m.path === '/student/annual-report'
        ? 'linear-gradient(135deg, #f59e0b, #d97706)'
        : undefined,
    active: isNavActive(m.path),
    activeLabel: '当前页',
    run: () => navigateTo(m.path)
  }))

  const themeCmds: CommandPaletteAction[] = themes.map((t, i) => ({
    id: `theme-${t.key}`,
    category: 'theme',
    group: '6大特色主题即时换肤',
    label: `切换主题：${t.name}`,
    sub: t.badge,
    keywords: `${t.shortName} ${t.key} ${t.mode} 主题 换肤`,
    iconKey: 'palette',
    swatch: t.swatchGradient,
    shortcut: `T${i + 1}`,
    active: displayLabelKey.value === t.key,
    activeLabel: '已启用',
    run: (origin) => applyAuraTheme(t.key, origin ?? null)
  }))

  const utilCmds: CommandPaletteAction[] = [
    {
      id: 'util-theme-studio',
      category: 'util',
      group: '界面与账户操作',
      label: '打开视觉主题风格工坊',
      sub: '大图预览与对比全部 6 套特色视觉方案',
      keywords: 'theme studio 工坊 配色',
      iconKey: 'palette',
      elIcon: 'MagicStick',
      run: () => {
        themeDrawerOpen.value = true
      }
    },
    {
      id: 'util-toggle-sidebar',
      category: 'util',
      group: '界面与账户操作',
      label: sidebarCollapsed.value ? '展开左侧主导航栏' : '收起左侧主导航栏',
      sub: '切换宽屏沉浸阅读或完整分组菜单',
      keywords: 'sidebar collapse 折叠 侧边栏',
      iconKey: 'panel',
      elIcon: sidebarCollapsed.value ? 'Expand' : 'Fold',
      run: () => {
        sidebarCollapsed.value = !sidebarCollapsed.value
      }
    },
    {
      id: 'util-profile',
      category: 'util',
      group: '界面与账户操作',
      label: '前往个人档案与密码设置',
      sub: authStore.profile?.realName || '',
      keywords: 'profile password 密码 头像 档案',
      iconKey: 'user',
      elIcon: 'User',
      run: () => goProfileCenter()
    },
    {
      id: 'util-logout',
      category: 'util',
      group: '界面与账户操作',
      label: '安全退出当前登录账号',
      sub: authStore.profile?.username || '',
      keywords: 'logout exit 退出 注销',
      iconKey: 'logout',
      elIcon: 'SwitchButton',
      run: () => onLogout()
    }
  ]

  return [...navCmds, ...themeCmds, ...utilCmds]
})

function handleUserCommand(cmd: string) {
  if (cmd === 'theme') {
    themeDrawerOpen.value = true
  } else if (cmd === 'profile') {
    router.push(authStore.roleType === 'STUDENT' ? '/workspace' : '/profile')
  } else if (cmd === 'logout') {
    onLogout()
  }
}

function openMobileThemes() {
  mobileMenuOpen.value = false
  themeDrawerOpen.value = true
}

function goMobilePath(path: string) {
  mobileMenuOpen.value = false
  router.push(path)
}

async function onLogout() {
  mobileMenuOpen.value = false
  await authStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.pc-shell {
  position: relative;
  display: flex;
  height: 100vh;
  max-height: 100vh;
  overflow: hidden;
  background: transparent;
  isolation: isolate;
}

/* 全局动态呼吸极光球（随 6 大主题平滑变色） */
.shell-aurora-layer {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
}

.shell-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(95px);
  transition: background 0.85s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: transform;
}

.shell-orb.orb-1 {
  width: 560px;
  height: 560px;
  top: -160px;
  left: 140px;
  background: radial-gradient(circle, var(--aura-orb-1), transparent 70%);
  animation: shellFloatA 18s ease-in-out infinite alternate;
}

.shell-orb.orb-2 {
  width: 480px;
  height: 480px;
  top: 18%;
  right: -120px;
  background: radial-gradient(circle, var(--aura-orb-2), transparent 70%);
  animation: shellFloatB 22s ease-in-out infinite alternate;
}

.shell-orb.orb-3 {
  width: 540px;
  height: 540px;
  bottom: -180px;
  left: 36%;
  background: radial-gradient(circle, var(--aura-orb-3), transparent 70%);
  animation: shellFloatA 25s ease-in-out infinite alternate-reverse;
}

@keyframes shellFloatA {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(48px, 34px, 0) scale(1.1);
  }
}

@keyframes shellFloatB {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(-44px, 42px, 0) scale(1.08);
  }
}

/* ==================== 左侧高定晶透导航侧栏 ==================== */
.pc-sidebar {
  position: relative;
  height: 100vh;
  z-index: 30;
  width: 256px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.035) 0%, rgba(255, 255, 255, 0) 24%),
    var(--sidebar-bg);
  backdrop-filter: blur(28px) saturate(185%);
  -webkit-backdrop-filter: blur(28px) saturate(185%);
  color: #fff;
  display: flex;
  flex-direction: column;
  transition:
    width 0.28s cubic-bezier(0.16, 1, 0.3, 1),
    background-color 0.5s ease;
  flex-shrink: 0;
  border-right: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow:
    inset -1px 0 0 rgba(255, 255, 255, 0.04),
    12px 0 36px rgba(4, 9, 22, 0.22);
  overflow: hidden;
}

.pc-sidebar.is-collapsed {
  width: 76px;
}

/* 侧栏内部跟随主题呼吸的微光晕染层 */
.sidebar-ambient-glow {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(240px 180px at 18% 0%, var(--aura-orb-1), transparent 76%),
    radial-gradient(220px 220px at 85% 96%, var(--aura-orb-2), transparent 78%);
  opacity: 0.78;
  transition: background 0.6s ease;
  z-index: 0;
}

.sidebar-cursor-sheen {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(
    240px circle at var(--sb-x, 50%) var(--sb-y, -200px),
    rgba(255, 255, 255, 0.075),
    transparent 72%
  );
  z-index: 1;
}

/* 顶部校徽与双层铭牌 */
.brand-header {
  position: relative;
  z-index: 2;
  height: 74px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 16px;
  cursor: pointer;
  flex-shrink: 0;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.04), transparent);
}

.brand-header::after {
  content: '';
  position: absolute;
  left: 16px;
  right: 16px;
  bottom: 0;
  height: 1px;
  background: linear-gradient(
    90deg,
    rgba(255, 255, 255, 0.03) 0%,
    rgba(255, 255, 255, 0.16) 45%,
    rgba(255, 255, 255, 0.03) 100%
  );
}

.pc-sidebar.is-collapsed .brand-header {
  justify-content: center;
  padding: 0;
}

.brand-crest {
  position: relative;
  width: 42px;
  height: 42px;
  border-radius: 13px;
  background:
    radial-gradient(circle at 28% 22%, rgba(255, 255, 255, 0.18), rgba(15, 23, 42, 0.68) 76%),
    rgba(255, 255, 255, 0.06);
  border: 1px solid var(--aura-nav-ring);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow:
    0 8px 20px -6px rgba(0, 0, 0, 0.5),
    0 0 18px -4px var(--border-glow),
    inset 0 1px 0 rgba(255, 255, 255, 0.3);
  transition:
    transform 0.28s cubic-bezier(0.16, 1, 0.3, 1),
    box-shadow 0.35s ease,
    border-color 0.35s ease;
}

.brand-header:hover .brand-crest {
  transform: translateY(-1px) scale(1.04);
  box-shadow:
    0 10px 24px -5px rgba(0, 0, 0, 0.55),
    0 0 22px -2px var(--border-glow),
    inset 0 1px 0 rgba(255, 255, 255, 0.44);
}

.crest-svg {
  width: 32px;
  height: 32px;
  filter: drop-shadow(0 1px 3px rgba(0, 0, 0, 0.45));
}

.brand-titles {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.school-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.school-name {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: #f8fafc;
  white-space: nowrap;
}

.school-seal {
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.1em;
  padding: 1px 5px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid var(--aura-nav-ring);
  color: #f1f5f9;
  line-height: 1.3;
  transition: border-color 0.35s ease;
}

.platform-sub {
  font-size: 11px;
  color: rgba(203, 213, 225, 0.72);
  letter-spacing: 0.02em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ==================== 语义分组导航区 ==================== */
.sdupsl-nav {
  position: relative;
  z-index: 2;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 10px 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, 0.14) transparent;
}

.sdupsl-nav::-webkit-scrollbar {
  width: 4px;
}

.sdupsl-nav::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.15);
  border-radius: 999px;
}

.pc-sidebar.is-collapsed .sdupsl-nav {
  padding: 12px 10px;
  gap: 8px;
}

.nav-section {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-section-header {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 6px 10px 4px;
}

.nsh-dot {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--aura-secondary);
  opacity: 0.8;
  flex-shrink: 0;
}

.nsh-text {
  font-size: 10.5px;
  font-weight: 700;
  color: rgba(148, 163, 184, 0.72);
  letter-spacing: 0.08em;
  white-space: nowrap;
}

.nsh-line {
  flex: 1;
  height: 1px;
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.09), transparent);
}

.nav-collapsed-sep {
  width: 24px;
  height: 1px;
  margin: 4px auto 6px;
  background: rgba(255, 255, 255, 0.12);
}

/* 单个导航玻璃胶囊卡 */
.nav-card-item {
  position: relative;
  width: 100%;
  border: 1px solid transparent;
  background: transparent;
  border-radius: 13px;
  padding: 8px 10px;
  display: flex;
  align-items: center;
  gap: 11px;
  color: rgba(203, 213, 225, 0.82);
  text-align: left;
  cursor: pointer;
  outline: none;
  transition:
    background 0.22s ease,
    border-color 0.22s ease,
    color 0.2s ease,
    transform 0.22s cubic-bezier(0.16, 1, 0.3, 1),
    box-shadow 0.25s ease;
}

.pc-sidebar.is-collapsed .nav-card-item {
  justify-content: center;
  padding: 8px 0;
}

.nav-card-item:hover:not(.is-active) {
  background: rgba(255, 255, 255, 0.065);
  border-color: rgba(255, 255, 255, 0.08);
  color: #f8fafc;
  transform: translateX(2px);
}

.pc-sidebar.is-collapsed .nav-card-item:hover:not(.is-active) {
  transform: translateY(-1px);
}

.nav-card-item.is-active {
  overflow: hidden;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.13) 0%, rgba(255, 255, 255, 0.03) 100%),
    var(--aura-nav-active);
  border-color: var(--aura-nav-ring);
  color: #ffffff;
  box-shadow:
    0 10px 24px -8px rgba(0, 0, 0, 0.45),
    0 4px 16px -4px var(--border-glow),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
}

.nav-card-item.is-active::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  width: 56px;
  background: linear-gradient(
    105deg,
    transparent 0%,
    rgba(255, 255, 255, 0.16) 50%,
    transparent 100%
  );
  animation: navSheenSweep 5.5s cubic-bezier(0.22, 1, 0.36, 1) infinite;
  pointer-events: none;
}

@keyframes navSheenSweep {
  0%,
  72% {
    left: -70px;
  }
  100% {
    left: 115%;
  }
}

/* 左侧流光激活指示竖条 */
.nav-accent-rail {
  position: absolute;
  left: 0;
  top: 50%;
  width: 3.5px;
  height: 20px;
  border-radius: 0 4px 4px 0;
  background: var(--aura-badge-grad);
  box-shadow: 0 0 12px var(--aura-secondary);
  transform: translateY(-50%) scaleY(0);
  opacity: 0;
  transition:
    transform 0.26s cubic-bezier(0.16, 1, 0.3, 1),
    opacity 0.22s ease;
}

.nav-card-item.is-active .nav-accent-rail {
  transform: translateY(-50%) scaleY(1);
  opacity: 1;
}

/* 34x34 晶透图标底座 */
.nav-icon-tile {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(255, 255, 255, 0.075);
  color: #94a3b8;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition:
    background 0.25s ease,
    border-color 0.25s ease,
    color 0.22s ease,
    box-shadow 0.25s ease,
    transform 0.25s cubic-bezier(0.16, 1, 0.3, 1);
}

.nav-card-item:hover:not(.is-active) .nav-icon-tile {
  background: rgba(255, 255, 255, 0.11);
  border-color: rgba(255, 255, 255, 0.16);
  color: #f1f5f9;
}

.nav-card-item.is-active .nav-icon-tile {
  background: var(--aura-badge-grad);
  border-color: rgba(255, 255, 255, 0.42);
  color: var(--aura-badge-text);
  box-shadow:
    0 4px 12px -2px rgba(0, 0, 0, 0.35),
    inset 0 1px 0 rgba(255, 255, 255, 0.55);
}

.nav-text-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-main-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.nav-item-title {
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: 0.01em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-card-item.is-active .nav-item-title {
  font-weight: 700;
  color: #ffffff;
}

.nav-item-sub {
  font-size: 10.5px;
  color: rgba(148, 163, 184, 0.65);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 1.25;
  transition: color 0.2s ease;
}

.nav-card-item.is-active .nav-item-sub {
  color: rgba(226, 232, 240, 0.86);
}

.nav-item-badge {
  font-size: 9.5px;
  font-weight: 800;
  letter-spacing: 0.06em;
  padding: 1.5px 7px;
  border-radius: 999px;
  background: var(--aura-badge-grad);
  color: var(--aura-badge-text);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
  line-height: 1.3;
}

.nav-item-badge.is-muted {
  background: rgba(255, 255, 255, 0.1);
  color: #94a3b8;
  box-shadow: none;
  font-weight: 600;
}

/* ==================== 底部晶透学籍与学期停靠舱 ==================== */
.sidebar-dock {
  position: relative;
  z-index: 2;
  padding: 10px 12px 14px;
  flex-shrink: 0;
}

.sidebar-dock.is-collapsed {
  padding: 10px 0 14px;
}

.dock-card {
  border-radius: 14px;
  padding: 11px 12px;
  background: linear-gradient(
    145deg,
    rgba(255, 255, 255, 0.08) 0%,
    rgba(255, 255, 255, 0.025) 100%
  );
  border: 1px solid rgba(255, 255, 255, 0.11);
  box-shadow:
    0 10px 24px -10px rgba(0, 0, 0, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.14);
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.dock-scope-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.dock-scope-row.is-clickable {
  cursor: pointer;
  margin: -4px -5px;
  padding: 4px 5px;
  border-radius: 9px;
  transition: background 0.2s ease;
}

.dock-scope-row.is-clickable:hover {
  background: rgba(255, 255, 255, 0.07);
}

.dock-scope-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.dock-kicker {
  font-size: 10px;
  color: rgba(148, 163, 184, 0.78);
  letter-spacing: 0.03em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dock-primary {
  font-size: 12px;
  font-weight: 700;
  color: #f1f5f9;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dock-status-pill {
  font-size: 10px;
  font-weight: 700;
  padding: 2px 7px;
  border-radius: 999px;
  flex-shrink: 0;
  border: 1px solid transparent;
}

.dock-status-pill.is-emerald {
  background: rgba(16, 185, 129, 0.16);
  border-color: rgba(52, 211, 153, 0.32);
  color: #6ee7b7;
}

.dock-status-pill.is-amber {
  background: rgba(245, 158, 11, 0.18);
  border-color: rgba(251, 191, 36, 0.36);
  color: #fcd34d;
}

.dock-status-pill.is-blue {
  background: rgba(56, 189, 248, 0.16);
  border-color: rgba(125, 211, 252, 0.32);
  color: #bae6fd;
}

.dock-status-pill.is-gold {
  background: rgba(234, 179, 8, 0.18);
  border-color: rgba(253, 224, 71, 0.35);
  color: #fde68a;
}

.dock-divider {
  height: 1px;
  background: linear-gradient(
    90deg,
    rgba(255, 255, 255, 0.04),
    rgba(255, 255, 255, 0.13),
    rgba(255, 255, 255, 0.04)
  );
}

.dock-sem-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.dock-sem-info {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: #cbd5e1;
}

.sem-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 10px #34d399;
  flex-shrink: 0;
  animation: semPulse 2.6s ease-in-out infinite;
}

@keyframes semPulse {
  0%,
  100% {
    box-shadow: 0 0 6px rgba(52, 211, 153, 0.65);
    transform: scale(1);
  }
  50% {
    box-shadow: 0 0 13px rgba(52, 211, 153, 1);
    transform: scale(1.14);
  }
}

.sem-footer-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dock-mini-actions {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
}

.dock-theme-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  box-shadow: inset 0 1px 1px rgba(255, 255, 255, 0.55);
}

.dock-collapse-trigger {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.05);
  color: #94a3b8;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.2s ease;
}

.dock-collapse-trigger:hover {
  background: rgba(255, 255, 255, 0.13);
  border-color: rgba(255, 255, 255, 0.22);
  color: #ffffff;
}

/* 折叠态底部极简灯塔与展开按钮 */
.dock-collapsed-stack {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.dock-mini-pulse {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.09);
  display: flex;
  align-items: center;
  justify-content: center;
}

.dock-mini-expand {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.06);
  color: #cbd5e1;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s ease;
}

.dock-mini-expand:hover {
  background: var(--aura-badge-grad);
  color: var(--aura-badge-text);
  border-color: rgba(255, 255, 255, 0.35);
}

.pc-main-container {
  position: relative;
  z-index: 5;
  flex: 1;
  min-width: 0;
  height: 100vh;
  max-height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.pc-topbar {
  height: 64px;
  flex-shrink: 0;
  background: var(--topbar-bg);
  backdrop-filter: blur(22px) saturate(180%);
  -webkit-backdrop-filter: blur(22px) saturate(180%);
  border-bottom: 1px solid var(--border-outer);
  padding: 0 26px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  z-index: 40;
  transition: background-color 0.45s ease, border-color 0.45s ease;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.collapse-btn {
  border: 1px solid var(--border-outer);
  background: var(--bg-surface);
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--text-secondary);
  transition: all 0.2s ease;
}

.collapse-btn:hover {
  color: var(--aura-primary);
  border-color: var(--border-glow);
  box-shadow: 0 0 14px -2px var(--border-glow);
}

.topbar-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
}

.crumb-root {
  color: var(--text-muted);
}

.crumb-sep {
  color: var(--text-subtle);
}

.crumb-current {
  color: var(--text-primary);
  font-weight: 700;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* ==================== 6大主题快捷宝石舱 + 主题工坊按钮 ==================== */
.aura-capsule {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 6px 4px 10px;
  border-radius: 999px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.25);
}

.aura-gems {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.gem-btn {
  width: 20px;
  height: 20px;
  padding: 0;
  border-radius: 50%;
  border: 1.5px solid transparent;
  background: transparent;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform 0.22s cubic-bezier(0.16, 1, 0.3, 1), border-color 0.2s ease;
}

.gem-btn:hover {
  border-color: var(--border-outer);
}

.gem-btn.active {
  border-color: var(--aura-primary);
  box-shadow: 0 0 10px var(--border-glow);
}

.gem-core {
  width: 13px;
  height: 13px;
  border-radius: 50%;
  box-shadow: inset 0 1px 1px rgba(255, 255, 255, 0.55);
}

.studio-trigger-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 11px;
  border-radius: 999px;
  border: 1px solid var(--border-outer);
  background: var(--bg-surface-strong);
  color: var(--text-primary);
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  transition: all 0.2s ease;
}

.studio-trigger-btn:hover {
  border-color: var(--aura-primary);
  box-shadow: 0 4px 14px -4px var(--border-glow);
}

.st-tag {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--el-color-primary-light-9);
  color: var(--aura-primary);
  font-weight: 700;
}

.semester-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  border-radius: 999px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.semester-pill .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 8px #10b981;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  padding: 4px 10px 4px 6px;
  border-radius: 999px;
  border: 1px solid transparent;
  transition: all 0.2s ease;
}

.user-trigger:hover {
  background: var(--bg-surface);
  border-color: var(--border-outer);
}

.u-avatar {
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-weight: 700;
  font-size: 13px;
  box-shadow: 0 4px 12px -2px var(--border-glow);
}

.u-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 6px;
}

.role-inline {
  font-size: 10.5px;
  font-weight: 600;
  color: var(--aura-primary);
  background: var(--el-color-primary-light-9);
  padding: 1px 6px;
  border-radius: 5px;
}

.u-code {
  font-size: 11px;
  color: var(--text-muted);
}

.u-caret {
  color: var(--text-subtle);
  font-size: 13px;
}

.pc-content {
  flex: 1;
  min-height: 0;
  padding: 22px 26px 32px;
  overflow-y: auto;
  overflow-x: hidden;
}

.pc-content.is-immersive {
  padding: 12px 16px 14px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* ==================== H5 移动端磨砂布局 ==================== */
.h5-shell {
  position: relative;
  min-height: 100vh;
  background: transparent;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  isolation: isolate;
}

.h5-topbar {
  position: sticky;
  top: 0;
  z-index: 90;
  height: 52px;
  background: var(--sidebar-bg);
  backdrop-filter: blur(18px);
  color: #ffffff;
  padding: 0 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.h5-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  font-weight: 600;
  font-size: 15px;
  cursor: pointer;
}

.h5-right-tools {
  display: flex;
  align-items: center;
  gap: 6px;
}

.h5-aura-cycle {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px 3px 6px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  background: rgba(255, 255, 255, 0.12);
  color: #f8fafc;
  cursor: pointer;
}

.h5-gem {
  width: 11px;
  height: 11px;
  border-radius: 50%;
}

.h5-sem-badge {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  color: #cbd5e1;
}

.h5-content {
  position: relative;
  z-index: 5;
  flex: 1;
  padding: 12px;
  overflow-x: hidden;
}

.h5-drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--bg-surface-strong);
  color: var(--text-primary);
}

.h5-drawer-user {
  background: var(--aura-banner-grad);
  color: #fff;
  padding: 22px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.h5-avatar {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: var(--aura-badge-grad);
  color: var(--aura-badge-text);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  overflow: hidden;
  flex-shrink: 0;
}

.h5-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.h5-u-name {
  font-size: 15px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 6px;
}

.h5-role {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.16);
  font-weight: 500;
}

.h5-u-id {
  font-size: 12px;
  color: #cbd5e1;
  margin-top: 2px;
}

.h5-nav-list {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}

.h5-nav-section {
  padding: 12px 16px 6px;
  font-size: 11px;
  color: var(--text-muted);
  font-weight: 600;
}

.h5-nav-item {
  padding: 11px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  color: var(--text-primary);
  cursor: pointer;
}

.h5-item-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.h5-chevron {
  color: var(--text-subtle);
  font-size: 13px;
}

.h5-nav-item.active {
  background: var(--el-color-primary-light-9);
  color: var(--aura-primary);
  font-weight: 600;
}

.stage-chip {
  font-size: 11px;
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--bg-subtle);
  color: var(--text-muted);
}

.h5-drawer-footer {
  padding: 14px 16px;
  border-top: 1px solid var(--border-outer);
}

/* ==================== 6大特色主题风格工坊抽屉样式 ==================== */
.theme-studio-body {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.ts-intro {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 14px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
}

.ts-intro strong {
  font-size: 14px;
  color: var(--text-primary);
}

.ts-intro p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--text-muted);
  line-height: 1.5;
}

.cycle-btn {
  flex-shrink: 0;
  padding: 7px 14px;
  border-radius: 999px;
  border: none;
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 6px 16px -4px var(--border-glow);
  transition: transform 0.2s ease;
}

.cycle-btn:hover {
  transform: translateY(-1px);
}

.theme-cards-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

@media (max-width: 560px) {
  .theme-cards-grid {
    grid-template-columns: 1fr;
  }
}

.theme-preview-card {
  border-radius: 16px;
  border: 1.5px solid var(--border-outer);
  background: var(--bg-surface);
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition:
    transform 0.24s cubic-bezier(0.16, 1, 0.3, 1),
    border-color 0.22s ease,
    box-shadow 0.24s ease;
}

.theme-preview-card:hover {
  transform: translateY(-3px);
  border-color: var(--aura-primary);
  box-shadow: var(--glass-shadow-hover);
}

.theme-preview-card.selected {
  border-color: var(--aura-primary);
  box-shadow:
    0 0 0 2px var(--el-color-primary-light-9),
    0 14px 32px -8px var(--border-glow);
}

/* 微缩窗口模拟器 */
.mini-window {
  position: relative;
  height: 108px;
  display: flex;
  padding: 8px;
  gap: 8px;
  border-bottom: 1px solid var(--border-outer);
}

.mw-sidebar {
  width: 38px;
  border-radius: 8px;
  padding: 7px 5px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.mw-logo {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  margin-bottom: 2px;
}

.mw-nav {
  height: 5px;
  border-radius: 3px;
  background: rgba(255, 255, 255, 0.16);
}

.mw-nav.active {
  opacity: 0.95;
}

.mw-workspace {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.mw-banner {
  height: 30px;
  border-radius: 8px;
  padding: 5px 8px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.mw-mode-chip {
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.1em;
  padding: 1px 6px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.35);
  color: #ffffff;
}

.mw-cards-row {
  flex: 1;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
}

.mw-card {
  border-radius: 8px;
  border: 1px solid;
  padding: 7px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.mw-card i {
  display: block;
  width: 18px;
  height: 6px;
  border-radius: 3px;
}

.mw-card em {
  display: block;
  width: 100%;
  height: 5px;
  border-radius: 3px;
}

.active-ribbon {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-size: 10.5px;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.25);
}

.tpc-meta {
  padding: 12px 14px 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tpc-head {
  display: flex;
  align-items: center;
  gap: 6px;
}

.tpc-seq {
  font-size: 11px;
  font-weight: 800;
  color: var(--aura-primary);
  opacity: 0.85;
}

.tpc-title {
  font-size: 13.5px;
  color: var(--text-primary);
}

.tpc-badge-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tpc-craft-badge {
  font-size: 10.5px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--el-color-primary-light-9);
  color: var(--aura-primary);
}

.tpc-swatches {
  display: flex;
  gap: 4px;
}

.tpc-swatches i {
  width: 11px;
  height: 11px;
  border-radius: 50%;
  border: 1px solid rgba(148, 163, 184, 0.35);
}

.tpc-desc {
  margin: 0;
  font-size: 11.5px;
  line-height: 1.55;
  color: var(--text-muted);
}
</style>
