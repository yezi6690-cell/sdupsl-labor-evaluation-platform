<template>
  <div class="login-page" :class="{ 'is-mobile': isMobile }" @mousemove="onStageMove">
    <!-- 动态流彩变色极光背景 + #226 光束建筑网格交互背景 -->
    <div class="aurora-stage" aria-hidden="true">
      <div class="a-orb orb-sapphire"></div>
      <div class="a-orb orb-gold"></div>
      <div class="a-orb orb-violet"></div>
    </div>
    <LucianGridBeamBg />

    <div class="login-glass-shell">
      <!-- 左侧深海磨砂玻璃品牌面板 -->
      <section class="brand-panel">
        <div class="brand-top">
          <div class="crest-row">
            <div class="crest-emblem">
              <svg viewBox="0 0 40 40" width="30" height="30" aria-hidden="true">
                <circle cx="20" cy="20" r="17.5" fill="none" stroke="currentColor" stroke-width="1.5" opacity="0.88" />
                <path d="M20 9.5v16M12.5 14h15M16.2 25.8h7.6" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" />
                <path d="M12.5 14l-2.3 5.2h4.6L12.5 14zM27.5 14l-2.3 5.2h4.6L27.5 14z" fill="currentColor" opacity="0.92" />
                <path d="M12 28.6c2.6-1.4 5.3-1.4 8 0 2.7-1.4 5.4-1.4 8 0" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" />
              </svg>
            </div>
            <div>
              <div class="univ-title">山东政法学院</div>
              <div class="univ-en">SHANDONG UNIVERSITY OF POLITICAL SCIENCE AND LAW</div>
            </div>
          </div>

          <div class="hero-kicker">DIGITAL LABOR &amp; PRACTICE PLATFORM</div>
          <h1 class="hero-heading">大学生劳动教育修养评价<br />与实践管理平台</h1>
          <p class="hero-desc">
            记录日常劳动点滴、服务社会法治实践、沉淀专业实习收获，构建贯穿大学全周期的数字化成长档案。
          </p>
        </div>

        <LucianGlowGrid v-if="!isMobile" class="pillar-grid">
          <div class="u228-c">
            <div class="u228-in pillar-card">
              <div class="pillar-kicker">01 · 实践纪实</div>
              <div class="pillar-title">校内外活动与多阶段图文记录</div>
            </div>
          </div>
          <div class="u228-c">
            <div class="u228-in pillar-card">
              <div class="pillar-kicker">02 · 评价归档</div>
              <div class="pillar-title">标准化手册与定版文档导出</div>
            </div>
          </div>
          <div class="u228-c">
            <div class="u228-in pillar-card">
              <div class="pillar-kicker">03 · 剧院回顾</div>
              <div class="pillar-title">多维画像与自动放映成长报告</div>
            </div>
          </div>
        </LucianGlowGrid>
      </section>

      <!-- 右侧晶透磨砂认证面板 -->
      <section class="form-panel">
        <div class="form-header">
          <span class="auth-badge">UNIFIED IDENTITY</span>
          <h2>统一身份认证</h2>
          <p>请使用校内学号、教职工号或管理员账号登录</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @submit.prevent="handleSubmit"
        >
          <el-form-item label="学号 / 工号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入学号或教职工号"
              clearable
              prefix-icon="User"
            />
          </el-form-item>

          <el-form-item label="登录密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码（首次登录默认为学号后 6 位）"
              prefix-icon="Lock"
              @keyup.enter="handleSubmit"
            />
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="submitting"
            @click="handleSubmit"
          >
            进入工作台
          </el-button>
        </el-form>

        <div class="realname-footnote">
          平台采用校内实名学工号准入制，师生账号由教务及各二级学院统一开通。
        </div>

        <!-- 磨砂流光快捷体验胶囊条 -->
        <div class="demo-strip">
          <div class="demo-strip-header" @click="showDemoAccounts = !showDemoAccounts">
            <span>快速填入体验账号</span>
            <span class="demo-toggle-link">{{ showDemoAccounts ? '收起' : '展开' }}</span>
          </div>
          <transition name="pill-fade">
            <div v-if="showDemoAccounts" class="demo-pill-list">
              <button
                v-for="acc in presetAccounts"
                :key="acc.username"
                type="button"
                class="demo-pill"
                :class="{ active: form.username === acc.username }"
                :title="acc.scopeHint"
                @click="applyPreset(acc.username, acc.password)"
              >
                <span class="dot" :class="acc.role.toLowerCase()"></span>
                <span>{{ acc.shortLabel }}</span>
              </button>
            </div>
          </transition>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import { notifySuccess } from '@/utils/http'
import LucianGridBeamBg from '@/components/LucianGridBeamBg.vue'
import LucianGlowGrid from '@/components/LucianGlowGrid.vue'

