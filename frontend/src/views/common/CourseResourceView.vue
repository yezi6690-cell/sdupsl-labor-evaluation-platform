<template>
  <div class="resource-page">
    <!-- 顶部筛选与发布控制栏 -->
    <div class="top-bar">
      <div class="bar-left">
        <el-select v-model="selectedSemester" style="width: 210px" @change="onSemesterChange">
          <el-option
            v-for="s in semesters"
            :key="s.semesterCode"
            :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
            :value="s.semesterCode"
          />
        </el-select>

        <el-select
          v-if="isTeacherOrAdmin"
          v-model="filterClassId"
          placeholder="全部授课班级"
          clearable
          style="width: 190px"
          @change="loadResources"
        >
          <el-option
            v-for="c in selectableClasses"
            :key="c.id"
            :label="c.name"
            :value="c.id"
          />
        </el-select>

        <LucianSlidingTabs
          v-model="filterResType"
          :items="resTypeTabItems"
          aria-label="教学资源类型筛选"
          @change="loadResources"
        />
      </div>

      <div class="bar-right">
        <div v-if="!isTeacherOrAdmin" class="stu-stat-chip tabular-nums">
          本学期已学 <strong>{{ learnedCountStudent }}</strong> / {{ resources.length }}
        </div>
        <el-button v-if="isTeacherOrAdmin" type="primary" @click="openCreateDialog">
          发布课程资源
        </el-button>
      </div>
    </div>

    <!-- 资源卡片流 -->
    <div v-loading="loading" class="resource-grid">
      <el-empty v-if="!loading && resources.length === 0" description="当前学期暂未发布实践教学资源" />

      <div v-for="res in resources" :key="res.id" class="res-card">
        <div class="res-head">
          <div class="res-badges">
            <el-tag :type="res.resType === 'VIDEO_LINK' ? 'warning' : 'primary'" effect="plain" size="small">
              {{ res.resType === 'VIDEO_LINK' ? '在线视频' : `${(res.fileExt || '文档').toUpperCase()} 课件` }}
            </el-tag>
            <el-tag :type="res.isRequired === 1 ? 'danger' : 'info'" size="small" plain>
              {{ res.isRequired === 1 ? '必修' : '选修' }}
            </el-tag>
            <el-tag v-if="!isTeacherOrAdmin" :type="res.learned ? 'success' : 'info'" size="small">
              {{ res.learned ? `已学 (${res.myViewTimes || 1}次)` : '待学习' }}
            </el-tag>
            <el-tag v-if="isTeacherOrAdmin && res.status === 0" type="info" size="small">已下架</el-tag>
          </div>
          <span class="res-views tabular-nums">{{ res.viewCount }} 人次学习</span>
        </div>

        <h3 class="res-title">{{ res.title }}</h3>
        <p class="res-desc">{{ res.description || '任课教师未填写补充导读说明。' }}</p>

        <div class="res-meta">
          <span>发布教师：<strong>{{ res.teacherName }}</strong></span>
          <span v-if="res.resType === 'FILE' && res.fileSize">文件大小：{{ formatFileSize(res.fileSize) }}</span>
          <span>面向班级：{{ res.targetClassNames.join('、') || '—' }}</span>
        </div>

        <!-- 教师端完成度进度条 -->
        <div v-if="isTeacherOrAdmin" class="teacher-progress-bar">
          <div class="tp-text">
            <span>班级学习进度</span>
            <strong>{{ res.learnedStudentCount ?? 0 }} / {{ res.totalTargetStudents ?? 0 }} 人</strong>
          </div>
          <el-progress
            :percentage="calcPercent(res.learnedStudentCount, res.totalTargetStudents)"
            :stroke-width="7"
            :show-text="false"
          />
        </div>

        <div class="res-actions">
          <template v-if="!isTeacherOrAdmin">
            <el-button
              v-if="res.resType === 'VIDEO_LINK'"
              type="primary"
              size="small"
              @click="openStudentVideo(res)"
            >
              前往观看课程
            </el-button>
            <el-button
              v-else
              type="primary"
              size="small"
              @click="openStudentCourseware(res)"
            >
              在线阅读课件
            </el-button>
          </template>

          <template v-else>
            <el-button size="small" type="primary" plain @click="openProgressDrawer(res)">
              学习进度
            </el-button>
            <el-button size="small" plain @click="openPreviewForTeacher(res)">
              {{ res.resType === 'VIDEO_LINK' ? '打开链接' : '预览课件' }}
            </el-button>
            <el-button size="small" plain @click="openEditDialog(res)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="handleDelete(res)">删除</el-button>
          </template>
        </div>
      </div>
    </div>

    <!-- ==================== 教师发布/编辑教学资源弹窗 ==================== -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑实践教学资源' : '发布实践教学资源'"
      :width="isMobile ? '95%' : '580px'"
    >
      <el-form label-position="top">
        <el-form-item label="资源类型" required>
          <el-radio-group v-model="form.resType">
            <el-radio value="VIDEO_LINK" border>在线课程链接</el-radio>
            <el-radio value="FILE" border>文档课件 (PDF / PPT / Word)</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="资源标题" required>
          <el-input v-model="form.title" placeholder="例如：智慧树劳动教育专题导学 / 评价手册填写指南" />
        </el-form-item>

        <el-form-item v-if="form.resType === 'VIDEO_LINK'" label="在线课程网址" required>
          <el-input v-model="form.url" placeholder="https://www.zhihuishu.com/..." />
        </el-form-item>

        <el-form-item v-else label="课件文件（支持 PDF / Word / PPT，50MB 以内）" required>
          <div class="upload-courseware-box">
            <input
              ref="fileInputRef"
              type="file"
              accept=".pdf,.doc,.docx,.ppt,.pptx"
              style="display: none"
              @change="handleCoursewareFileChange"
            />
            <el-button type="primary" plain :loading="uploadingFile" @click="triggerFileChoose">
              {{ uploadingFile ? '正在上传...' : '选择本地文件' }}
            </el-button>
            <span v-if="form.url" class="uploaded-file-pill">
              已上传 {{ (form.fileExt || '').toUpperCase() }} · {{ formatFileSize(form.fileSize) }}
            </span>
          </div>
          <el-input
            v-model="form.url"
            size="small"
            style="margin-top: 8px"
            placeholder="上传后自动回填课件地址，也可直接粘贴文档链接"
          />
        </el-form-item>

        <el-form-item label="面向授课班级" required>
          <el-select v-model="form.targetClassIds" multiple style="width: 100%" placeholder="请选择可见班级">
            <el-option
              v-for="c in selectableClasses"
              :key="c.id"
              :label="c.name"
              :value="c.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="学习导读说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="填写学习重点与思考引导语..." />
        </el-form-item>

        <div class="inline-row">
          <el-form-item label="修读属性">
            <el-radio-group v-model="form.isRequired">
              <el-radio :value="1">必修参看</el-radio>
              <el-radio :value="0">选修拓展</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="发布状态">
            <el-radio-group v-model="form.status">
              <el-radio :value="1">公开展示</el-radio>
              <el-radio :value="0">暂存下架</el-radio>
            </el-radio-group>
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitResourceForm">保存并发布</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 教师端：学生学习进度统计抽屉 ==================== -->
    <el-drawer
      v-model="progressDrawerVisible"
      :title="`学习进度统计 — ${progressData?.resourceTitle || ''}`"
      :size="isMobile ? '96%' : '620px'"
    >
      <div v-if="progressData" v-loading="loadingProgress" class="progress-body">
        <div class="prog-kpi-row">
          <div class="pk-box">
            <span>覆盖总人数</span>
            <strong>{{ progressData.totalTargetStudents }}</strong>
          </div>
          <div class="pk-box green">
            <span>已参看人数</span>
            <strong>{{ progressData.learnedCount }}</strong>
          </div>
          <div class="pk-box amber">
            <span>未参看人数</span>
            <strong>{{ progressData.unlearnedCount }}</strong>
          </div>
          <div class="pk-box blue">
            <span>整体完成率</span>
            <strong>{{ progressData.completionRate }}%</strong>
          </div>
        </div>

        <div v-if="progressData.classStats.length" class="class-stat-list">
          <h4>各班完成情况</h4>
          <div v-for="cs in progressData.classStats" :key="cs.classId" class="cs-row">
            <div class="cs-top">
              <span>{{ cs.className }}</span>
              <strong>{{ cs.learnedStudents }} / {{ cs.totalStudents }} 人 ({{ cs.completionRate }}%)</strong>
            </div>
            <el-progress :percentage="cs.completionRate" :stroke-width="6" :show-text="false" />
          </div>
        </div>

        <el-tabs v-model="progressTab">
          <el-tab-pane :label="`未参看学生 (${progressData.unlearnedCount})`" name="unlearned">
            <el-empty v-if="progressData.unlearnedStudents.length === 0" description="全部学生均已完成学习！" />
            <el-table v-else :data="progressData.unlearnedStudents" size="small" border>
              <el-table-column prop="username" label="学号" width="120" />
              <el-table-column prop="realName" label="姓名" width="95" />
              <el-table-column prop="className" label="所属班级" />
            </el-table>
          </el-tab-pane>
          <el-tab-pane :label="`已参看学生 (${progressData.learnedCount})`" name="learned">
            <el-empty v-if="progressData.learnedStudents.length === 0" description="暂无学习打卡记录" />
            <el-table v-else :data="progressData.learnedStudents" size="small" border>
              <el-table-column prop="username" label="学号" width="115" />
              <el-table-column prop="realName" label="姓名" width="85" />
              <el-table-column prop="className" label="班级" min-width="115" />
              <el-table-column prop="viewTimes" label="次数" width="60" align="center" />
              <el-table-column prop="lastLearnedAt" label="最近学习时间" min-width="145" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-drawer>

    <!-- ==================== 双模课件在线阅读器弹窗（原生 PDF + kkFileView 优雅降级） ==================== -->
    <el-dialog
      v-model="viewerVisible"
      :title="`课件在线阅读 — ${viewerRes?.title || ''}`"
      :width="isMobile ? '98%' : '900px'"
      top="4vh"
      destroy-on-close
    >
      <div v-if="viewerRes" class="viewer-wrap">
        <div class="viewer-toolbar">
          <div class="vt-left">
            <el-tag size="small" effect="dark">{{ (viewerRes.fileExt || 'DOC').toUpperCase() }}</el-tag>
            <span class="vt-meta">{{ viewerRes.teacherName }} 发布 · {{ formatFileSize(viewerRes.fileSize) }}</span>
          </div>
          <div class="vt-right">
            <el-button
              v-if="viewerRes.fileExt !== 'pdf'"
              size="small"
              :type="useKkPreview ? 'warning' : 'primary'"
              plain
              @click="useKkPreview = !useKkPreview"
            >
              {{ useKkPreview ? '切换为离线安全详情卡' : '尝试 kkFileView 在线预览' }}
            </el-button>
            <el-button size="small" type="primary" @click="openRawUrl(viewerRes.url)">
              新窗口打开 / 下载原件
            </el-button>
          </div>
        </div>

        <!-- 模式 1：PDF 浏览器原生内嵌阅读器 -->
        <div v-if="viewerRes.fileExt === 'pdf'" class="iframe-container">
          <iframe :src="viewerRes.url" class="doc-iframe" title="PDF 在线阅读器" />
          <p class="fallback-note">
            如浏览器拦截内嵌视图，可点击右上方【新窗口打开 / 下载原件】直接查阅。
          </p>
        </div>

        <!-- 模式 2：Office (PPT/Word) kkFileView 预览模式 -->
        <div v-else-if="useKkPreview" class="iframe-container">
          <iframe :src="buildKkFileViewUrl(viewerRes.url)" class="doc-iframe" title="文档在线预览" />
          <p class="fallback-note">
            当前正在通过在线转换服务预览；若预览服务未启用，可切换为详情卡或直接下载原件。
          </p>
        </div>

        <!-- 模式 3：优雅降级文件详情卡 -->
        <div v-else class="graceful-fallback-card">
          <div class="gfc-icon"><el-icon :size="38"><Document /></el-icon></div>
          <h3>{{ viewerRes.title }}</h3>
          <p class="gfc-desc">{{ viewerRes.description || '点击下方按钮下载并在本地办公软件中阅读，或启用在线预览。' }}</p>
          <div class="gfc-meta">
            <span>格式：{{ (viewerRes.fileExt || '').toUpperCase() }}</span>
            <span>大小：{{ formatFileSize(viewerRes.fileSize) }}</span>
            <span>已记录学习进度</span>
          </div>
          <div class="gfc-actions">
            <el-button type="primary" @click="openRawUrl(viewerRes.url)">下载课件原件</el-button>
            <el-button plain @click="useKkPreview = true">在线转换预览</el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, courseResourceApi, fileApi, teacherApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { CourseResourceItem, ResourceProgressData, ResourceType } from '@/types/api'
