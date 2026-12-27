<template>
  <div class="profile-workspace">
    <el-alert
      v-if="profile?.mustChangePwd === 1"
      type="warning"
      show-icon
      :closable="false"
      title="安全提醒：您当前使用的是初始密码，建议尽快在下方修改个人登录密码。"
    />

    <el-alert
      v-if="profile?.studentClass && profile.studentClass.lifecycleStatus !== 1"
      type="info"
      show-icon
      :closable="false"
      title="当前班级档案已进入毕业封存期，支持只读查阅与文档下载。"
    />

    <!-- 顶部全息流彩磨砂数字身份通行证 -->
    <section class="holo-pass-banner" @mousemove="onHoloMove">
      <div class="holo-aurora-bg" aria-hidden="true">
        <span class="h-blob b1"></span>
        <span class="h-blob b2"></span>
        <span class="h-blob b3"></span>
      </div>

      <div class="holo-pass-inner">
        <div class="pass-left">
          <div class="avatar-halo-wrap">
            <div class="avatar-ring"></div>
            <div class="big-avatar">
              <img v-if="profile?.avatarUrl" :src="profile.avatarUrl" alt="头像" />
              <span v-else>{{ profile?.realName?.slice(0, 1) || 'U' }}</span>
            </div>
          </div>

          <div class="pass-identity">
            <div class="pass-eyebrow">
              <span class="pass-chip">SDUPSL DIGITAL ARCHIVE</span>
              <span class="pass-role-pill">{{ profile?.roleLabel }}</span>
              <span
                v-if="profile?.studentClass"
                class="pass-status-pill"
                :class="{ archived: profile.studentClass.lifecycleStatus !== 1 }"
              >
                <i class="pulse-dot"></i>
                {{ profile.studentClass.lifecycleStatusLabel }}
              </span>
            </div>

            <h1 class="pass-name">{{ profile?.realName }}</h1>

            <div class="pass-meta-line tabular-nums">
              <span>学工号 {{ profile?.username }}</span>
              <span class="sep">·</span>
              <span>{{ profile?.deptName || '校级管理部门' }}</span>
              <template v-if="profile?.studentClass">
                <span class="sep">·</span>
                <span>{{ profile.studentClass.className }}</span>
              </template>
              <template v-if="profile?.currentSemester">
                <span class="sep">·</span>
                <span>{{ profile.currentSemester.semesterName }}</span>
              </template>
            </div>
          </div>
        </div>

        <!-- 学生专属：7年全周期档案流光轨 -->
        <div v-if="profile?.roleType === 'STUDENT' && profile.studentClass" class="lifecycle-glass-card">
          <div class="lgc-title">全周期劳动档案存证护航</div>
          <div class="lgc-track">
            <div class="lgc-bar-fill"></div>
            <div class="lgc-node done">
              <span class="n-dot"></span>
              <strong class="tabular-nums">{{ profile.studentClass.enrollYear }}</strong>
              <small>入学建档</small>
            </div>
            <div class="lgc-node current">
              <span class="n-dot live"></span>
              <strong class="tabular-nums">{{ profile.studentClass.graduationDate }}</strong>
              <small>预计毕业</small>
            </div>
            <div class="lgc-node future">
              <span class="n-dot"></span>
              <strong class="tabular-nums">{{ profile.studentClass.archiveExpireDate }}</strong>
              <small>封存期满</small>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 学生专属：#228 跨卡片光标联动发光边框快捷传送门 -->
    <LucianGlowGrid v-if="profile?.roleType === 'STUDENT'" class="portal-grid">
      <div
        v-for="p in studentPortals"
        :key="p.path"
        class="u228-c"
      >
        <button
          type="button"
          class="u228-in portal-card"
          :class="{ featured: p.featured }"
          @click="router.push(p.path)"
        >
          <div class="pc-top">
            <span class="pc-tag">{{ p.kicker }}</span>
            <span class="pc-arrow">→</span>
          </div>
          <div class="pc-title">{{ p.title }}</div>
          <div class="pc-desc">{{ p.desc }}</div>
        </button>
      </div>
    </LucianGlowGrid>

    <div class="grid-layout">
      <!-- 左侧：个人档案详情与头像 -->
      <section class="card archive-card">
        <div class="card-header">
          <h3>档案详细资料</h3>
          <span class="subtle-pill">实名认证已同步</span>
        </div>

        <div class="info-list">
          <div class="info-row">
            <span class="k">所属二级学院</span>
            <span class="v">{{ profile?.deptName || '校级管理部门' }}</span>
          </div>

          <template v-if="profile?.roleType === 'STUDENT' && profile.studentClass">
            <div class="info-row">
              <span class="k">行政班级与专业</span>
              <span class="v">
                {{ profile.studentClass.className }}（{{ profile.studentClass.majorName }}）
              </span>
            </div>
            <div class="info-row">
              <span class="k">入学与预计毕业日</span>
              <span class="v tabular-nums">
                {{ profile.studentClass.enrollYear }}级 · {{ profile.studentClass.graduationDate }}
              </span>
            </div>
            <div class="info-row">
              <span class="k">档案保留截止日</span>
              <span class="v highlight tabular-nums">{{ profile.studentClass.archiveExpireDate }}</span>
            </div>
          </template>

          <template v-if="profile?.roleType === 'TEACHER'">
            <div class="info-row">
              <span class="k">授权授课班级</span>
              <span class="v">{{ profile.allowedClasses?.length || 0 }} 个教学班次</span>
            </div>
          </template>

          <div class="info-row">
            <span class="k">联系电话</span>
            <div class="phone-edit">
              <el-input v-model="phoneInput" size="small" placeholder="输入手机号" style="width: 160px" />
              <el-button size="small" type="primary" :loading="savingProfile" @click="savePhone">
                保存
              </el-button>
            </div>
          </div>
        </div>

        <div class="avatar-uploader-box">
          <div class="sub-heading">更换个人头像</div>
          <SmartImageUploader
            v-model="avatarUrls"
            biz-type="avatar"
            :max-count="1"
            :max-edge="800"
            @processed="onAvatarUploaded"
          />
        </div>
      </section>

      <!-- 右侧：密码安全 + 可折叠图片画质检测 -->
      <div class="right-col">
        <section class="card">
          <div class="card-header">
            <h3>账户密码安全</h3>
          </div>
          <el-form label-position="top">
            <el-form-item label="当前密码">
              <el-input
                v-model="pwdForm.oldPassword"
                type="password"
                show-password
                placeholder="请输入当前密码"
              />
            </el-form-item>
            <el-form-item label="新密码（6~32 位）">
              <el-input
                v-model="pwdForm.newPassword"
                type="password"
                show-password
                placeholder="请输入新密码"
              />
            </el-form-item>
            <el-button type="primary" :loading="savingPwd" @click="submitPasswordChange">
              更新登录密码
            </el-button>
          </el-form>
        </section>

        <section class="card lab-card">
          <div class="card-header clickable" @click="showUploadDiag = !showUploadDiag">
            <div>
              <h3>照片正姿与无损画质压缩检测</h3>
              <p class="lab-sub">实时预览实拍大图的方向修正与体积优化对比</p>
            </div>
            <el-button link type="primary">{{ showUploadDiag ? '收起面板' : '展开检测' }}</el-button>
          </div>

          <transition name="expand-fade">
            <div v-if="showUploadDiag" class="diag-body">
              <SmartImageUploader
                v-model="labImageUrls"
                biz-type="practice_img"
                :max-count="5"
                @processed="recordLabMetric"
              />

              <div v-if="labLogs.length > 0" class="metric-table-box">
                <div class="sub-heading">优化结果明细</div>
                <el-table :data="labLogs" size="small" border>
                  <el-table-column prop="name" label="文件名" min-width="110" />
                  <el-table-column prop="orientationDesc" label="方向处理" min-width="120" />
                  <el-table-column prop="origText" label="原图大小" width="90" />
                  <el-table-column prop="compText" label="优化后" width="90" />
                  <el-table-column prop="savedText" label="缩减率" width="80" />
                  <el-table-column prop="resText" label="分辨率变化" min-width="140" />
                </el-table>
              </div>
            </div>
          </transition>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/api/sdupslApi'
