<template>
  <div class="users-import-page">
    <!-- 顶部折叠/常驻 FastExcel 批量导入中心 -->
    <div class="import-center-card">
      <div class="import-head">
        <div>
          <h3 class="sec-title">师生账号与班级权限批量导入</h3>
          <p class="sec-desc">
            支持下载标准 Excel 导入模板，批量上传学生名单或教师多班级授课关系并查看校验结果。
          </p>
        </div>
        <div class="tpl-btns">
          <el-button size="small" plain type="primary" @click="adminApi.downloadTemplate('STUDENT')">
            下载学生导入模板
          </el-button>
          <el-button size="small" plain type="primary" @click="adminApi.downloadTemplate('TEACHER_BIND')">
            下载教师绑定模板
          </el-button>
          <el-button size="small" type="primary" @click="importDrawerVisible = true">
            批量导入 Excel
          </el-button>
        </div>
      </div>
    </div>

    <!-- 师生账号管理主面板 -->
    <div class="panel-card">
      <div class="filter-bar">
        <el-select
          v-model="query.roleType"
          placeholder="全部角色"
          clearable
          style="width: 135px"
          @change="reloadFirstPage"
        >
          <el-option label="管理员 (ADMIN)" value="ADMIN" />
          <el-option label="任课教师 (TEACHER)" value="TEACHER" />
          <el-option label="学生 (STUDENT)" value="STUDENT" />
        </el-select>

        <el-select
          v-model="query.deptId"
          placeholder="所属学院"
          clearable
          style="width: 160px"
          @change="reloadFirstPage"
        >
          <el-option v-for="d in departments" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>

        <el-select
          v-model="query.classId"
          placeholder="行政班级"
          clearable
          filterable
          style="width: 180px"
          @change="reloadFirstPage"
        >
          <el-option v-for="c in classes" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>

        <el-input
          v-model="query.keyword"
          placeholder="搜索学号/工号/姓名/手机号"
          clearable
          style="width: 215px"
          @keyup.enter="reloadFirstPage"
          @clear="reloadFirstPage"
        />

        <div class="filter-right">
          <el-button @click="loadUsers">刷新</el-button>
          <el-button type="primary" @click="openUserDialog()">+ 手动新增用户</el-button>
        </div>
      </div>

      <!-- PC 端师生表格 -->
      <el-table v-if="!isMobile" v-loading="loading" :data="users" stripe border>
        <el-table-column prop="username" label="学号 / 工号" width="135" />
        <el-table-column prop="realName" label="姓名" width="110" />
        <el-table-column label="角色" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="roleBadgeType(row.roleType)" size="small">{{ row.roleLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deptName" label="所属学院" width="140">
          <template #default="{ row }">{{ row.deptName || '—' }}</template>
        </el-table-column>
        <el-table-column label="行政班级 / 当前学期授课班级" min-width="230">
          <template #default="{ row }">
            <span v-if="row.roleType === 'STUDENT'">{{ row.className || '—' }}</span>
            <div v-else-if="row.roleType === 'TEACHER'" class="bound-tags">
              <template v-if="row.boundClassNames?.length">
                <el-tag
                  v-for="cname in row.boundClassNames"
                  :key="cname"
                  size="small"
                  effect="plain"
                >
                  {{ cname }}
                </el-tag>
              </template>
              <span v-else class="muted">当前学期未绑定班级</span>
            </div>
            <span v-else class="muted">全校全局数据权限</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="row.username === 'admin'"
              @change="(val: string | number | boolean) => handleStatusToggle(row, Number(val))"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.roleType === 'TEACHER'"
              link
              type="success"
              @click="openBindDrawer(row)"
            >
              分配授课班级
            </el-button>
            <el-button link type="primary" @click="openUserDialog(row)">编辑</el-button>
            <el-button link type="warning" @click="handleResetPwd(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- H5 卡片列表 -->
      <div v-else class="h5-user-list">
        <div v-for="u in users" :key="u.id" class="h5-u-card">
          <div class="h5-u-head">
            <div>
              <strong>{{ u.realName }}</strong>
              <span class="u-code">({{ u.username }})</span>
            </div>
            <el-tag size="small" :type="roleBadgeType(u.roleType)">{{ u.roleLabel }}</el-tag>
          </div>
          <div class="h5-u-meta">
            学院：{{ u.deptName || '—' }}
            <span v-if="u.roleType === 'STUDENT'"> | 班级：{{ u.className }}</span>
          </div>
          <div v-if="u.roleType === 'TEACHER'" class="h5-u-meta">
            授课班级：{{ u.boundClassNames?.length ? u.boundClassNames.join('、') : '未绑定' }}
          </div>
          <div class="h5-u-actions">
            <el-button
              v-if="u.roleType === 'TEACHER'"
              size="small"
              type="success"
              plain
              @click="openBindDrawer(u)"
            >
              分配班级
            </el-button>
            <el-button size="small" @click="openUserDialog(u)">编辑</el-button>
            <el-button size="small" type="warning" plain @click="handleResetPwd(u)">
              重置密码
            </el-button>
          </div>
        </div>
      </div>

      <div class="pager-wrap">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :small="isMobile"
          layout="total, prev, pager, next"
          @current-change="loadUsers"
        />
      </div>
    </div>

    <!-- 教师“授课班级分配抽屉”（多选穿梭框） -->
    <el-drawer
      v-model="bindDrawerVisible"
      :title="`分配授课班级 — ${currentTeacher?.realName || ''} (${currentTeacher?.username || ''})`"
      :size="isMobile ? '94%' : '680px'"
    >
      <div class="bind-drawer-body">
        <div class="sem-select-row">
          <span class="sem-lbl">目标授权学期：</span>
          <el-select
            v-model="bindSemesterCode"
            style="width: 240px"
            @change="loadTeacherBoundIds"
          >
            <el-option
              v-for="s in semesters"
              :key="s.semesterCode"
              :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
              :value="s.semesterCode"
            />
          </el-select>
        </div>

        <p class="bind-tip">
          保存后立即更新该教师在所选学期的授课班级授权范围，实时生效。
        </p>

        <!-- PC 端穿梭框 -->
        <el-transfer
          v-if="!isMobile"
          v-model="selectedClassIds"
          filterable
          filter-placeholder="搜索班级名称"
          :titles="['全校可选班级', '已绑定授课班级']"
          :data="transferClassOptions"
        />

        <!-- H5 端多选卡片列表（防小屏横向溢出） -->
        <el-checkbox-group v-else v-model="selectedClassIds" class="h5-check-list">
          <el-checkbox v-for="c in classes" :key="c.id" :value="c.id" border>
            {{ c.className }}（{{ c.deptName }}）
          </el-checkbox>
        </el-checkbox-group>

        <div class="drawer-footer">
          <el-button @click="bindDrawerVisible = false">取消</el-button>
          <el-button type="primary" :loading="savingBind" @click="saveTeacherBinding">
            保存班级授权 ({{ selectedClassIds.length }} 个班)
          </el-button>
        </div>
      </div>
    </el-drawer>

    <!-- FastExcel 拖拽导入与实时明细报告抽屉 -->
    <el-drawer
      v-model="importDrawerVisible"
      title="Excel 批量导入与行级校验报告"
      :size="isMobile ? '95%' : '680px'"
    >
      <el-radio-group v-model="importMode" style="margin-bottom: 14px">
        <el-radio-button value="STUDENT">批量导入学生账号</el-radio-button>
        <el-radio-button value="TEACHER_BIND">批量导入教师及授课班级绑定</el-radio-button>
      </el-radio-group>

      <div v-if="importMode === 'STUDENT'" class="overwrite-row">
        <span>遇到已存在学号处理策略：</span>
        <el-switch
          v-model="overwriteExisting"
          active-text="幂等更新学生信息"
          inactive-text="跳过并记入报告"
        />
      </div>

      <el-upload
        drag
        action="#"
        accept=".xlsx,.xls"
        :show-file-list="false"
        :http-request="handleExcelUpload"
      >
        <div class="upload-inner">
          <div class="up-icon"><el-icon :size="28"><UploadFilled /></el-icon></div>
          <div class="up-text">将填写好的 <strong>.xlsx</strong> 文件拖拽到此处，或点击选择上传</div>
          <div class="up-sub">
            {{
              importMode === 'STUDENT'
                ? '包含字段：学号、姓名、学院名称、专业名称、班级名称、入学年份、预计毕业日期、手机号'
                : '包含字段：工号、姓名、所属学院、手机号、学期编码、授课班级名称（支持逗号分隔多个班级）'
            }}
          </div>
        </div>
      </el-upload>

      <div v-if="importing" class="importing-bar">正在解析并导入数据，请稍候...</div>

      <!-- 导入结果明细报告 -->
      <div v-if="lastReport" class="report-panel">
        <div class="report-metrics">
          <div class="m-box">
            <div class="m-val">{{ lastReport.totalCount }}</div>
            <div class="m-lbl">解析总行数</div>
          </div>
          <div class="m-box ok">
            <div class="m-val">{{ lastReport.successCount }}</div>
            <div class="m-lbl">成功数 (新{{ lastReport.createdCount }}/更{{ lastReport.updatedCount }})</div>
          </div>
          <div class="m-box err">
            <div class="m-val">{{ lastReport.failCount }}</div>
            <div class="m-lbl">失败/跳过行数</div>
          </div>
        </div>

        <div v-if="lastReport.errorRows.length > 0" class="err-table-wrap">
          <div class="err-heading">失败与跳过行明细（共 {{ lastReport.errorRows.length }} 条）：</div>
          <el-table :data="lastReport.errorRows" size="small" border max-height="300">
            <el-table-column prop="rowNum" label="Excel行号" width="90" align="center" />
            <el-table-column prop="username" label="学号 / 工号" width="130" />
            <el-table-column prop="reason" label="详细校验原因" min-width="240" />
          </el-table>
        </div>
        <el-alert
          v-else
          type="success"
          :closable="false"
          title="全部数据行均通过校验并成功入库！"
          show-icon
        />
      </div>
    </el-drawer>

    <!-- 手动新增/编辑用户弹窗 -->
    <el-dialog
      v-model="userDialogVisible"
      :title="userForm.id ? '编辑师生账号' : '新增师生账号'"
      :width="isMobile ? '94%' : '500px'"
    >
      <el-form label-position="top">
        <div class="two-col">
          <el-form-item label="登录账号（学号/工号）" required>
            <el-input v-model="userForm.username" placeholder="如 2024010109 或 T2026009" />
          </el-form-item>
          <el-form-item label="真实姓名" required>
            <el-input v-model="userForm.realName" placeholder="请输入姓名" />
          </el-form-item>
        </div>

        <el-form-item label="系统角色" required>
          <el-radio-group v-model="userForm.roleType">
            <el-radio value="STUDENT">学生</el-radio>
            <el-radio value="TEACHER">任课教师</el-radio>
            <el-radio value="ADMIN">管理员</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item v-if="userForm.roleType === 'STUDENT'" label="所属行政班级（必填）" required>
          <el-select v-model="userForm.classId" filterable style="width: 100%">
            <el-option
              v-for="c in classes"
              :key="c.id"
              :label="`${c.className} (${c.deptName})`"
              :value="c.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item v-else label="所属二级学院">
          <el-select v-model="userForm.deptId" clearable style="width: 100%">
            <el-option v-for="d in departments" :key="d.id" :label="d.deptName" :value="d.id" />
          </el-select>
        </el-form-item>

        <div class="two-col">
          <el-form-item label="联系电话">
            <el-input v-model="userForm.phone" placeholder="手机号码" />
          </el-form-item>
          <el-form-item v-if="!userForm.id" label="自定义初始密码（可留空）">
            <el-input
              v-model="userForm.initialPassword"
              placeholder="留空按默认规则生成"
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingUser" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { adminApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import type {
  ClassItem,
  DepartmentItem,
  ExcelImportReport,
  RoleType,
  SemesterItem,
  UserItem
} from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()

const loading = ref(false)
const departments = ref<DepartmentItem[]>([])
const classes = ref<ClassItem[]>([])
const semesters = ref<SemesterItem[]>([])
const users = ref<UserItem[]>([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 12,
  roleType: undefined as string | undefined,
  deptId: undefined as number | undefined,
  classId: undefined as number | undefined,
  keyword: ''
})

// 教师授课班级分配抽屉状态
const bindDrawerVisible = ref(false)
const savingBind = ref(false)
const currentTeacher = ref<UserItem | null>(null)
const bindSemesterCode = ref('')
const selectedClassIds = ref<number[]>([])

const transferClassOptions = computed(() =>
  classes.value.map((c) => ({
    key: c.id,
    label: `${c.className}（${c.deptName}）`
  }))
)

// Excel 导入抽屉状态
const importDrawerVisible = ref(false)
const importMode = ref<'STUDENT' | 'TEACHER_BIND'>('STUDENT')
const overwriteExisting = ref(true)
const importing = ref(false)
const lastReport = ref<ExcelImportReport | null>(null)

// 用户手动新增/编辑弹窗状态
const userDialogVisible = ref(false)
const savingUser = ref(false)
const userForm = reactive({
  id: 0,
  username: '',
  realName: '',
  roleType: 'STUDENT' as RoleType,
  deptId: undefined as number | undefined,
  classId: undefined as number | undefined,
  phone: '',
  initialPassword: '',
  status: 1
})

onMounted(async () => {
  const [deptRes, classRes, semRes] = await Promise.all([
    adminApi.listDepartments(),
    adminApi.listClasses(),
    adminApi.listSemesters()
  ])
  departments.value = deptRes
  classes.value = classRes
  semesters.value = semRes
  const curSem = semRes.find((s) => s.isCurrent === 1) || semRes[0]
  bindSemesterCode.value = curSem?.semesterCode || '2026-2027-1'
  await loadUsers()
})

function reloadFirstPage() {
  query.page = 1
  loadUsers()
}

async function loadUsers() {
  loading.value = true
  try {
    const pageData = await adminApi.pageUsers({
      page: query.page,
      size: query.size,
      roleType: query.roleType || undefined,
      deptId: query.deptId,
      classId: query.classId,
      keyword: query.keyword || undefined
    })
    users.value = pageData.records
    total.value = pageData.total
  } finally {
    loading.value = false
  }
}

function roleBadgeType(role: RoleType): 'danger' | 'primary' | 'success' {
  if (role === 'ADMIN') return 'danger'
  if (role === 'TEACHER') return 'primary'
  return 'success'
}

async function handleStatusToggle(row: UserItem, status: number) {
  await adminApi.toggleUserStatus(row.id, status)
  row.status = status
  notifySuccess(status === 1 ? '账号已启用' : '账号已停用')
}

async function handleResetPwd(row: UserItem) {
  await ElMessageBox.confirm(
    `确认重置【${row.realName} (${row.username})】的密码为初始密码吗？`,
    '重置初始密码',
    { type: 'warning' }
  )
  const res = await adminApi.resetUserPassword(row.id)
  ElMessageBox.alert(
    `账号 ${row.username} 的登录密码已重置为：${res.initialPassword}`,
    '密码重置成功',
    { type: 'success' }
  )
}

async function openBindDrawer(teacher: UserItem) {
  currentTeacher.value = teacher
  bindDrawerVisible.value = true
  await loadTeacherBoundIds()
}

async function loadTeacherBoundIds() {
  if (!currentTeacher.value) return
  selectedClassIds.value = await adminApi.getTeacherClasses(
    currentTeacher.value.id,
    bindSemesterCode.value
  )
}

async function saveTeacherBinding() {
  if (!currentTeacher.value) return
  savingBind.value = true
  try {
    await adminApi.bindTeacherClasses(
      currentTeacher.value.id,
      bindSemesterCode.value,
      selectedClassIds.value
    )
    notifySuccess('教师授课班级权限已更新并同步会话')
    bindDrawerVisible.value = false
    loadUsers()
  } finally {
    savingBind.value = false
  }
}

async function handleExcelUpload(options: UploadRequestOptions) {
  importing.value = true
  lastReport.value = null
  try {
    const file = options.file as File
    if (importMode.value === 'STUDENT') {
      lastReport.value = await adminApi.importStudents(file, overwriteExisting.value)
      classes.value = await adminApi.listClasses()
    } else {
      lastReport.value = await adminApi.importTeacherBindings(file)
    }
    notifySuccess(`导入完成：成功 ${lastReport.value.successCount} 条`)
    loadUsers()
  } finally {
    importing.value = false
  }
}

function openUserDialog(row?: UserItem) {
  userForm.id = row?.id || 0
  userForm.username = row?.username || ''
  userForm.realName = row?.realName || ''
  userForm.roleType = row?.roleType || 'STUDENT'
  userForm.deptId = row?.deptId ?? departments.value[0]?.id
  userForm.classId = row?.classId ?? classes.value[0]?.id
  userForm.phone = row?.phone || ''
  userForm.initialPassword = ''
  userForm.status = row?.status ?? 1
  userDialogVisible.value = true
}

async function saveUser() {
  savingUser.value = true
  try {
    const payload = {
      username: userForm.username,
      realName: userForm.realName,
      roleType: userForm.roleType,
      deptId: userForm.deptId,
      classId: userForm.roleType === 'STUDENT' ? userForm.classId : null,
      phone: userForm.phone || null,
      initialPassword: userForm.initialPassword || undefined,
      status: userForm.status
    }
    if (userForm.id) {
      await adminApi.updateUser(userForm.id, payload)
    } else {
      await adminApi.createUser(payload)
    }
    notifySuccess('师生用户信息已保存')
    userDialogVisible.value = false
    loadUsers()
  } finally {
    savingUser.value = false
  }
}
</script>

<style scoped>
.users-import-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.import-center-card {
  background: var(--aura-banner-grad);
  color: #ffffff;
  border-radius: 16px;
  padding: 16px 20px;
}

.import-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.sec-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #ffffff;
}