import { notifySuccess } from '@/utils/http'
import LucianSlidingTabs, { type LucianTabOption } from '@/components/LucianSlidingTabs.vue'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const kkFileViewBase = (import.meta.env.VITE_KKFILEVIEW_URL as string | undefined) || 'http://localhost:8012'

const isTeacherOrAdmin = computed(() => authStore.roleType === 'TEACHER' || authStore.roleType === 'ADMIN')
const semesters = computed(() => authStore.profile?.allSemesters || [])

const selectedSemester = ref('')
const filterClassId = ref<number | undefined>(undefined)
const filterResType = ref('')
const resTypeTabItems: LucianTabOption<string | number>[] = [
  { value: '', label: '全部资源' },
  { value: 'VIDEO_LINK', label: '在线视频课程' },
  { value: 'FILE', label: '教学课件' }
]
const loading = ref(false)
const resources = ref<CourseResourceItem[]>([])
const selectableClasses = ref<Array<{ id: number; name: string }>>([])

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const uploadingFile = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)

const form = reactive({
  resType: 'VIDEO_LINK' as ResourceType,
  title: '',
  description: '',
  url: '',
  fileExt: '',
  fileSize: 0,
  targetClassIds: [] as number[],
  isRequired: 1,
  status: 1
})

const progressDrawerVisible = ref(false)
const loadingProgress = ref(false)
const progressData = ref<ResourceProgressData | null>(null)
const progressTab = ref('unlearned')