import SmartImageUploader from '@/components/SmartImageUploader.vue'
import LucianGlowGrid from '@/components/LucianGlowGrid.vue'
import { useAuthStore } from '@/stores/authStore'
import { formatFileSize, type ProcessedImageResult } from '@/utils/exifImageProcessor'
import { notifySuccess } from '@/utils/http'

const router = useRouter()
const authStore = useAuthStore()
const profile = computed(() => authStore.profile)

const phoneInput = ref('')
const avatarUrls = ref<string[]>([])
const savingProfile = ref(false)
const showUploadDiag = ref(false)

const savingPwd = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: ''
})

const studentPortals = [
  {
    path: '/student/annual-report',
    kicker: 'AUTO-PLAY CINEMA',
    title: '年度成长剧院回顾',
    desc: '七幕自动放映 · 动态极光变色 · 全息成就徽章',
    featured: true
  },
  {
    path: '/student/handbook',
    kicker: 'EVALUATION',
    title: '劳动修养评价手册',
    desc: '四步在线编撰 · 一键导出标准排版 Word',
    featured: false
  },
  {
    path: '/student/logs',
    kicker: 'CHRONICLE',
    title: '平时实践过程记录',
    desc: '多阶段动态追加 · 自动统计字数与图片',
    featured: false
  },
  {
    path: '/student/activities',
    kicker: 'DISCOVER',
    title: '校内外实践活动中心',
    desc: '校内名额抢报 · 山政官网实践原文直达',
    featured: false
  }
]

