<template>
  <div class="dict-page">
    <div class="dict-tabs-bar">
      <LucianSlidingTabs
        v-model="activeTab"
        :items="dictTabItems"
        aria-label="学院与学期模块切换"
      />
    </div>

    <!-- Tab 1: 二级学院维护 -->
    <section v-if="activeTab === 'dept'">
        <div class="panel-card">
          <div class="toolbar">
            <el-input
              v-model="deptKeyword"
              placeholder="搜索学院名称或编码..."
              clearable
              style="max-width: 260px"
              @keyup.enter="loadDepartments"
              @clear="loadDepartments"
            />
            <div class="toolbar-actions">
              <el-button @click="loadDepartments">刷新</el-button>
              <el-button type="primary" @click="openDeptDialog()">+ 新增二级学院</el-button>
            </div>
          </div>

          <!-- PC 表格视图 -->
          <el-table v-if="!isMobile" v-loading="loadingDept" :data="departments" stripe border>
            <el-table-column prop="sortOrder" label="排序" width="75" align="center" />
            <el-table-column prop="deptCode" label="学院编码" width="140" />
            <el-table-column prop="deptName" label="学院名称" width="180" />
            <el-table-column prop="crawlListUrl" label="学院官网通知栏网址" min-width="260">
              <template #default="{ row }">
                <a
                  v-if="row.crawlListUrl"
                  :href="row.crawlListUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="url-link"
                >
                  {{ row.crawlListUrl }}
                </a>
                <span v-else class="muted-text">暂未配置</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" align="center">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDeptDialog(row)">编辑</el-button>
                <el-button link type="danger" @click="handleDeleteDept(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- H5 移动端卡片流 -->
          <div v-else class="h5-card-list">
            <div v-for="d in departments" :key="d.id" class="h5-item-card">
              <div class="h5-card-top">
                <span class="h5-card-title">{{ d.deptName }}</span>
                <el-tag size="small" effect="plain">{{ d.deptCode }}</el-tag>
              </div>
              <div class="h5-card-row">
                <span class="lbl">官网通知栏：</span>
                <span class="val break-all">{{ d.crawlListUrl || '未配置' }}</span>
              </div>
              <div class="h5-card-actions">
                <el-button size="small" @click="openDeptDialog(d)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="handleDeleteDept(d)">删除</el-button>
              </div>
            </div>
          </div>
        </div>
    </section>

    <!-- Tab 2: 学年学期配置与激活切换 -->
    <section v-if="activeTab === 'semester'">
        <div class="panel-card">
          <div class="toolbar">
            <div class="sem-tip">
              全校同时仅允许 <strong>1 个当前激活学期</strong>，切换后教师端与学生端默认工作学期实时同步。
            </div>
            <el-button type="primary" @click="openSemDialog()">+ 新增学年学期</el-button>
          </div>

          <el-table v-if="!isMobile" v-loading="loadingSem" :data="semesters" stripe border>
            <el-table-column prop="semesterCode" label="学期编码" width="150" />
            <el-table-column prop="semesterName" label="学期全称" min-width="210" />
            <el-table-column prop="academicYear" label="所属学年" width="140" align="center" />
            <el-table-column label="当前激活状态" width="150" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.isCurrent === 1" type="success" effect="dark">当前激活学期</el-tag>
                <el-tag v-else type="info" effect="plain">历史/备选</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" align="center">
              <template #default="{ row }">
                <el-button
                  v-if="row.isCurrent !== 1"
                  link
                  type="success"
                  @click="handleActivateSem(row)"
                >
                  设为当前学期
                </el-button>
                <el-button link type="primary" @click="openSemDialog(row)">编辑</el-button>
                <el-button
                  v-if="row.isCurrent !== 1"
                  link
                  type="danger"
                  @click="handleDeleteSem(row)"
                >
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <div v-else class="h5-card-list">
            <div v-for="s in semesters" :key="s.id" class="h5-item-card">
              <div class="h5-card-top">
                <span class="h5-card-title">{{ s.semesterName }}</span>
                <el-tag v-if="s.isCurrent === 1" size="small" type="success">当前激活</el-tag>
                <el-tag v-else size="small" type="info">未激活</el-tag>
              </div>
              <div class="h5-card-row">
                <span class="lbl">学期编码：</span>
                <span class="val">{{ s.semesterCode }}（{{ s.academicYear }} 学年）</span>
              </div>
              <div class="h5-card-actions">
                <el-button
                  v-if="s.isCurrent !== 1"
                  size="small"
                  type="success"
                  plain
                  @click="handleActivateSem(s)"
                >
                  设为当前学期
                </el-button>
                <el-button size="small" @click="openSemDialog(s)">编辑</el-button>
                <el-button
                  v-if="s.isCurrent !== 1"
                  size="small"
                  type="danger"
                  plain
                  @click="handleDeleteSem(s)"
                >
                  删除
                </el-button>
              </div>
            </div>
          </div>
        </div>
    </section>

    <!-- 学院编辑弹窗（移动端自动适配 94% 宽度） -->
    <el-dialog
      v-model="deptDialogVisible"
      :title="deptForm.id ? '编辑二级学院' : '新增二级学院'"
      :width="isMobile ? '94%' : '500px'"
    >
      <el-form label-position="top">
        <el-form-item label="学院编码（唯一英文/简码，如 LAW）" required>
          <el-input v-model="deptForm.deptCode" placeholder="如 LAW、CRIMINAL_LAW" />
        </el-form-item>
        <el-form-item label="学院名称" required>
          <el-input v-model="deptForm.deptName" placeholder="如 法学院、刑事司法学院" />
        </el-form-item>
        <el-form-item label="学院官网通知栏网址（可选）">
          <el-input
            v-model="deptForm.crawlListUrl"
            placeholder="https://fxy.sdupsl.edu.cn/tzgg.htm"
          />
        </el-form-item>
        <el-form-item label="排序权重">
          <el-input-number v-model="deptForm.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveDept">保存</el-button>
      </template>
    </el-dialog>

    <!-- 学期编辑弹窗 -->
    <el-dialog
      v-model="semDialogVisible"
      :title="semForm.id ? '编辑学年学期' : '新增学年学期'"
      :width="isMobile ? '94%' : '480px'"
    >
      <el-form label-position="top">
        <el-form-item label="学期编码（格式：YYYY-YYYY-1 或 2）" required>
          <el-input v-model="semForm.semesterCode" placeholder="如 2026-2027-2" />
        </el-form-item>
        <el-form-item label="学期名称" required>
          <el-input v-model="semForm.semesterName" placeholder="如 2026-2027学年第二学期" />
        </el-form-item>
        <el-form-item label="所属学年（9位格式：YYYY-YYYY）" required>
          <el-input v-model="semForm.academicYear" placeholder="如 2026-2027" />
        </el-form-item>
        <el-form-item label="立即设为当前激活学期">
          <el-switch v-model="semForm.isCurrent" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="semDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSem">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { DepartmentItem, SemesterItem } from '@/types/api'