const viewerVisible = ref(false)
const viewerRes = ref<CourseResourceItem | null>(null)
const useKkPreview = ref(false)

const learnedCountStudent = computed(() => resources.value.filter((r) => r.learned).length)

onMounted(async () => {
  selectedSemester.value =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadSelectableClasses()
  await loadResources()
})

async function onSemesterChange() {
  filterClassId.value = undefined
  await loadSelectableClasses()
  await loadResources()
}

async function loadSelectableClasses() {
  if (!isTeacherOrAdmin.value) return
  try {
    if (authStore.roleType === 'ADMIN') {
      const all = await adminApi.listClasses()
      selectableClasses.value = all.map((c) => ({ id: c.id, name: c.className }))
    } else {
      const mine = await teacherApi.getMyClasses(selectedSemester.value)
      selectableClasses.value = mine.map((c) => ({ id: c.classId, name: `${c.className} (${c.studentCount}人)` }))
    }
  } catch {
    selectableClasses.value = []
  }
}

async function loadResources() {
  loading.value = true
  try {
    if (isTeacherOrAdmin.value) {
      resources.value = await courseResourceApi.listTeacherResources({
        semesterCode: selectedSemester.value,
        classId: filterClassId.value,
        resType: filterResType.value || undefined
      })
    } else {
      resources.value = await courseResourceApi.listStudentResources({
        semesterCode: selectedSemester.value,
        resType: filterResType.value || undefined
      })
    }
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  form.resType = 'VIDEO_LINK'
  form.title = ''
  form.description = ''
  form.url = ''
  form.fileExt = ''
  form.fileSize = 0
  form.targetClassIds = selectableClasses.value.map((c) => c.id)
  form.isRequired = 1
  form.status = 1
  dialogVisible.value = true
}

function openEditDialog(res: CourseResourceItem) {
  editingId.value = res.id
  form.resType = res.resType
  form.title = res.title
  form.description = res.description || ''
  form.url = res.url
  form.fileExt = res.fileExt || ''
  form.fileSize = res.fileSize || 0
  form.targetClassIds = [...res.targetClassIds]
  form.isRequired = res.isRequired
  form.status = res.status
  dialogVisible.value = true
}

function triggerFileChoose() {
  fileInputRef.value?.click()
}

async function handleCoursewareFileChange(ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploadingFile.value = true
  try {
    const uploaded = await fileApi.upload(file, 'courseware')
    form.url = uploaded.url
    form.fileExt = uploaded.ext
    form.fileSize = uploaded.size
    if (!form.title.trim()) {
      form.title = uploaded.originalFilename
    }
    notifySuccess('课件文件上传成功')
  } finally {
    uploadingFile.value = false
    input.value = ''
  }
}

async function submitResourceForm() {
  if (!form.title.trim() || !form.url.trim()) {
    ElMessage.warning('请完整填写资源标题和链接/课件地址')
    return
  }
  if (!form.targetClassIds.length) {
    ElMessage.warning('请至少选择一个目标授课班级')
    return
  }
  saving.value = true
  try {
    const payload = {
      semesterCode: selectedSemester.value,
      resType: form.resType,
      title: form.title.trim(),
      description: form.description.trim() || null,
      url: form.url.trim(),
      fileExt: form.resType === 'FILE' ? form.fileExt || undefined : null,
      fileSize: form.resType === 'FILE' ? form.fileSize : 0,
      targetClassIds: form.targetClassIds,
      isRequired: form.isRequired,
      status: form.status
    }
    if (editingId.value) {
      await courseResourceApi.updateResource(editingId.value, payload)
      notifySuccess('教学资源已更新')
    } else {
      await courseResourceApi.createResource(payload)
      notifySuccess('教学资源发布成功')
    }
    dialogVisible.value = false
    await loadResources()
  } finally {
    saving.value = false
  }
}

async function handleDelete(res: CourseResourceItem) {
  await ElMessageBox.confirm(`确定删除教学资源《${res.title}》吗？`, '删除确认', { type: 'warning' })
  await courseResourceApi.deleteResource(res.id)
  notifySuccess('资源已删除')
  await loadResources()
}

async function openProgressDrawer(res: CourseResourceItem) {
  progressDrawerVisible.value = true
  progressTab.value = 'unlearned'
  loadingProgress.value = true
  try {
    progressData.value = await courseResourceApi.getProgress(res.id)
  } finally {
    loadingProgress.value = false
  }
}

async function openStudentVideo(res: CourseResourceItem) {
  try {
    const updated = await courseResourceApi.recordLearn(res.id)
    replaceResource(updated)
    notifySuccess('已记录学习打卡，正在打开外部课程页面')
  } finally {
    window.open(res.url, '_blank', 'noopener,noreferrer')
  }
}

async function openStudentCourseware(res: CourseResourceItem) {
  try {
    const updated = await courseResourceApi.recordLearn(res.id)
    replaceResource(updated)
    viewerRes.value = updated
  } catch {
    viewerRes.value = res
  }
  useKkPreview.value = Boolean(import.meta.env.VITE_KKFILEVIEW_URL) && res.fileExt !== 'pdf'
  viewerVisible.value = true
}

function openPreviewForTeacher(res: CourseResourceItem) {
  if (res.resType === 'VIDEO_LINK') {
    window.open(res.url, '_blank', 'noopener,noreferrer')
    return
  }
  viewerRes.value = res
  useKkPreview.value = Boolean(import.meta.env.VITE_KKFILEVIEW_URL) && res.fileExt !== 'pdf'
  viewerVisible.value = true
}

function replaceResource(updated: CourseResourceItem) {
  const idx = resources.value.findIndex((item) => item.id === updated.id)
  if (idx >= 0) {
    resources.value[idx] = updated
  }
}

function buildKkFileViewUrl(fileUrl: string): string {
  const fullUrl =
    fileUrl.startsWith('http://') || fileUrl.startsWith('https://')
      ? fileUrl
      : `${window.location.origin}${fileUrl.startsWith('/') ? '' : '/'}${fileUrl}`
  const bytes = new TextEncoder().encode(fullUrl)
  let binary = ''
  bytes.forEach((b) => {
    binary += String.fromCharCode(b)
  })
  const b64 = btoa(binary)
  const base = kkFileViewBase.replace(/\/$/, '')
  return `${base}/onlinePreview?url=${encodeURIComponent(b64)}`
}

function openRawUrl(url: string) {
  window.open(url, '_blank', 'noopener,noreferrer')
}

function calcPercent(done?: number, total?: number): number {
  if (!total || total <= 0) return 0
  return Math.min(100, Math.round(((done || 0) * 100) / total))
}

function formatFileSize(bytes?: number): string {
  if (!bytes || bytes <= 0) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}
</script>

<style scoped>
.resource-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.top-bar {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 14px 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.bar-left {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.stu-stat-chip {
  font-size: 13px;
  color: var(--text-primary);
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  padding: 6px 13px;
  border-radius: 999px;
}

.stu-stat-chip strong {
  color: var(--aura-primary);
}

.resource-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 14px;
}

.res-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.res-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.res-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.res-views {
  font-size: 12px;
  color: var(--text-muted);
  white-space: nowrap;
}

.res-title {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
  line-height: 1.4;
}

.res-desc {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
  flex: 1;
}

.res-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: var(--text-muted);
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 8px 10px;
  border-radius: 8px;
}

.teacher-progress-bar {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.tp-text {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-secondary);
}

.res-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-dashed);
}