interface LabMetricRow {
  name: string
  orientationDesc: string
  origText: string
  compText: string
  savedText: string
  resText: string
}

const labImageUrls = ref<string[]>([])
const labLogs = ref<LabMetricRow[]>([])

watch(
  profile,
  (val) => {
    phoneInput.value = val?.phone || ''
    avatarUrls.value = val?.avatarUrl ? [val.avatarUrl] : []
  },
  { immediate: true }
)

function onHoloMove(ev: MouseEvent) {
  const el = ev.currentTarget as HTMLElement | null
  if (!el) return
  const rect = el.getBoundingClientRect()
  el.style.setProperty('--hx', `${ev.clientX - rect.left}px`)
  el.style.setProperty('--hy', `${ev.clientY - rect.top}px`)
}

async function savePhone() {
  savingProfile.value = true
  try {
    await authApi.updateProfile({
      phone: phoneInput.value,
      avatarUrl: profile.value?.avatarUrl
    })
    await authStore.fetchMe()
    notifySuccess('联系电话已更新')
  } finally {
    savingProfile.value = false
  }
}

async function onAvatarUploaded(res: ProcessedImageResult & { remoteUrl: string }) {
  await authApi.updateProfile({
    phone: phoneInput.value,
    avatarUrl: res.remoteUrl
  })
  await authStore.fetchMe()
  notifySuccess('个人头像已更新')
}

async function submitPasswordChange() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) return
  savingPwd.value = true
  try {
    await authApi.changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    await authStore.fetchMe()
    notifySuccess('登录密码已更新')
  } finally {
    savingPwd.value = false
  }
}

function recordLabMetric(res: ProcessedImageResult & { remoteUrl: string }) {
  labLogs.value.unshift({
    name: res.file.name,
    orientationDesc: res.orientationDesc,
    origText: formatFileSize(res.originalSize),
    compText: formatFileSize(res.compressedSize),
    savedText: `${res.savedPercent}%`,
    resText: `${res.originalWidth}×${res.originalHeight} → ${res.outputWidth}×${res.outputHeight}`
  })
}
</script>