import { notifySuccess } from '@/utils/http'
import LucianSlidingTabs, { type LucianTabOption } from '@/components/LucianSlidingTabs.vue'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const activeTab = ref('dept')
const dictTabItems = computed<LucianTabOption<string | number>[]>(() => [
  { value: 'dept', label: '二级学院管理', badge: departments.value.length || undefined },
  { value: 'semester', label: '学年学期配置与激活切换', badge: semesters.value.length || undefined }
])
const deptKeyword = ref('')
const loadingDept = ref(false)
const loadingSem = ref(false)
const saving = ref(false)

const departments = ref<DepartmentItem[]>([])
const semesters = ref<SemesterItem[]>([])

const deptDialogVisible = ref(false)
const deptForm = reactive({
  id: 0,
  deptCode: '',
  deptName: '',
  crawlListUrl: '',
  sortOrder: 10
})

const semDialogVisible = ref(false)
const semForm = reactive({
  id: 0,
  semesterCode: '',
  semesterName: '',
  academicYear: '',
  isCurrent: 0
})

onMounted(() => {
  loadDepartments()
  loadSemesters()
})

async function loadDepartments() {
  loadingDept.value = true
  try {
    departments.value = await adminApi.listDepartments(deptKeyword.value)
  } finally {
    loadingDept.value = false
  }
}

