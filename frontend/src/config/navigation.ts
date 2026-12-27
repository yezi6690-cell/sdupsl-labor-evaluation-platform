import type { RoleType } from '@/types/api'

export interface NavItem {
  path: string
  title: string
  shortTitle: string
  subtitle?: string
  group?: Partial<Record<RoleType, string>>
  badge?: string
  icon: string
  vantIcon: string
  roles: RoleType[]
  order?: Partial<Record<RoleType, number>>
  tabBar?: boolean
}

export const CORE_IMPLEMENTED_NAV_ITEMS: NavItem[] = [
  // --- 管理员业务导航 ---
  {
    path: '/admin/org-dict',
    title: '学院与学期管理',
    shortTitle: '学院学期',
    subtitle: '二级学院与当前学期配置',
    group: { ADMIN: '组织与学籍底座' },
    icon: 'School',
    vantIcon: 'hotel-o',
    roles: ['ADMIN'],
    order: { ADMIN: 10 },
    tabBar: true
  },
  {
    path: '/admin/classes',
    title: '班级与归档周期',
    shortTitle: '班级归档',
    subtitle: '行政班级与七年封存周期',
    group: { ADMIN: '组织与学籍底座' },
    icon: 'Collection',
    vantIcon: 'cluster-o',
    roles: ['ADMIN'],
    order: { ADMIN: 20 }
  },
  {
    path: '/admin/users',
    title: '师生账号管理',
    shortTitle: '师生管理',
    subtitle: '花名册导入与多班授权',
    group: { ADMIN: '组织与学籍底座' },
    icon: 'UserFilled',
    vantIcon: 'friends-o',
    roles: ['ADMIN'],
    order: { ADMIN: 30 }
  },
  {
    path: '/admin/events',
    title: '校内实践活动',
    shortTitle: '校内活动',
    subtitle: '动态报名与资料包导出',
    group: { ADMIN: '实践运营与采集' },
    icon: 'Flag',
    vantIcon: 'flag-o',
    roles: ['ADMIN'],
    order: { ADMIN: 40 },
    tabBar: true
  },
  {
    path: '/admin/crawler',
    title: '公开活动采集',
    shortTitle: '公开采集',
    subtitle: '山政官网通知智能聚合',
    group: { ADMIN: '实践运营与采集' },
    icon: 'Connection',
    vantIcon: 'guide-o',
    roles: ['ADMIN'],
    order: { ADMIN: 50 },
    tabBar: true
  },

  // --- 教师业务导航 ---
  {
    path: '/teacher/classes',
    title: '我的授课班级',
    shortTitle: '授课班级',
    subtitle: '所辖班级与学生花名册',
    group: { TEACHER: '班级与考核评阅' },
    icon: 'Reading',
    vantIcon: 'notes-o',
    roles: ['TEACHER'],
    order: { TEACHER: 10 },
    tabBar: true
  },
  {
    path: '/teacher/handbooks',
    title: '评价手册批阅',
    shortTitle: '手册批阅',
    subtitle: '分屏五维打分与全班归档',
    group: { TEACHER: '班级与考核评阅' },
    icon: 'DocumentChecked',
    vantIcon: 'description-o',
    roles: ['TEACHER'],
    order: { TEACHER: 20 },
    tabBar: true
  },
  {
    path: '/teacher/logs',
    title: '班级实践动态',
    shortTitle: '班级动态',
    subtitle: '本班平时图文过程审阅',
    group: { TEACHER: '班级与考核评阅' },
    icon: 'Notebook',
    vantIcon: 'records-o',
    roles: ['TEACHER'],
    order: { TEACHER: 30 },
    tabBar: true
  },

  // --- 学生业务导航 ---
  {
    path: '/student/activities',
    title: '实践活动中心',
    shortTitle: '活动中心',
    subtitle: '官网通知与校内活动报名',
    group: { STUDENT: '实践纪实与考核', TEACHER: '课程教学与研讨' },
    icon: 'Flag',
    vantIcon: 'flag-o',
    roles: ['STUDENT', 'TEACHER'],
    order: { STUDENT: 10, TEACHER: 60 },
    tabBar: true
  },
  {
    path: '/student/logs',
    title: '平时实践记录',
    shortTitle: '实践记录',
    subtitle: '分阶段实拍图文动态积累',
    group: { STUDENT: '实践纪实与考核' },
    icon: 'Notebook',
    vantIcon: 'records-o',
    roles: ['STUDENT'],
    order: { STUDENT: 20 },
    tabBar: true
  },
  {
    path: '/student/handbook',
    title: '劳动评价手册',
    shortTitle: '评价手册',
    subtitle: '四步在线填报与Word导出',
    group: { STUDENT: '实践纪实与考核' },
    icon: 'DocumentChecked',
    vantIcon: 'description-o',
    roles: ['STUDENT'],
    order: { STUDENT: 30 },
    tabBar: true
  },

  // --- 教学协同与互动 ---
  {
    path: '/course-resources',
    title: '课程学习资源',
    shortTitle: '课程资源',
    subtitle: '慕课导学与课件在线预览',
    group: {
      STUDENT: '课程研学与社区',
      TEACHER: '课程教学与研讨',
      ADMIN: '实践运营与采集'
    },
    icon: 'VideoPlay',
    vantIcon: 'play-circle-o',
    roles: ['TEACHER', 'STUDENT', 'ADMIN'],
    order: { STUDENT: 40, TEACHER: 40, ADMIN: 60 }
  },
  {
    path: '/discussions',
    title: '心得互动社区',
    shortTitle: '心得社区',
    subtitle: '专题征集与师评红章互动',
    group: {
      STUDENT: '课程研学与社区',
      TEACHER: '课程教学与研讨',
      ADMIN: '实践运营与采集'
    },
    icon: 'ChatDotRound',
    vantIcon: 'chat-o',
    roles: ['TEACHER', 'STUDENT', 'ADMIN'],
    order: { STUDENT: 50, TEACHER: 50, ADMIN: 70 }
  },

  // --- 年度成长与个人档案 ---
  {
    path: '/student/annual-report',
    title: '年度成长回顾',
    shortTitle: '年度报告',
    subtitle: '七幕剧院放映与典藏长图',
    group: { STUDENT: '成长画像与档案' },
    badge: '典藏',
    icon: 'DataAnalysis',
    vantIcon: 'chart-trending-o',
    roles: ['STUDENT'],
    order: { STUDENT: 60 }
  },
  {
    path: '/workspace',
    title: '个人档案中心',
    shortTitle: '个人档案',
    subtitle: '学籍状态与密码头像设置',
    group: { STUDENT: '成长画像与档案' },
    icon: 'Postcard',
    vantIcon: 'user-circle-o',
    roles: ['STUDENT'],
    order: { STUDENT: 70 }
  },
  {
    path: '/profile',
    title: '个人账户设置',
    shortTitle: '账户设置',
    subtitle: '教职工档案与安全密码',
    group: { TEACHER: '账户与系统设置', ADMIN: '账户与系统运维' },
    icon: 'User',
    vantIcon: 'contact-o',
    roles: ['ADMIN', 'TEACHER'],
    order: { TEACHER: 80, ADMIN: 80 }
  }
]

export const MILESTONE_NAV_ITEMS: NavItem[] = [
  {
    path: '/m5/archive-ops',
    title: '归档运维中心',
    shortTitle: '归档运维',
    subtitle: '毕业封存与到期清理策略',
    group: { ADMIN: '账户与系统运维' },
    badge: '规划',
    icon: 'Box',
    vantIcon: 'shield-o',
    roles: ['ADMIN'],
    order: { ADMIN: 90 }
  }
]
