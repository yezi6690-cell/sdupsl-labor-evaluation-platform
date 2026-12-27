import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import ResponsiveShell from '@/layouts/ResponsiveShell.vue'
import { useAuthStore } from '@/stores/authStore'
import type { RoleType } from '@/types/api'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '统一身份登录' }
  },
  {
    path: '/',
    component: ResponsiveShell,
    children: [
      {
        path: '',
        redirect: '/workspace'
      },
      {
        path: 'admin/org-dict',
        name: 'AdminOrgDict',
        component: () => import('@/views/admin/DeptSemesterView.vue'),
        meta: { title: '学院与学期管理', roles: ['ADMIN'] as RoleType[] }
      },
      {
        path: 'admin/classes',
        name: 'AdminClasses',
        component: () => import('@/views/admin/ClassArchiveView.vue'),
        meta: { title: '行政班级与归档周期', roles: ['ADMIN'] as RoleType[] }
      },
      {
        path: 'admin/users',
        name: 'AdminUsers',
        component: () => import('@/views/admin/UserImportCenterView.vue'),
        meta: { title: '师生管理与批量导入', roles: ['ADMIN'] as RoleType[] }
      },
      {
        path: 'teacher/classes',
        name: 'TeacherClasses',
        component: () => import('@/views/teacher/TeacherClassesView.vue'),
        meta: { title: '我的授课班级与花名册', roles: ['TEACHER', 'ADMIN'] as RoleType[] }
      },
      {
        path: 'workspace',
        name: 'StudentWorkspace',
        component: () => import('@/views/common/WorkspaceProfileView.vue'),
        meta: { title: '学生工作台与个人档案', roles: ['STUDENT', 'TEACHER', 'ADMIN'] as RoleType[] }
      },
      {
        path: 'profile',
        name: 'UserProfile',
        component: () => import('@/views/common/WorkspaceProfileView.vue'),
        meta: { title: '个人中心与图片压缩联调', roles: ['ADMIN', 'TEACHER', 'STUDENT'] as RoleType[] }
      },

      // --- 第二阶段（M2）实装业务页面 ---
      {
        path: 'admin/events',
        name: 'AdminInternalEvents',
        component: () => import('@/views/admin/AdminInternalEventView.vue'),
        meta: { title: '校内实践活动与打包中心', roles: ['ADMIN'] as RoleType[] }
      },
      {
        path: 'admin/crawler',
        name: 'AdminCrawler',
        component: () => import('@/views/admin/AdminCrawlerView.vue'),
        meta: { title: '官网爬虫与公开活动管理', roles: ['ADMIN'] as RoleType[] }
      },
      {
        path: 'student/activities',
        name: 'StudentActivities',
        component: () => import('@/views/student/ActivityCenterView.vue'),
        meta: { title: '实践活动中心', roles: ['STUDENT', 'TEACHER', 'ADMIN'] as RoleType[] }
      },
      {
        path: 'student/logs',
        name: 'StudentPracticeLogs',
        component: () => import('@/views/student/PracticeLogbookView.vue'),
        meta: { title: '平时实践记录库', roles: ['STUDENT'] as RoleType[] }
      },
      {
        path: 'teacher/logs',
        name: 'TeacherPracticeLogs',
        component: () => import('@/views/teacher/TeacherPracticeLogsView.vue'),
        meta: { title: '班级平时实践动态', roles: ['TEACHER', 'ADMIN'] as RoleType[] }
      },

      // --- 第三阶段（M3）《劳动修养评价手册》与标准 Word 导出 ---
      {
        path: 'student/handbook',
        name: 'StudentHandbook',
        component: () => import('@/views/student/HandbookWorkspaceView.vue'),
        meta: { title: '劳动修养评价手册工作台', roles: ['STUDENT'] as RoleType[] }
      },
      {
        path: 'teacher/handbooks',
        name: 'TeacherHandbooks',
        component: () => import('@/views/teacher/TeacherHandbookListView.vue'),
        meta: { title: '班级评价手册分屏批阅台', roles: ['TEACHER', 'ADMIN'] as RoleType[] }
      },

      // --- 第四阶段（M4）实践教学资源、活动心得讨论组与学生年度成长报告 ---
      {
        path: 'course-resources',
        name: 'CourseResources',
        component: () => import('@/views/common/CourseResourceView.vue'),
        meta: { title: '实践课程资源中心', roles: ['TEACHER', 'STUDENT', 'ADMIN'] as RoleType[] }
      },
      {
        path: 'discussions',
        name: 'DiscussionCommunity',
        component: () => import('@/views/common/DiscussionCommunityView.vue'),
        meta: { title: '活动心得征集与讨论组', roles: ['TEACHER', 'STUDENT', 'ADMIN'] as RoleType[] }
      },
      {
        path: 'student/annual-report',
        name: 'StudentAnnualReport',
        component: () => import('@/views/student/AnnualReportView.vue'),
        meta: { title: '我的年度劳动成长报告', roles: ['STUDENT'] as RoleType[] }
      },

      // --- 第五阶段（M5）归档运维规范空状态占位页 ---
      {
        path: 'm5/archive-ops',
        name: 'M5ArchiveOps',
        component: () => import('@/views/common/MilestonePlaceholderView.vue'),
        meta: {
          title: '归档运维中心',
          stage: 'M5',
          cycle: '第五阶段（第 10~11 周）交付',
          summary: '在校 4 年 + 毕业后 3 年（合计 7 届同时在线）全生命周期档案自动封存、SHA-256 校验与到期离线导出清理。',
          points: [
            '到达毕业日期自动触发班级封存批处理，固化最终版 .docx 与 SHA-256 防篡改摘要',
            '毕业 3 年内按届别-学院-班级-学号秒级在线检索调阅与整班打包下载',
            '满“毕业+3年”到期班级清单提醒、学院级离线冷备包导出与对象存储空间释放'
          ],
          roles: ['ADMIN'] as RoleType[]
        }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore()

  if (to.meta.public) {
    if (authStore.isAuthenticated && to.path === '/login') {
      if (!authStore.profile) {
        try {
          await authStore.fetchMe()
        } catch {
          return true
        }
      }
      return authStore.defaultHomeRoute()
    }
    return true
  }

  if (!authStore.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!authStore.profile) {
    try {
      await authStore.fetchMe()
    } catch {
      return '/login'
    }
  }

  const allowedRoles = to.meta.roles as RoleType[] | undefined
  const userRole = authStore.roleType
  if (allowedRoles && userRole && !allowedRoles.includes(userRole)) {
    ElMessage.warning('无权访问该角色模块，已为您跳转至本人工作台')
    return authStore.defaultHomeRoute()
  }

  if (to.path === '/workspace' && userRole && userRole !== 'STUDENT') {
    return authStore.defaultHomeRoute()
  }

  return true
})

export default router