<style scoped>
.profile-workspace {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

/* ==================== 顶部全息流彩磨砂通行证 ==================== */
.holo-pass-banner {
  position: relative;
  border-radius: 20px;
  overflow: hidden;
  padding: 26px 28px;
  background: linear-gradient(135deg, #0b152b 0%, #142852 55%, #19244a 100%);
  color: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.14);
  box-shadow:
    0 20px 50px -12px rgba(10, 20, 44, 0.36),
    inset 0 1px 0 rgba(255, 255, 255, 0.22);
  isolation: isolate;
}

.holo-pass-banner::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(
    460px circle at var(--hx, 200px) var(--hy, 80px),
    rgba(125, 211, 252, 0.16),
    transparent 60%
  );
  pointer-events: none;
  z-index: 1;
}

.holo-aurora-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
  z-index: 0;
}

.h-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(55px);
  opacity: 0.55;
}

.h-blob.b1 {
  width: 280px;
  height: 280px;
  top: -100px;
  left: -40px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.65), transparent 70%);
  animation: blobSlide 12s ease-in-out infinite alternate;
}

.h-blob.b2 {
  width: 300px;
  height: 300px;
  bottom: -130px;
  right: 12%;
  background: radial-gradient(circle, rgba(232, 186, 90, 0.5), transparent 70%);
  animation: blobSlide 15s ease-in-out infinite alternate-reverse;
}

.h-blob.b3 {
  width: 240px;
  height: 240px;
  top: -70px;
  right: -40px;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.5), transparent 70%);
}

@keyframes blobSlide {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(38px, 18px, 0) scale(1.12);
  }
}

.holo-pass-inner {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 22px;
}