.upload-courseware-box {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.uploaded-file-pill {
  font-size: 12px;
  color: var(--status-ok-text);
  background: var(--status-ok-bg);
  border: 1px solid var(--status-ok-border);
  padding: 4px 10px;
  border-radius: 999px;
}

.inline-row {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}

.progress-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.prog-kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.pk-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 10px;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.pk-box span {
  font-size: 12px;
  color: var(--text-muted);
}

.pk-box strong {
  font-size: 20px;
  color: var(--text-primary);
}

.pk-box.green strong {
  color: var(--status-ok-text);
}
.pk-box.amber strong {
  color: var(--status-warn-text);
}
.pk-box.blue strong {
  color: var(--aura-primary);
}

.class-stat-list h4 {
  margin: 0 0 8px;
  font-size: 14px;
  color: var(--text-primary);
}

.cs-row {
  margin-bottom: 10px;
}

.cs-top {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.viewer-wrap {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.viewer-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--border-outer);
}

.vt-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.vt-meta {
  font-size: 13px;
  color: var(--text-secondary);
}

.vt-right {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.doc-iframe {
  width: 100%;
  height: 62vh;
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  background: var(--bg-subtle);
}

.fallback-note {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--text-muted);
}

.graceful-fallback-card {
  border: 1px dashed var(--border-outer);
  background: var(--bg-subtle);
  border-radius: 14px;
  padding: 36px 24px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.gfc-icon {
  font-size: 46px;
}

.graceful-fallback-card h3 {
  margin: 0;
  color: var(--text-primary);
}

.gfc-desc {
  margin: 0;
  max-width: 520px;
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.6;
}

.gfc-meta {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--text-muted);
}

.gfc-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 6px;
}

@media (max-width: 640px) {
  .resource-grid {
    grid-template-columns: 1fr;
  }
  .prog-kpi-row {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
