import { createRouter, createWebHashHistory } from 'vue-router'
import { isAuthenticated, getUser } from '@/utils/auth'

const roleDefaultHome = {
  ELDER: '/elder/dashboard',
  FAMILY: '/family/dashboard',
  VOLUNTEER: '/volunteer/task-hall',
  COMMUNITY_ADMIN: '/community/dashboard',
  SUPER_ADMIN: '/community/community-manage'
}

function getDefaultHome(roles) {
  if (!roles || roles.length === 0) return '/login'
  for (const role of roles) {
    if (roleDefaultHome[role]) return roleDefaultHome[role]
  }
  return '/login'
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/login/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/elder',
    component: () => import('../views/layout/MobileLayout.vue'),
    meta: { roles: ['ELDER'] },
    redirect: '/elder/dashboard',
    children: [
      { path: 'dashboard', name: 'ElderDashboard', component: () => import('../views/elder/Dashboard.vue') },
      { path: 'medication', name: 'ElderMedication', component: () => import('../views/elder/Medication.vue') },
      { path: 'medical-records', name: 'ElderMedicalRecords', component: () => import('../views/elder/MedicalRecord.vue') },
      { path: 'sos', name: 'ElderSos', component: () => import('../views/elder/Sos.vue') },
      { path: 'announcements', name: 'ElderAnnouncements', component: () => import('../views/elder/Announcements.vue') },
      { path: 'activities', name: 'ElderActivities', component: () => import('../views/elder/Activities.vue') },
      { path: 'tasks', name: 'ElderTasks', component: () => import('../views/elder/Tasks.vue') },
      { path: 'chat', name: 'ElderChat', component: () => import('../views/common/Chat.vue') }
    ]
  },
  {
    path: '/family',
    component: () => import('../views/layout/MobileLayout.vue'),
    meta: { roles: ['FAMILY'] },
    redirect: '/family/dashboard',
    children: [
      { path: 'dashboard', name: 'FamilyDashboard', component: () => import('../views/family/Dashboard.vue') },
      { path: 'health-detail/:elderId', name: 'FamilyHealthDetail', component: () => import('../views/family/HealthDetail.vue') },
      { path: 'medical-records', name: 'FamilyMedicalRecords', component: () => import('../views/family/MedicalRecord.vue') },
      { path: 'risks', name: 'FamilyRisks', component: () => import('../views/family/Risks.vue') },
      { path: 'tasks', name: 'FamilyTasks', component: () => import('../views/family/Tasks.vue') },
      { path: 'bindings', name: 'FamilyBindings', component: () => import('../views/family/Bindings.vue') },
      { path: 'chat', name: 'FamilyChat', component: () => import('../views/common/Chat.vue') },
      { path: 'announcements', name: 'FamilyAnnouncements', component: () => import('../views/elder/Announcements.vue') }
    ]
  },
  {
    path: '/volunteer',
    component: () => import('../views/layout/MobileLayout.vue'),
    meta: { roles: ['VOLUNTEER'] },
    redirect: '/volunteer/task-hall',
    children: [
      { path: 'task-hall', name: 'VolunteerTaskHall', component: () => import('../views/volunteer/TaskHall.vue') },
      { path: 'my-tasks', name: 'VolunteerMyTasks', component: () => import('../views/volunteer/MyTasks.vue') },
      { path: 'service/:assignmentId', name: 'VolunteerService', component: () => import('../views/volunteer/ServiceExecution.vue') },
      { path: 'hours', name: 'VolunteerHours', component: () => import('../views/volunteer/VolunteerHours.vue') },
      { path: 'chat', name: 'VolunteerChat', component: () => import('../views/common/Chat.vue') },
      { path: 'announcements', name: 'VolunteerAnnouncements', component: () => import('../views/elder/Announcements.vue') }
    ]
  },
  {
    path: '/community',
    component: () => import('../views/layout/AdminLayout.vue'),
    meta: { roles: ['COMMUNITY_ADMIN', 'SUPER_ADMIN'] },
    redirect: '/community/dashboard',
    children: [
      { path: 'dashboard', name: 'CommunityDashboard', component: () => import('../views/community/Dashboard.vue'), meta: { roles: ['COMMUNITY_ADMIN'] } },
      { path: 'elders', name: 'CommunityElders', component: () => import('../views/community/elder-manage/ElderList.vue') },
      { path: 'elders/:id', name: 'CommunityElderDetail', component: () => import('../views/community/elder-manage/ElderDetail.vue') },
      { path: 'announcements', name: 'CommunityAnnouncements', component: () => import('../views/community/announcement/AnnouncementList.vue') },
      { path: 'announcements/edit/:id?', name: 'CommunityAnnouncementEdit', component: () => import('../views/community/announcement/AnnouncementEdit.vue') },
      { path: 'activities', name: 'CommunityActivities', component: () => import('../views/community/activity/ActivityList.vue') },
      { path: 'activities/edit/:id?', name: 'CommunityActivityEdit', component: () => import('../views/community/activity/ActivityEdit.vue') },
      { path: 'tasks', name: 'CommunityTasks', component: () => import('../views/community/task/TaskList.vue') },
      { path: 'volunteers', name: 'CommunityVolunteers', component: () => import('../views/community/volunteer/VolunteerList.vue') },
      { path: 'sos', name: 'CommunitySos', component: () => import('../views/community/sos/SosList.vue') },
      { path: 'chat', name: 'CommunityChat', component: () => import('../views/common/Chat.vue') },
      { path: 'settings', name: 'CommunitySettings', component: () => import('../views/community/settings/CommunitySettings.vue') },
      { path: 'community-manage', name: 'CommunityManage', component: () => import('../views/community/settings/CommunityManage.vue'), meta: { roles: ['SUPER_ADMIN'] } },
      { path: 'community-manage/admins', name: 'AdminManage', component: () => import('../views/community/settings/AdminManage.vue'), meta: { roles: ['SUPER_ADMIN'] } },
      { path: 'families', name: 'FamilyList', component: () => import('../views/community/families/FamilyList.vue') },
      { path: 'families/review', name: 'BindingReview', component: () => import('../views/community/families/BindingReview.vue'), meta: { roles: ['COMMUNITY_ADMIN'] } }
    ]
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('../views/common/Chat.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('../views/common/Profile.vue'),
    meta: { requiresAuth: true }
  },
  { path: '/', redirect: '/login' },
  { path: '/:pathMatch(.*)*', name: 'NotFound', redirect: '/login' }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to, from, next) => {
  // 安全获取用户信息
  let user = null
  try { user = getUser() } catch (e) { user = null }

  document.title = to.meta?.title || '养老社区健康管理系统'

  if (!isAuthenticated() || !user) {
    if (to.path !== '/login') return next('/login')
    return next()
  }

  if (to.path === '/login') {
    return next(getDefaultHome(user?.roles || []))
  }

  const allowedRoles = to.meta?.roles
  const userRoles = user?.roles || []
  if (allowedRoles) {
    if (!userRoles.some(role => allowedRoles.includes(role))) {
      return next(getDefaultHome(userRoles))
    }
  }
  next()
})

export default router
