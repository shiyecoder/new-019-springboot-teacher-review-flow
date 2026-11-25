import http from './request'

// 全系统接口清单（与后端 Controller 一一对应）
export const api = {
  // 认证与个人中心
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout'),
  profile: () => http.get('/auth/profile'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data),
  menus: () => http.get('/auth/menus'),
  dict: (type) => http.get(`/dict/${type}`),

  // 评审通知
  reviewNoticePage: (params) => http.get('/review-notice/page', { params }),
  reviewNoticeList: () => http.get('/review-notice/list'),
  reviewNoticeDetail: (id) => http.get(`/review-notice/${id}`),
  reviewNoticeSave: (data, id) => (id ? http.put(`/review-notice/${id}`, data) : http.post('/review-notice', data)),
  reviewNoticeStatus: (id, status) => http.put(`/review-notice/${id}/status`, { status }),
  reviewNoticeDelete: (id) => http.delete(`/review-notice/${id}`),

  // 站内公告
  noticePage: (params) => http.get('/notice/page', { params }),
  noticeList: () => http.get('/notice/list'),
  noticeSave: (data, id) => (id ? http.put(`/notice/${id}`, data) : http.post('/notice', data)),
  noticeStatus: (id, status) => http.put(`/notice/${id}/status`, { status }),
  noticeDelete: (id) => http.delete(`/notice/${id}`),

  // 申报
  appPage: (params) => http.get('/application/page', { params }),
  appDetail: (id) => http.get(`/application/${id}`),
  appProgress: (id) => http.get(`/application/${id}/progress`),
  appMaterials: (id) => http.get(`/application/${id}/materials`),
  appMine: () => http.get('/application/mine'),
  appPrecheck: (data) => http.post('/application/precheck', data),
  appCreate: (data) => http.post('/application', data),
  appUpdate: (id, data) => http.put(`/application/${id}`, data),
  appDelete: (id) => http.delete(`/application/${id}`),
  materialAdd: (data) => http.post('/application/material', data),
  materialDelete: (id) => http.delete(`/application/material/${id}`),

  // 审核
  auditCollege: (id, data) => http.put(`/audit/college/${id}`, data),
  auditHr: (id, data) => http.put(`/audit/hr/${id}`, data),
  auditHrBatch: (data) => http.put('/audit/hr/batch', data),

  // 专家
  expertPage: (params) => http.get('/expert/page', { params }),
  expertSave: (data, id) => (id ? http.put(`/expert/${id}`, data) : http.post('/expert', data)),
  expertToggle: (id) => http.put(`/expert/${id}/available`),
  expertDraw: (data) => http.post('/expert/draw', data),
  expertTasks: (appId) => http.get(`/expert/tasks/${appId}`),
  expertRevoke: (appId) => http.delete(`/expert/tasks/${appId}`),

  // 评审
  myTasks: (params) => http.get('/review/my-tasks', { params }),
  taskDetail: (id) => http.get(`/review/task/${id}`),
  reviewSubmit: (data) => http.post('/review/submit', data),
  reviewResult: (params) => http.get('/review/result', { params }),
  reviewDetail: (appId) => http.get(`/review/detail/${appId}`),
  reviewPublish: (data) => http.post('/review/publish', data),

  // 统计
  statsOverview: () => http.get('/stats/overview'),
  statsCollege: () => http.get('/stats/college'),

  // 系统管理
  userPage: (params) => http.get('/system/user/page', { params }),
  userSave: (data, id) => (id ? http.put(`/system/user/${id}`, data) : http.post('/system/user', data)),
  userResetPwd: (id, password) => http.put(`/system/user/${id}/password`, { password }),
  userToggle: (id) => http.put(`/system/user/${id}/status`),
  roleList: () => http.get('/system/role/list'),
  roleSave: (data) => http.post('/system/role', data),
  roleMenus: (id) => http.get(`/system/role/${id}/menus`),
  roleAssign: (id, menuIds) => http.put(`/system/role/${id}/menus`, { menuIds }),
  menuTree: () => http.get('/system/menu/tree'),
  menuAssignable: () => http.get('/system/menu/assignable'),
  collegeList: () => http.get('/system/college/list'),
  collegeSave: (data) => http.post('/system/college', data),
  collegeDelete: (id) => http.delete(`/system/college/${id}`),
  logPage: (params) => http.get('/system/log/page', { params })
}

export default api
