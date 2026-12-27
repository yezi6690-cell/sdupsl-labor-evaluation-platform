<template>
  <div class="admin-crawler-page">
    <el-tabs v-model="activeTab" class="sdupsl-tabs">
      <!-- Tab 1: 公开活动审核库 -->
      <el-tab-pane label="官网公开活动审核库" name="activities">
        <div class="panel-card">
          <div class="toolbar">
            <el-select
              v-model="actQuery.auditStatus"
              placeholder="全部审核状态"
              clearable
              style="width: 145px"
              @change="reloadActivities"
            >
              <el-option label="0 - 待审核" :value="0" />
              <el-option label="1 - 公开展示" :value="1" />
              <el-option label="2 - 已隐藏" :value="2" />
            </el-select>
            <el-input
              v-model="actQuery.keyword"
              placeholder="搜索标题 / 学院 / 摘要..."
              clearable
              style="width: 230px"
              @keyup.enter="reloadActivities"
              @clear="reloadActivities"
            />
            <div class="toolbar-right">
              <el-button @click="loadActivities">刷新</el-button>
              <el-button type="primary" @click="openActDialog()">+ 手动补录官网活动</el-button>
            </div>
          </div>

          <el-table v-if="!isMobile" v-loading="loadingActs" :data="activities" stripe border>
            <el-table-column prop="title" label="通知标题" min-width="230">
              <template #default="{ row }">
                <el-tag v-if="row.isPinned === 1" type="danger" size="small" style="margin-right: 6px">
                  置顶
                </el-tag>
                <a :href="row.originUrl" target="_blank" rel="noopener noreferrer" class="title-link">
                  {{ row.title }}
                </a>
              </template>
            </el-table-column>
            <el-table-column prop="sourceDept" label="来源部门" width="150" />
            <el-table-column prop="publishDate" label="发布日期" width="115" align="center" />
            <el-table-column label="报名链接" width="105" align="center">
              <template #default="{ row }">
                <a v-if="row.applyUrl" :href="row.applyUrl" target="_blank" rel="noopener noreferrer" class="title-link">
                  已提取 ↗
                </a>
                <span v-else class="muted">无</span>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="105" align="center">
              <template #default="{ row }">
                <el-tag
                  :type="row.auditStatus === 1 ? 'success' : row.auditStatus === 0 ? 'warning' : 'info'"
                  size="small"
                >
                  {{ row.auditStatus === 1 ? '公开展示' : row.auditStatus === 0 ? '待审核' : '已隐藏' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  link
                  type="success"
                  @click="patchFlags(row, row.auditStatus === 1 ? 2 : 1, undefined)"
                >
                  {{ row.auditStatus === 1 ? '隐藏' : '公开' }}
                </el-button>
                <el-button
                  link
                  type="warning"
                  @click="patchFlags(row, undefined, row.isPinned === 1 ? 0 : 1)"
                >
                  {{ row.isPinned === 1 ? '取消置顶' : '置顶' }}
                </el-button>
                <el-button link type="primary" @click="openActDialog(row)">编辑</el-button>
                <el-button link type="danger" @click="deleteAct(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div v-else class="h5-list">
            <div v-for="a in activities" :key="a.id" class="h5-card">
              <div class="h5-title">{{ a.title }}</div>
              <div class="h5-sub">{{ a.sourceDept }} · {{ a.publishDate }}</div>
              <div class="h5-btns">
                <el-button size="small" @click="patchFlags(a, a.auditStatus === 1 ? 2 : 1, undefined)">
                  {{ a.auditStatus === 1 ? '隐藏' : '公开' }}
                </el-button>
                <el-button size="small" type="primary" plain @click="openActDialog(a)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="deleteAct(a)">删除</el-button>
              </div>
            </div>
          </div>

          <div class="pager-wrap">
            <el-pagination
              v-model:current-page="actQuery.page"
              v-model:page-size="actQuery.size"
              :total="actTotal"
              :small="isMobile"
              layout="total, prev, pager, next"
              @current-change="loadActivities"
            />
          </div>
        </div>
      </el-tab-pane>

      <!-- Tab 2: 爬虫源配置与改版预警监控 -->
      <el-tab-pane label="爬虫源选择器配置与监控" name="sources">
        <div class="panel-card">
          <div class="toolbar">
            <div class="tip-text">
              所有官网 CSS 选择器规则均持久化于数据库；若连续空列表或异常 <code>&gt;= 3</code> 次，自动高亮改版预警。
            </div>
            <div class="toolbar-right">
              <el-button type="primary" plain :loading="triggeringAll" @click="triggerCrawl()">
                全量立即采集
              </el-button>
              <el-button type="primary" @click="openSourceDialog()">+ 新增爬虫源</el-button>
            </div>
          </div>

          <el-table v-loading="loadingSources" :data="sources" stripe border>
            <el-table-column prop="sourceName" label="数据源名称" min-width="180">
              <template #default="{ row }">
                <div class="src-name">{{ row.sourceName }}</div>
                <el-tag
                  v-if="row.consecutiveEmptyCount >= 3"
                  type="danger"
                  size="small"
                  effect="dark"
                  style="margin-top: 4px"
                >
                  网页结构变更预警（连续失败 {{ row.consecutiveEmptyCount }} 次）
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="listUrl" label="通知列表页 URL" min-width="210" show-overflow-tooltip />
            <el-table-column label="CSS 选择器规则" min-width="190">
              <template #default="{ row }">
                <div class="sel-code">条目: <code>{{ row.itemSelector }}</code></div>
                <div class="sel-code">标题: <code>{{ row.titleSelector }}</code></div>
              </template>
            </el-table-column>
            <el-table-column label="最近采集反馈" min-width="200">
              <template #default="{ row }">
                <div class="crawl-msg">{{ row.lastCrawlMsg || '尚未运行' }}</div>
                <div class="muted">{{ row.lastCrawlAt || '' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="85" align="center">
              <template #default="{ row }">
                <el-tag :type="row.isEnabled === 1 ? 'success' : 'info'" size="small">
                  {{ row.isEnabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="210" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  link
                  type="success"
                  :loading="triggeringId === row.id"
                  @click="triggerCrawl(row.id)"
                >
                  立即抓取测试
                </el-button>
                <el-button link type="primary" @click="openSourceDialog(row)">配置</el-button>
                <el-button link type="danger" @click="deleteSource(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 手动补录/编辑公开活动弹窗 -->
    <el-dialog
      v-model="actDialogVisible"
      :title="actForm.id ? '编辑官网公开活动' : '手动补录官网公开活动'"
      :width="isMobile ? '95%' : '560px'"
    >
      <el-form label-position="top">
        <el-form-item label="活动通知标题" required>
          <el-input v-model="actForm.title" />
        </el-form-item>
        <div class="two-col">
          <el-form-item label="发布学院 / 部门" required>
            <el-input v-model="actForm.sourceDept" placeholder="如 校团委 / 法学院" />
          </el-form-item>
          <el-form-item label="发布日期">
            <el-date-picker
              v-model="actForm.publishDate"
              type="date"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
        </div>
        <el-form-item label="学校官网原通知 URL" required>
          <el-input v-model="actForm.originUrl" placeholder="https://www.sdupsl.edu.cn/..." />
        </el-form-item>
        <el-form-item label="报名链接或附件下载 URL（可选）">
          <el-input v-model="actForm.applyUrl" placeholder="问卷星/腾讯文档/附件下载链接" />
        </el-form-item>
        <el-form-item label="正文摘要">
          <el-input v-model="actForm.summary" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAct">保存</el-button>
      </template>
    </el-dialog>

    <!-- 爬虫源配置弹窗 -->
    <el-dialog
      v-model="srcDialogVisible"
      :title="srcForm.id ? '编辑官网爬虫源规则' : '新增官网爬虫源规则'"
      :width="isMobile ? '95%' : '620px'"
    >
      <el-form label-position="top">
        <div class="two-col">
          <el-form-item label="数据源名称" required>
            <el-input v-model="srcForm.sourceName" placeholder="如 法学院-通知公告" />
          </el-form-item>
          <el-form-item label="站点根域名 baseUrl" required>
            <el-input v-model="srcForm.baseUrl" placeholder="https://fxy.sdupsl.edu.cn" />
          </el-form-item>
        </div>
        <el-form-item label="通知列表页 listUrl" required>
          <el-input v-model="srcForm.listUrl" placeholder="https://fxy.sdupsl.edu.cn/tzgg.htm" />
        </el-form-item>
        <div class="two-col">
          <el-form-item label="列表条目 CSS 选择器" required>
            <el-input v-model="srcForm.itemSelector" placeholder="如 ul.news-list li" />
          </el-form-item>
          <el-form-item label="标题链接 CSS 选择器" required>
            <el-input v-model="srcForm.titleSelector" placeholder="如 a" />
          </el-form-item>
        </div>
        <div class="two-col">
          <el-form-item label="发布日期 CSS 选择器">
            <el-input v-model="srcForm.dateSelector" placeholder="如 span.date" />
          </el-form-item>
          <el-form-item label="详情正文容器选择器">
            <el-input v-model="srcForm.contentSelector" placeholder="如 div.v_news_content" />
          </el-form-item>
        </div>
        <el-form-item label="关键词白名单（逗号分隔，留空使用系统默认劳动实践词库）">
          <el-input v-model="srcForm.keywordWhitelist" placeholder="劳动,志愿,社会实践,三下乡,普法,招募" />
        </el-form-item>
        <div class="two-col">
          <el-form-item label="采集后默认状态">
            <el-radio-group v-model="srcForm.defaultAuditStatus">
              <el-radio :value="1">直接公开展示</el-radio>
              <el-radio :value="0">进入待审核</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="启用该数据源">
            <el-switch v-model="srcForm.isEnabled" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="srcDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSource">保存规则</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { crawlerApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import type { CrawlActivityItem, CrawlSourceItem } from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()
const activeTab = ref('activities')
const saving = ref(false)

// 公开活动审核库
const loadingActs = ref(false)
const activities = ref<CrawlActivityItem[]>([])
const actTotal = ref(0)
const actQuery = reactive({
  page: 1,
  size: 10,
  auditStatus: undefined as number | undefined,
  keyword: ''
})

const actDialogVisible = ref(false)
const actForm = reactive({
  id: 0,
  title: '',
  sourceDept: '',
  originUrl: '',
  applyUrl: '',
  publishDate: new Date().toISOString().slice(0, 10),
  summary: '',
  isPinned: 0,
  auditStatus: 1
})

// 爬虫源管理
const loadingSources = ref(false)
const sources = ref<CrawlSourceItem[]>([])
const triggeringAll = ref(false)
const triggeringId = ref<number | null>(null)

const srcDialogVisible = ref(false)
const srcForm = reactive({
  id: 0,
  sourceName: '',
  baseUrl: '',
  listUrl: '',
  itemSelector: 'ul.news-list li',
  titleSelector: 'a',
  dateSelector: 'span.date',
  contentSelector: 'div.v_news_content',
  keywordWhitelist: '',
  defaultAuditStatus: 1,
  isEnabled: 1
})

onMounted(() => {
  loadActivities()
  loadSources()
})

function reloadActivities() {
  actQuery.page = 1
  loadActivities()
}

async function loadActivities() {
  loadingActs.value = true
  try {
    const res = await crawlerApi.pageAdminActivities({
      page: actQuery.page,
      size: actQuery.size,
      auditStatus: actQuery.auditStatus,
      keyword: actQuery.keyword || undefined
    })
    activities.value = res.records
    actTotal.value = res.total
  } finally {
    loadingActs.value = false
  }
}

async function loadSources() {
  loadingSources.value = true
  try {
    sources.value = await crawlerApi.listSources()
  } finally {
    loadingSources.value = false
  }
}

function openActDialog(row?: CrawlActivityItem) {
  actForm.id = row?.id || 0
  actForm.title = row?.title || ''
  actForm.sourceDept = row?.sourceDept || ''
  actForm.originUrl = row?.originUrl || ''
  actForm.applyUrl = row?.applyUrl || ''
  actForm.publishDate = row?.publishDate || new Date().toISOString().slice(0, 10)
  actForm.summary = row?.summary || ''
  actForm.isPinned = row?.isPinned ?? 0
  actForm.auditStatus = row?.auditStatus ?? 1
  actDialogVisible.value = true
}

async function saveAct() {
  saving.value = true
  try {
    if (actForm.id) {
      await crawlerApi.updateActivity(actForm.id, { ...actForm })
    } else {
      await crawlerApi.createManualActivity({ ...actForm })
    }
    notifySuccess('公开活动已保存')
    actDialogVisible.value = false
    loadActivities()
  } finally {
    saving.value = false
  }
}

async function patchFlags(row: CrawlActivityItem, auditStatus?: number, isPinned?: number) {
  await crawlerApi.patchActivityFlags(row.id, { auditStatus, isPinned })
  notifySuccess('活动状态已更新')
  loadActivities()
}

async function deleteAct(row: CrawlActivityItem) {
  await ElMessageBox.confirm(`确认删除公开活动【${row.title}】吗？`, '删除确认', { type: 'warning' })
  await crawlerApi.deleteActivity(row.id)
  notifySuccess('已删除')
  loadActivities()
}

function openSourceDialog(row?: CrawlSourceItem) {
  srcForm.id = row?.id || 0
  srcForm.sourceName = row?.sourceName || ''
  srcForm.baseUrl = row?.baseUrl || ''
  srcForm.listUrl = row?.listUrl || ''
  srcForm.itemSelector = row?.itemSelector || 'ul.news-list li'
  srcForm.titleSelector = row?.titleSelector || 'a'
  srcForm.dateSelector = row?.dateSelector || 'span.date'
  srcForm.contentSelector = row?.contentSelector || 'div.v_news_content'
  srcForm.keywordWhitelist = row?.keywordWhitelist || ''
  srcForm.defaultAuditStatus = row?.defaultAuditStatus ?? 1
  srcForm.isEnabled = row?.isEnabled ?? 1
  srcDialogVisible.value = true
}

async function saveSource() {
  saving.value = true
  try {
    if (srcForm.id) {
      await crawlerApi.updateSource(srcForm.id, { ...srcForm })
    } else {
      await crawlerApi.createSource({ ...srcForm })
    }
    notifySuccess('爬虫源配置已保存')
    srcDialogVisible.value = false
    loadSources()
  } finally {
    saving.value = false
  }
}

async function deleteSource(row: CrawlSourceItem) {
  await ElMessageBox.confirm(`确认删除数据源【${row.sourceName}】吗？`, '删除确认', { type: 'warning' })
  await crawlerApi.deleteSource(row.id)
  notifySuccess('爬虫源已删除')
  loadSources()
}

async function triggerCrawl(sourceId?: number) {
  if (sourceId) triggeringId.value = sourceId
  else triggeringAll.value = true
  try {
    const report = await crawlerApi.triggerCrawl(sourceId)
    const detailLines = report.details
      .map((d) => `【${d.sourceName}】${d.message}`)
      .join('\n')
    ElMessageBox.alert(
      `执行数据源：${report.sourcesExecuted} 个 | 新增活动：${report.newlyInserted} 条 | 去重跳过：${report.skippedDuplicates} 条\n\n${detailLines}`,
      '官网采集执行报告',
      { type: report.newlyInserted > 0 ? 'success' : 'info' }
    )
    loadSources()
    loadActivities()
  } finally {
    triggeringId.value = null
    triggeringAll.value = false
  }
}
</script>

<style scoped>
.panel-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 18px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.toolbar-right {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.tip-text {
  font-size: 12.5px;
  color: var(--text-secondary);
}

.title-link {
  color: var(--aura-primary);
  text-decoration: none;
  font-weight: 600;
}

.title-link:hover {
  text-decoration: underline;
}

.src-name {
  font-weight: 700;
  color: var(--text-primary);
}

.sel-code {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.6;
}

.crawl-msg {
  font-size: 12px;
  color: var(--text-secondary);
}

.muted {
  font-size: 11.5px;
  color: var(--text-muted);
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

@media (max-width: 600px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}

.h5-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  background: var(--bg-subtle);
}

.h5-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
}

.h5-sub {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 4px;
}

.h5-btns {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
</style>