.pass-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.avatar-halo-wrap {
  position: relative;
  width: 76px;
  height: 76px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.avatar-ring {
  position: absolute;
  inset: -3px;
  border-radius: 50%;
  background: conic-gradient(from 0deg, #38bdf8, #f3ce7a, #a855f7, #38bdf8);
  animation: spinSlow 9s linear infinite;
  opacity: 0.85;
}

@keyframes spinSlow {
  to {
    transform: rotate(360deg);
  }
}

.big-avatar {
  position: relative;
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, #163a70, #2563eb);
  border: 3px solid #0e1c38;
  color: #ffffff;
  font-size: 26px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.big-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.pass-eyebrow {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.pass-chip {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.14em;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #e2e8f0;
}

.pass-role-pill {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(243, 206, 122, 0.18);
  border: 1px solid rgba(243, 206, 122, 0.4);
  color: #fde68a;
}

.pass-status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  padding: 2px 10px;
  border-radius: 999px;
  background: rgba(16, 185, 129, 0.16);
  border: 1px solid rgba(52, 211, 153, 0.35);
  color: #a7f3d0;
}

.pass-status-pill .pulse-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 8px #34d399;
}

.pass-name {
  margin: 0;
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.01em;
  color: #ffffff !important;
}

.pass-meta-line {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13px;
  color: #cbd5e1;
}

.pass-meta-line .sep {
  color: rgba(255, 255, 255, 0.28);
}

/* 7年生命周期磨砂小卡 */
.lifecycle-glass-card {
  min-width: 320px;
  padding: 14px 18px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(18px);
  border: 1px solid rgba(255, 255, 255, 0.14);
}

.lgc-title {
  font-size: 11.5px;
  font-weight: 600;
  color: #cbd5e1;
  margin-bottom: 12px;
}

.lgc-track {
  position: relative;
  display: flex;
  justify-content: space-between;
  gap: 18px;
}

.lgc-track::before {
  content: '';
  position: absolute;
  top: 5px;
  left: 12px;
  right: 12px;
  height: 2px;
  background: rgba(255, 255, 255, 0.16);
}

.lgc-bar-fill {
  position: absolute;
  top: 5px;
  left: 12px;
  width: 52%;
  height: 2px;
  background: linear-gradient(90deg, #38bdf8, #f3ce7a);
  box-shadow: 0 0 10px rgba(56, 189, 248, 0.7);
}

.lgc-node {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
}

.lgc-node .n-dot {
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: #334155;
  border: 2px solid rgba(255, 255, 255, 0.5);
}

.lgc-node.done .n-dot {
  background: #38bdf8;
  border-color: #bae6fd;
}

.lgc-node.current .n-dot.live {
  background: #f3ce7a;
  border-color: #ffffff;
  box-shadow: 0 0 12px #f3ce7a;
}

.lgc-node strong {
  font-size: 12px;
  color: #f8fafc !important;
  margin-top: 2px;
}

.lgc-node small {
  font-size: 10.5px;
  color: #94a3b8;
}

/* ==================== 学生流光快捷传送门 ==================== */
.portal-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

@media (max-width: 1080px) {
  .portal-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .portal-grid {
    grid-template-columns: 1fr;
  }
}

.portal-card {
  width: 100%;
  height: 100%;
  text-align: left;
  padding: 18px 20px;
  border-radius: 15.5px;
  border: none;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.portal-card.featured {
  background: linear-gradient(135deg, #111c38 0%, #1d2b53 55%, #2a1f4d 100%);
  border-color: rgba(243, 206, 122, 0.42);
  color: #ffffff;
  box-shadow: 0 14px 34px -8px rgba(30, 41, 89, 0.42);
}

.portal-card.featured:hover {
  border-color: #f3ce7a;
  box-shadow: 0 18px 42px -8px rgba(243, 206, 122, 0.35);
}

.pc-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.pc-tag {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: var(--aura-primary);
}

.portal-card.featured .pc-tag {
  color: #f3ce7a;
}

.pc-arrow {
  font-size: 15px;
  color: var(--text-subtle);
  transition: transform 0.24s cubic-bezier(0.16, 1, 0.3, 1), color 0.2s ease;
}

.portal-card:hover .pc-arrow {
  transform: translateX(5px);
  color: var(--aura-primary);
}

.portal-card.featured .pc-arrow,
.portal-card.featured:hover .pc-arrow {
  color: #fde68a;
}

.pc-title {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--text-primary);
}

.portal-card.featured .pc-title {
  color: #ffffff;
}

.pc-desc {
  font-size: 12px;
  color: var(--text-muted);
  line-height: 1.45;
}

.portal-card.featured .pc-desc {
  color: #cbd5e1;
}

/* ==================== 下方双栏磨砂卡片 ==================== */
.grid-layout {
  display: grid;
  grid-template-columns: 1fr 1.1fr;
  gap: 18px;
  align-items: start;
}

@media (max-width: 960px) {
  .grid-layout {
    grid-template-columns: 1fr;
  }
}

.right-col {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.card {
  padding: 22px 24px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.card-header.clickable {
  cursor: pointer;
  margin-bottom: 0;
}

.card-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.subtle-pill {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--el-color-primary-light-9);
  color: var(--aura-primary);
}

.lab-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--text-muted);
}

.diag-body {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--border-outer);
}

.expand-fade-enter-active,
.expand-fade-leave-active {
  transition: all 0.28s cubic-bezier(0.16, 1, 0.3, 1);
}

.expand-fade-enter-from,
.expand-fade-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 13px;
  padding: 4px 0 18px;
}

.info-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 13.5px;
}

.info-row .k {
  color: var(--text-muted);
}

.info-row .v {
  color: var(--text-primary);
  font-weight: 500;
}

.info-row .v.highlight {
  color: var(--aura-primary);
  font-weight: 700;
}

.phone-edit {
  display: flex;
  gap: 6px;
}

.avatar-uploader-box {
  border-top: 1px solid var(--border-outer);
  padding-top: 16px;
}

.sub-heading {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: 10px;
}

.metric-table-box {
  margin-top: 14px;
}
</style>
