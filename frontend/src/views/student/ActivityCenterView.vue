<template>
  <div class="activity-center-page">
    <!-- #416 果冻拉伸滑块标签切换栏 -->
    <div class="act-tabs-header">
      <LucianSlidingTabs
        v-model="activeTab"
        :items="activityTabItems"
        aria-label="实践活动模式切换"
        @change="onSlidingTabChange"
      />
    </div>

    <!-- Tab 1: 校内招募报名（模式B，学生专属） -->
    <section v-if="isStudent && activeTab === 'internal'" class="act-pane" :class="tabSlideClass">
        <div class="panel-card">
          <div class="filter-bar">
            <el-select
              v-model="internalFilters.laborType"
              placeholder="全部劳动分类"
              clearable
              style="width: 150px"
              @change="loadInternalEvents"
            >
              <el-option label="日常劳动" value="DAILY" />
              <el-option label="服务劳动" value="SERVICE" />
              <el-option label="专业劳动" value="PRO" />
            </el-select>
            <el-input
              v-model="internalFilters.keyword"
              placeholder="搜索活动名称或地点..."
              clearable
              style="width: 230px"
              @keyup.enter="loadInternalEvents"
              @clear="loadInternalEvents"
            />
            <el-button type="primary" @click="loadInternalEvents">刷新活动</el-button>
          </div>

          <div v-loading="loadingInternal" class="event-grid">
            <div v-for="ev in internalEvents" :key="ev.id" class="event-card">
              <div class="ev-head">
                <el-tag :type="laborTagType(ev.laborType)" size="small" effect="dark">
                  {{ ev.laborTypeLabel }}
                </el-tag>
                <span class="ev-scope">
                  {{ ev.scopeClassIds?.length ? '限定班级定向招募' : '全校开放报名' }}
                </span>
              </div>

              <h3 class="ev-title">{{ ev.title }}</h3>
              <p class="ev-desc">{{ ev.description }}</p>

              <div class="ev-meta-box">
                <div><strong>时间：</strong>{{ formatTimeRange(ev.eventStartTime, ev.eventEndTime) }}</div>
                <div><strong>地点：</strong>{{ ev.location }}</div>
                <div><strong>报名截止：</strong>{{ ev.signupDeadline }}</div>
              </div>

              <!-- 名额进度条 -->
              <div class="quota-box">
                <div class="quota-text">
                  <span v-if="ev.maxQuota > 0">
                    已报 <strong>{{ ev.currentCount }}</strong> / {{ ev.maxQuota }} 人
                    （剩余 <strong>{{ ev.remainingQuota }}</strong> 名额）
                  </span>
                  <span v-else>已报 <strong>{{ ev.currentCount }}</strong> 人（名额不限）</span>
                </div>
                <el-progress
                  v-if="ev.maxQuota > 0"
                  :percentage="Math.min(100, Math.round((ev.currentCount * 100) / ev.maxQuota))"
                  :status="ev.remainingQuota === 0 ? 'exception' : ''"
                  :stroke-width="8"
                  :show-text="false"
                />
              </div>

              <div class="ev-footer">
                <template v-if="ev.mySignupStatus === 1">
                  <el-tag type="success" effect="light">已报名成功</el-tag>
                  <div class="btn-group">
                    <el-button
                      v-if="!ev.deadlinePassed"
                      size="small"
                      type="warning"
                      plain
                      @click="handleCancelSignup(ev.id, ev.title)"
                    >
                      取消报名
                    </el-button>
                    <el-button size="small" type="primary" @click="goWriteLog(ev)">
                      去记实践日志
                    </el-button>
                  </div>
                </template>
                <template v-else>
                  <el-tag v-if="ev.mySignupStatus === 3" type="danger" size="small">
                    曾被驳回：{{ ev.myRejectReason }}
                  </el-tag>
                  <el-tag v-else-if="ev.deadlinePassed" type="info" size="small">报名已截止</el-tag>
                  <el-tag v-else-if="ev.maxQuota > 0 && ev.remainingQuota === 0" type="danger" size="small">
                    名额已满
                  </el-tag>
                  <span v-else class="ready-hint">点击立即填表报名</span>

                  <el-button
                    type="primary"
                    size="small"
                    :disabled="ev.deadlinePassed || (ev.maxQuota > 0 && ev.remainingQuota === 0)"
                    @click="openSignupDrawer(ev)"
                  >
                    {{ ev.mySignupStatus === 2 || ev.mySignupStatus === 3 ? '重新报名' : '立即报名' }}
                  </el-button>
                </template>
              </div>
            </div>
          </div>

          <el-empty v-if="!loadingInternal && internalEvents.length === 0" description="暂无对本班开放的校内招募活动" />
        </div>
    </section>

    <!-- Tab 2: 学校官网公开实践（模式A） -->
    <section v-if="activeTab === 'crawled'" class="act-pane" :class="tabSlideClass">
        <div class="panel-card">
          <div class="filter-bar">
            <el-select
              v-model="crawlQuery.sourceDept"
              placeholder="全部发布部门/学院"
              clearable
              style="width: 190px"
              @change="reloadCrawled"
            >
              <el-option v-for="dept in crawlDepts" :key="dept" :label="dept" :value="dept" />
            </el-select>
            <el-input
              v-model="crawlQuery.keyword"
              placeholder="搜索官网实践通知关键词..."
              clearable
              style="width: 240px"
              @keyup.enter="reloadCrawled"
              @clear="reloadCrawled"
            />
            <el-button type="primary" @click="reloadCrawled">查询</el-button>
          </div>

          <div v-loading="loadingCrawled" class="crawl-list">
            <article v-for="item in crawledList" :key="item.id" class="crawl-card">
              <div class="crawl-top">
                <div class="crawl-badges">
                  <el-tag v-if="item.isPinned === 1" type="danger" size="small" effect="dark">置顶</el-tag>
                  <el-tag size="small" effect="plain">{{ item.sourceDept }}</el-tag>
                </div>
                <span class="crawl-date">{{ item.publishDate || '近期发布' }}</span>
              </div>
              <h3 class="crawl-title">{{ item.title }}</h3>
              <p v-if="item.summary" class="crawl-summary">{{ item.summary }}</p>
              <div class="crawl-links">
                <a
                  :href="item.originUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="link-btn outline"
                >
                  查看官网原通知 ↗
                </a>
                <a
                  v-if="item.applyUrl"
                  :href="item.applyUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="link-btn primary"
                >
                  直达报名链接 / 附件 ↗
                </a>
              </div>
            </article>
          </div>

          <el-empty v-if="!loadingCrawled && crawledList.length === 0" description="暂无公开官网实践活动" />

          <div class="pager-wrap">
            <el-pagination
              v-model:current-page="crawlQuery.page"
              v-model:page-size="crawlQuery.size"
              :total="crawlTotal"
              :small="isMobile"
              layout="total, prev, pager, next"
              @current-change="loadCrawled"
            />
          </div>
        </div>
    </section>

    <!-- Tab 3: 我的报名（学生专属） -->
    <section v-if="isStudent && activeTab === 'my'" class="act-pane" :class="tabSlideClass">
        <div class="panel-card" v-loading="loadingMy">
          <div v-if="mySignups.length > 0" class="my-signup-list">
            <div v-for="rec in mySignups" :key="rec.signupId" class="my-card">
              <div class="my-top">
                <div class="my-left">
                  <el-tag :type="laborTagType(rec.laborType)" size="small">
                    {{ rec.laborTypeLabel }}
                  </el-tag>
                  <span class="my-title">{{ rec.eventTitle }}</span>
                </div>
                <el-tag :type="signupStatusTag(rec.signupStatus)" size="small">
                  {{ signupStatusText(rec.signupStatus) }}
                </el-tag>
              </div>
              <div class="my-info">
                <span>地点：{{ rec.location }}</span>
                <span>活动时间：{{ formatTimeRange(rec.eventStartTime, rec.eventEndTime) }}</span>
                <span>联系电话：{{ rec.contactPhone }}</span>
              </div>
              <div v-if="rec.rejectReason" class="reject-box">
                驳回原因：{{ rec.rejectReason }}
              </div>
              <div class="my-actions">
                <el-button
                  v-if="rec.signupStatus === 1 && !rec.deadlinePassed"
                  size="small"
                  type="warning"
                  plain
                  @click="handleCancelSignup(rec.eventId, rec.eventTitle)"
                >
                  取消报名
                </el-button>
                <el-button
                  v-if="rec.signupStatus === 1"
                  size="small"
                  type="primary"
                  @click="goWriteLogFromSignup(rec)"
                >
                  记录实践日志
                </el-button>
              </div>
            </div>
          </div>
          <el-empty v-else description="您暂未报名校内实践活动，快去【校内招募报名】看看吧" />
        </div>
    </section>

    <!-- 校内活动在线报名抽屉（自动回填学号/姓名/班级 + 动态扩展表单） -->
    <el-drawer
      v-model="signupDrawerVisible"
      :title="`在线报名 — ${activeEvent?.title || ''}`"
      :size="isMobile ? '95%' : '540px'"
    >
      <div v-if="activeEvent" class="signup-drawer-body">
        <div class="readonly-profile-box">
          <div><strong>学号：</strong>{{ authStore.profile?.username }}</div>
          <div><strong>姓名：</strong>{{ authStore.profile?.realName }}</div>
          <div><strong>学院：</strong>{{ authStore.profile?.deptName || '—' }}</div>
          <div><strong>班级：</strong>{{ authStore.profile?.className || '—' }}</div>
        </div>

        <el-form label-position="top">
          <el-form-item label="联系电话（默认带出个人档案，可修改）" required>
            <el-input v-model="signupForm.contactPhone" placeholder="请输入有效手机号码" />
          </el-form-item>

          <!-- 按 extFormSchema 动态渲染扩展字段 -->
          <el-form-item
            v-for="field in activeEvent.extFormSchema"
            :key="field.fieldKey"
            :label="field.label"
            :required="field.required"
          >
            <el-input
              v-if="field.fieldType === 'TEXT'"
              v-model="signupForm.extFormData[field.fieldKey]"
              :placeholder="`请填写${field.label}`"
            />

            <el-select
              v-else-if="field.fieldType === 'SELECT'"
              v-model="signupForm.extFormData[field.fieldKey]"
              :placeholder="`请选择${field.label}`"
              style="width: 100%"
            >
              <el-option
                v-for="opt in field.options || []"
                :key="opt"
                :label="opt"
                :value="opt"
              />
            </el-select>

            <div v-else-if="field.fieldType === 'FILE'" class="att-upload-wrap">
              <el-upload
                action="#"
                :show-file-list="false"
                accept=".pdf,.doc,.docx,.xls,.xlsx,.jpg,.jpeg,.png,.webp"
                :http-request="(opts: UploadRequestOptions) => handleAttachmentUpload(field.fieldKey, opts)"
              >
                <el-button size="small" type="primary" plain :loading="uploadingFieldKey === field.fieldKey">
                  上传附件（PDF / Word / Excel / 图片）
                </el-button>
              </el-upload>
              <div v-if="getFieldAttachment(field.fieldKey)" class="att-chip">
                <span>{{ getFieldAttachment(field.fieldKey)?.originalName }}</span>
                <el-button
                  link
                  type="danger"
                  size="small"
                  @click="removeFieldAttachment(field.fieldKey)"
                >
                  移除
                </el-button>
              </div>
            </div>
          </el-form-item>
        </el-form>

        <div class="drawer-footer">
          <el-button @click="signupDrawerVisible = false">取消</el-button>
          <el-button type="primary" :loading="submittingSignup" @click="submitSignupForm">
            确认提交报名
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { crawlerApi, fileApi, internalEventApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type {
  CrawlActivityItem,
  InternalEventItem,
  LaborType,
  SignupAttachmentItem,
  StudentSignupRecord
} from '@/types/api'
import { notifySuccess } from '@/utils/http'
import LucianSlidingTabs, { type LucianTabOption } from '@/components/LucianSlidingTabs.vue'

const { isMobile } = useViewport()
const authStore = useAuthStore()
const router = useRouter()

const isStudent = computed(() => authStore.roleType === 'STUDENT')
const activeTab = ref(authStore.roleType === 'STUDENT' ? 'internal' : 'crawled')
const tabSlideClass = ref<'is-dir-next' | 'is-dir-prev'>('is-dir-next')

const activityTabItems = computed<LucianTabOption<string | number>[]>(() => {
  if (!isStudent.value) {
    return [{ value: 'crawled', label: '山政官网公开实践', badge: crawlTotal.value || undefined }]
  }
  return [
    { value: 'internal', label: '校内招募报名', badge: internalEvents.value.length || undefined },
    { value: 'crawled', label: '官网公开实践', badge: crawlTotal.value || undefined },
    { value: 'my', label: '我的报名记录', badge: mySignups.value.length || undefined }
  ]
})

function onSlidingTabChange(val: string | number, dir: 1 | -1) {
  tabSlideClass.value = dir > 0 ? 'is-dir-next' : 'is-dir-prev'
  onTabChange(val)
}

// 模式B：校内活动
const loadingInternal = ref(false)
const internalEvents = ref<InternalEventItem[]>([])
const internalFilters = reactive({
  laborType: '',
  keyword: ''
})

// 模式A：官网公开活动
const loadingCrawled = ref(false)
const crawledList = ref<CrawlActivityItem[]>([])
const crawlTotal = ref(0)
const crawlDepts = ref<string[]>([])
const crawlQuery = reactive({
  page: 1,
  size: 10,
  sourceDept: '',
  keyword: ''
})

// 我的报名
const loadingMy = ref(false)
const mySignups = ref<StudentSignupRecord[]>([])

// 报名抽屉
const signupDrawerVisible = ref(false)
const activeEvent = ref<InternalEventItem | null>(null)
const submittingSignup = ref(false)
const uploadingFieldKey = ref('')
const signupForm = reactive<{
  contactPhone: string
  extFormData: Record<string, string>
  attachments: SignupAttachmentItem[]
}>({
  contactPhone: '',
  extFormData: {},
  attachments: []
})

onMounted(async () => {
  const tasks: Promise<unknown>[] = [loadCrawledDepts(), loadCrawled()]
  if (isStudent.value) {
    tasks.push(loadInternalEvents())
  }
  await Promise.all(tasks)
})

function onTabChange(name: string | number) {
  if (name === 'my') {
    loadMySignups()
  } else if (name === 'internal') {
    loadInternalEvents()
  } else if (name === 'crawled') {
    loadCrawled()
  }
}

async function loadInternalEvents() {
  loadingInternal.value = true
  try {
    internalEvents.value = await internalEventApi.listStudentEvents({
      laborType: internalFilters.laborType || undefined,
      keyword: internalFilters.keyword || undefined
    })
  } finally {
    loadingInternal.value = false
  }
}

async function loadCrawledDepts() {
  crawlDepts.value = await crawlerApi.listPublicDepts()
}

function reloadCrawled() {
  crawlQuery.page = 1
  loadCrawled()
}

async function loadCrawled() {
  loadingCrawled.value = true
  try {
    const res = await crawlerApi.pagePublicActivities({
      page: crawlQuery.page,
      size: crawlQuery.size,
      sourceDept: crawlQuery.sourceDept || undefined,
      keyword: crawlQuery.keyword || undefined
    })
    crawledList.value = res.records
    crawlTotal.value = res.total
  } finally {
    loadingCrawled.value = false
  }
}

async function loadMySignups() {
  loadingMy.value = true
  try {
    mySignups.value = await internalEventApi.listMySignups()
  } finally {
    loadingMy.value = false
  }
}

function openSignupDrawer(ev: InternalEventItem) {
  activeEvent.value = ev
  signupForm.contactPhone = ev.myContactPhone || authStore.profile?.phone || ''
  signupForm.extFormData = { ...(ev.myExtFormData || {}) }
  signupForm.attachments = [...(ev.myAttachments || [])]
  signupDrawerVisible.value = true
}

function getFieldAttachment(fieldKey: string) {
  return signupForm.attachments.find((a) => a.fieldKey === fieldKey)
}

function removeFieldAttachment(fieldKey: string) {
  signupForm.attachments = signupForm.attachments.filter((a) => a.fieldKey !== fieldKey)
}

async function handleAttachmentUpload(fieldKey: string, opts: UploadRequestOptions) {
  uploadingFieldKey.value = fieldKey
  try {
    const res = await fileApi.upload(opts.file as File, 'signup_att')
    removeFieldAttachment(fieldKey)
    signupForm.attachments.push({
      fieldKey,
      originalName: res.originalFilename,
      objectKey: res.objectKey,
      url: res.url
    })
    notifySuccess(`附件【${res.originalFilename}】上传成功`)
  } finally {
    uploadingFieldKey.value = ''
  }
}

async function submitSignupForm() {
  if (!activeEvent.value) return
  submittingSignup.value = true
  try {
    await internalEventApi.signupEvent(activeEvent.value.id, {
      contactPhone: signupForm.contactPhone.trim(),
      extFormData: signupForm.extFormData,
      attachments: signupForm.attachments
    })
    notifySuccess('活动报名成功！')
    signupDrawerVisible.value = false
    await loadInternalEvents()
    await loadMySignups()
  } finally {
    submittingSignup.value = false
  }
}

async function handleCancelSignup(eventId: number, title: string) {
  await ElMessageBox.confirm(`确认取消【${title}】的报名吗？取消后名额将立即释放。`, '取消报名', {
    type: 'warning'
  })
  await internalEventApi.cancelSignup(eventId)
  notifySuccess('已取消报名并释放名额')
  await loadInternalEvents()
  await loadMySignups()
}

function goWriteLog(ev: InternalEventItem) {
  router.push({
    path: '/student/logs',
    query: {
      create: '1',
      eventId: String(ev.id),
      title: ev.title,
      laborType: ev.laborType,
      location: ev.location
    }
  })
}

function goWriteLogFromSignup(rec: StudentSignupRecord) {
  router.push({
    path: '/student/logs',
    query: {
      create: '1',
      eventId: String(rec.eventId),
      title: rec.eventTitle,
      laborType: rec.laborType,
      location: rec.location
    }
  })
}

function laborTagType(t: LaborType): 'success' | 'warning' | 'primary' {
  if (t === 'DAILY') return 'success'
  if (t === 'SERVICE') return 'warning'
  return 'primary'
}

function signupStatusTag(st: number): 'success' | 'info' | 'danger' {
  if (st === 1) return 'success'
  if (st === 3) return 'danger'
  return 'info'
}

function signupStatusText(st: number) {
  if (st === 1) return '已报名(有效)'
  if (st === 2) return '已自行取消'
  if (st === 3) return '管理员已驳回'
  return '未知'
}

function formatTimeRange(start: string, end: string) {
  if (!start) return '—'
  const s = start.slice(0, 16)
  const e = end ? (end.slice(0, 10) === start.slice(0, 10) ? end.slice(11, 16) : end.slice(0, 16)) : ''
  return e ? `${s} ~ ${e}` : s
}
</script>

<style scoped>
.activity-center-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.act-tabs-header {
  display: flex;
  align-items: center;
}

.act-pane.is-dir-next {
  animation: u416SlideRight 0.42s cubic-bezier(0.3, 1.3, 0.45, 1);
}

.act-pane.is-dir-prev {
  animation: u416SlideLeft 0.42s cubic-bezier(0.3, 1.3, 0.45, 1);
}

@keyframes u416SlideRight {
  from {
    opacity: 0;
    transform: translateX(22px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

@keyframes u416SlideLeft {
  from {
    opacity: 0;
    transform: translateX(-22px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

.panel-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 18px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.event-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 16px;
}

.event-card {
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 16px;
  background: var(--surface-elevated) !important;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: box-shadow 0.2s ease;
}

.ev-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ev-scope {
  font-size: 11.5px;
  color: var(--text-muted);
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 2px 8px;
  border-radius: 999px;
}

.ev-title {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
  line-height: 1.45;
}

.ev-desc {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.ev-meta-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 12.5px;
  color: var(--text-secondary);
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.quota-box {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.quota-text {
  font-size: 12px;
  color: var(--text-secondary);
}

.ev-footer {
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px dashed var(--border-dashed);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.btn-group {
  display: flex;
  gap: 6px;
}

.ready-hint {
  font-size: 12px;
  color: var(--text-muted);
}

/* 官网活动卡片流 */
.crawl-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.crawl-card {
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 16px;
  background: var(--surface-elevated) !important;
}

.crawl-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.crawl-badges {
  display: flex;
  gap: 6px;
}

.crawl-date {
  font-size: 12px;
  color: var(--text-muted);
}

.crawl-title {
  margin: 0 0 8px;
  font-size: 15.5px;
  color: var(--text-primary);
}

.crawl-summary {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.65;
}

.crawl-links {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.link-btn {
  text-decoration: none;
  font-size: 12.5px;
  font-weight: 600;
  padding: 6px 13px;
  border-radius: 8px;
  transition: all 0.2s ease;
}

.link-btn.outline {
  border: 1px solid var(--surface-tint-border);
  color: var(--aura-primary);
  background: var(--surface-tint);
}

.link-btn.outline:hover {
  border-color: var(--aura-primary);
}

.link-btn.primary {
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

/* 我的报名列表 */
.my-signup-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.my-card {
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 14px 16px;
  background: var(--surface-elevated) !important;
}

.my-top {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.my-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.my-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.my-info {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 10px;
}

.reject-box {
  background: var(--status-danger-bg);
  border: 1px solid var(--status-danger-border);
  color: var(--status-danger-text);
  padding: 6px 10px;
  border-radius: 8px;
  font-size: 12.5px;
  margin-bottom: 10px;
}

.my-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 报名抽屉 */
.readonly-profile-box {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 13px;
  color: var(--text-primary);
  margin-bottom: 16px;
}

.att-upload-wrap {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.att-chip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  color: var(--text-primary);
  padding: 6px 10px;
  border-radius: 6px;
  font-size: 12.5px;
}

.drawer-footer {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