.sec-desc {
  margin: 4px 0 0;
  font-size: 12.5px;
  color: rgba(226, 232, 240, 0.88);
}

.tpl-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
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
  align-items: center;
  margin-bottom: 16px;
}

.filter-right {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.bound-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.muted {
  color: var(--text-muted);
  font-size: 12px;
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.bind-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.sem-select-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sem-lbl {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.bind-tip {
  font-size: 12.5px;
  color: var(--text-secondary);
  margin: 0;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 8px 12px;
  border-radius: 8px;
}

.h5-check-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.drawer-footer {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.overwrite-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 12px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 8px 12px;
  border-radius: 8px;
}

.upload-inner {
  padding: 14px 8px;
}

.up-icon {
  font-size: 32px;
  margin-bottom: 6px;
}

.up-text {
  font-size: 14px;
  color: var(--text-primary);
}

.up-sub {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 6px;
  line-height: 1.5;
}

.importing-bar {
  margin-top: 12px;
  font-size: 13px;
  color: var(--aura-primary);
  font-weight: 600;
}

.report-panel {
  margin-top: 18px;
  border-top: 1px solid var(--border-outer);
  padding-top: 16px;
}

.report-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 14px;
}

.m-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 10px;
  text-align: center;
  color: var(--text-primary);
}

.m-box.ok {
  background: var(--status-ok-bg);
  border-color: var(--status-ok-border);
  color: var(--status-ok-text);
}

.m-box.err {
  background: var(--status-danger-bg);
  border-color: var(--status-danger-border);
  color: var(--status-danger-text);
}

.m-val {
  font-size: 20px;
  font-weight: 800;
}

.m-lbl {
  font-size: 11.5px;
  margin-top: 2px;
}

.err-heading {
  font-size: 13px;
  font-weight: 700;
  color: var(--status-danger-text);
  margin-bottom: 8px;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.h5-user-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-u-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  background: var(--bg-subtle);
}

.h5-u-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.u-code {
  font-size: 12px;
  color: var(--text-muted);
  margin-left: 6px;
}

.h5-u-meta {
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.h5-u-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
</style>