async function loadSemesters() {
  loadingSem.value = true
  try {
    semesters.value = await adminApi.listSemesters()
  } finally {
    loadingSem.value = false
  }
}

function openDeptDialog(row?: DepartmentItem) {
  deptForm.id = row?.id || 0
  deptForm.deptCode = row?.deptCode || ''
  deptForm.deptName = row?.deptName || ''
  deptForm.crawlListUrl = row?.crawlListUrl || ''
  deptForm.sortOrder = row?.sortOrder ?? 10
  deptDialogVisible.value = true
}

async function saveDept() {
  saving.value = true
  try {
    const payload = {
      deptCode: deptForm.deptCode,
      deptName: deptForm.deptName,
      crawlListUrl: deptForm.crawlListUrl || null,
      sortOrder: deptForm.sortOrder
    }
    if (deptForm.id) {
      await adminApi.updateDepartment(deptForm.id, payload)
    } else {
      await adminApi.createDepartment(payload)
    }
    notifySuccess('二级学院信息已保存')
    deptDialogVisible.value = false
    loadDepartments()
  } finally {
    saving.value = false
  }
}

async function handleDeleteDept(row: DepartmentItem) {
  await ElMessageBox.confirm(`确认删除【${row.deptName}】吗？`, '删除确认', { type: 'warning' })
  await adminApi.deleteDepartment(row.id)
  notifySuccess('学院已删除')
  loadDepartments()
}

function openSemDialog(row?: SemesterItem) {
  semForm.id = row?.id || 0
  semForm.semesterCode = row?.semesterCode || ''
  semForm.semesterName = row?.semesterName || ''
  semForm.academicYear = row?.academicYear || ''
  semForm.isCurrent = row?.isCurrent ?? 0
  semDialogVisible.value = true
}

async function saveSem() {
  saving.value = true
  try {
    const payload = {
      semesterCode: semForm.semesterCode,
      semesterName: semForm.semesterName,
      academicYear: semForm.academicYear,
      isCurrent: semForm.isCurrent
    }
    if (semForm.id) {
      await adminApi.updateSemester(semForm.id, payload)
    } else {
      await adminApi.createSemester(payload)
    }
    notifySuccess('学年学期已保存')
    semDialogVisible.value = false
    await loadSemesters()
    await authStore.fetchMe()
  } finally {
    saving.value = false
  }
}

async function handleActivateSem(row: SemesterItem) {
  await ElMessageBox.confirm(
    `确认将【${row.semesterName}】切换为全校当前激活学期吗？`,
    '切换激活学期',
    { type: 'info' }
  )
  await adminApi.activateSemester(row.id)
  notifySuccess(`已切换当前激活学期为 ${row.semesterName}`)
  await loadSemesters()
  await authStore.fetchMe()
}

async function handleDeleteSem(row: SemesterItem) {
  await ElMessageBox.confirm(`确认删除学期【${row.semesterName}】吗？`, '删除确认', {
    type: 'warning'
  })
  await adminApi.deleteSemester(row.id)
  notifySuccess('学期已删除')
  loadSemesters()
}
</script>

<style scoped>
.dict-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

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
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.sem-tip {
  font-size: 13px;
  color: var(--text-secondary);
}

.url-link {
  color: var(--aura-primary);
  text-decoration: none;
  font-size: 13px;
}

.url-link:hover {
  text-decoration: underline;
}

.muted-text {
  color: var(--text-muted);
  font-size: 12px;
}

.h5-card-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-item-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  background: var(--bg-subtle);
}

.h5-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.h5-card-title {
  font-weight: 700;
  font-size: 15px;
  color: var(--text-primary);
}

.h5-card-row {
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.h5-card-row .lbl {
  color: var(--text-muted);
}

.break-all {
  word-break: break-all;
}

.h5-card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}
</style>