const { isMobile } = useViewport()
const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const showDemoAccounts = ref(true)

const form = reactive({
  username: '',
  password: ''
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入学号或工号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

const presetAccounts = [
  {
    role: 'STUDENT',
    shortLabel: '学生 · 王明远 (法学1班·93.5分满配)',
    username: '2024010101',
    password: 'Student@123',
    scopeHint: '2024级法学1班（已评分93.5·8枚徽章全亮·7幕剧院年度报告）'
  },
  {
    role: 'STUDENT',
    shortLabel: '学生 · 周怀瑾 (民商法1班·90.5分)',
    username: '2024020101',
    password: 'Student@123',
    scopeHint: '2024级民商法1班（已评分90.5·人民调解实习故事·8枚徽章全亮）'
  },
  {
    role: 'STUDENT',
    shortLabel: '学生 · 赵清荷 (退回修改·实操填报)',
    username: '2024010202',
    password: 'Student@123',
    scopeHint: '2024级法学2班（手册处于退回修改态，适合现场粘贴素材演示标点修复与提交）'
  },
  {
    role: 'STUDENT',
    shortLabel: '校友 · 陆景行 (毕业封存·只读保护)',
    username: '2022010101',
    password: 'Student@123',
    scopeHint: '2022级法学卓越1班（毕业封存期只读拦截+允许导出Word手册与年度报告）'
  },
  {
    role: 'TEACHER',
    shortLabel: '教师 · 张老师 (法学1/2班·待批2份)',
    username: 'T2026001',
    password: 'Teacher@123',
    scopeHint: '跨班绑定法学1班、法学2班（含林知夏、陈思源2份待分屏批阅手册）'
  },
  {
    role: 'TEACHER',
    shortLabel: '教师 · 李老师 (民商法1班·待批1份)',
    username: 'T2026002',
    password: 'Teacher@123',
    scopeHint: '仅绑定民商法1班（含苏婉宁待批阅手册，可验证跨班403数据隔离）'
  },
  {
    role: 'ADMIN',
    shortLabel: '管理员 · admin (全校管理与打包)',
    username: 'admin',
    password: 'Admin@123456',
    scopeHint: '全校组织架构、Excel导入、官网爬虫、活动动态表单发布与ZIP资料包导出'
  }
]

function onStageMove(ev: MouseEvent) {
  const el = ev.currentTarget as HTMLElement | null
  if (!el) return
  el.style.setProperty('--sx', `${ev.clientX}px`)
  el.style.setProperty('--sy', `${ev.clientY}px`)
}

function applyPreset(u: string, p: string) {
  form.username = u
  form.password = p
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    await authStore.login({
      username: form.username.trim(),
      password: form.password
    })
    notifySuccess(`欢迎回来，${authStore.profile?.realName || form.username}`)
    router.replace(authStore.defaultHomeRoute())
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  background: #050914;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  overflow: hidden;
  isolation: isolate;
}

.login-page::after {
  content: '';
  position: fixed;
  inset: 0;
  background: radial-gradient(
    520px circle at var(--sx, 50vw) var(--sy, 50vh),
    rgba(56, 189, 248, 0.09),
    transparent 65%
  );
  pointer-events: none;
  z-index: 1;
}

.aurora-stage {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 0;
}

.a-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(110px);
  opacity: 0.55;
}

.orb-sapphire {
  width: 580px;
  height: 580px;
  top: -140px;
  left: -100px;
  background: radial-gradient(circle, #2563eb, transparent 70%);
  animation: loginOrbA 14s ease-in-out infinite alternate;
}

.orb-gold {
  width: 480px;
  height: 480px;
  bottom: -140px;
  right: -60px;
  background: radial-gradient(circle, #d4a045, transparent 70%);
  animation: loginOrbB 18s ease-in-out infinite alternate;
}

.orb-violet {
  width: 500px;
  height: 500px;
  top: 25%;
  left: 42%;
  background: radial-gradient(circle, #7c3aed, transparent 70%);
  animation: loginOrbA 20s ease-in-out infinite alternate-reverse;
}

@keyframes loginOrbA {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
    filter: blur(110px) hue-rotate(0deg);
  }
  100% {
    transform: translate3d(60px, 40px, 0) scale(1.14);
    filter: blur(110px) hue-rotate(25deg);
  }
}

@keyframes loginOrbB {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(-50px, -35px, 0) scale(1.1);
  }
}

.stage-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: radial-gradient(circle at center, #000 35%, transparent 88%);
}

.login-glass-shell {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 980px;
  border-radius: 24px;
  overflow: hidden;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  background: rgba(13, 21, 39, 0.58);
  backdrop-filter: blur(28px) saturate(180%);
  -webkit-backdrop-filter: blur(28px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.14);
  box-shadow:
    0 32px 90px rgba(0, 0, 0, 0.62),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
  animation: shellAppear 0.65s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes shellAppear {
  from {
    opacity: 0;
    transform: translateY(22px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.brand-panel {
  background: linear-gradient(155deg, rgba(11, 23, 48, 0.78) 0%, rgba(18, 39, 78, 0.52) 100%);
  color: #ffffff;
  padding: 48px 44px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}

.crest-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 34px;
}

.crest-emblem {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: linear-gradient(135deg, #f5d37e, #b8862d);
  color: #0b1324;
  font-weight: 800;
  font-size: 14.5px;
  display: flex;
  align-items: center;
  justify-content: center;
  letter-spacing: 1px;
  box-shadow:
    0 0 26px rgba(245, 211, 126, 0.38),
    inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.univ-title {
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 1.2px;
}

.univ-en {
  font-size: 9px;
  color: #94a3b8;
  letter-spacing: 0.7px;
  margin-top: 2px;
}

.hero-kicker {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.18em;
  color: #7dd3fc;
  margin-bottom: 10px;
}

.hero-heading {
  font-size: 28px;
  line-height: 1.36;
  font-weight: 800;
  margin: 0 0 14px;
  background: linear-gradient(180deg, #ffffff 30%, #cbd5e1 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.hero-desc {
  font-size: 13.5px;
  color: #94a3b8;
  line-height: 1.75;
  margin: 0;
}

.pillar-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-top: 36px;
}

.pillar-card {
  padding: 13px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.09);
  backdrop-filter: blur(12px);
  transition: transform 0.22s ease, border-color 0.22s ease;
}

.pillar-card:hover {
  transform: translateY(-2px);
  border-color: rgba(245, 211, 126, 0.4);
}

.pillar-kicker {
  font-size: 10.5px;
  color: #f5d37e;
  font-weight: 700;
  margin-bottom: 5px;
}

.pillar-title {
  font-size: 12px;
  color: #e2e8f0;
  line-height: 1.45;
}

.form-panel {
  padding: 46px 42px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(24px);
  color: #0f172a;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.auth-badge {
  display: inline-block;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  color: #2563eb;
  background: rgba(37, 99, 235, 0.1);
  padding: 3px 9px;
  border-radius: 999px;
  margin-bottom: 8px;
}

.form-header h2 {
  margin: 0;
  font-size: 22px;
  color: #0f172a !important;
  font-weight: 800;
}

.form-header p {
  margin: 6px 0 24px;
  font-size: 13px;
  color: #64748b !important;
}

:deep(.form-panel .el-form-item__label) {
  color: #334155 !important;
  font-weight: 600;
}

:deep(.form-panel .el-input__wrapper) {
  background-color: #f8fafc !important;
  border-radius: 11px;
  box-shadow: 0 0 0 1px #e2e8f0 inset !important;
  transition: all 0.2s ease;
}

:deep(.form-panel .el-input__inner) {
  color: #0f172a !important;
}

:deep(.form-panel .el-input__wrapper.is-focus) {
  background-color: #ffffff !important;
  box-shadow:
    0 0 0 1.5px #2563eb inset,
    0 0 0 4px rgba(37, 99, 235, 0.12) !important;
}

.submit-btn {
  width: 100%;
  height: 46px;
  font-weight: 700;
  font-size: 15px;
  letter-spacing: 0.5px;
  margin-top: 6px;
}

.realname-footnote {
  margin-top: 14px;
  font-size: 12px;
  line-height: 1.6;
  color: #64748b;
}

.demo-strip {
  margin-top: 20px;
  padding-top: 15px;
  border-top: 1px solid #e2e8f0;
}

.demo-strip-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 600;
  color: #475569;
  cursor: pointer;
  user-select: none;
}

.demo-toggle-link {
  color: #2563eb;
}

.demo-pill-list {
  margin-top: 10px;
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.pill-fade-enter-active,
.pill-fade-leave-active {
  transition: all 0.22s ease;
}

.pill-fade-enter-from,
.pill-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.demo-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border-radius: 999px;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #334155;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.demo-pill:hover,
.demo-pill.active {
  border-color: #2563eb;
  background: #eff6ff;
  color: #1e3a8a;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.14);
}

.demo-pill .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.demo-pill .dot.student {
  background: #10b981;
}
.demo-pill .dot.teacher {
  background: #2563eb;
}
.demo-pill .dot.admin {
  background: #f59e0b;
}

.login-page.is-mobile {
  padding: 14px;
  align-items: flex-start;
}

.login-page.is-mobile .login-glass-shell {
  grid-template-columns: 1fr;
  border-radius: 18px;
}

.login-page.is-mobile .brand-panel {
  padding: 26px 22px;
}

.login-page.is-mobile .hero-heading {
  font-size: 21px;
}

.login-page.is-mobile .form-panel {
  padding: 26px 22px;
}
</style>
