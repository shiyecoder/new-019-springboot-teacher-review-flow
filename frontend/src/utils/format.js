// 全局格式化函数：全系统统一调用，页面里不再各自拼字符串
export function formatDateTime(value) {
  if (!value) return '—'
  const s = String(value).replace('T', ' ')
  return s.length >= 19 ? s.slice(0, 19) : s
}

export function formatDate(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 10)
}

/** 分数：保留两位，空值显示破折号 */
export function formatScore(value) {
  if (value === null || value === undefined || value === '') return '—'
  const n = Number(value)
  return Number.isNaN(n) ? '—' : n.toFixed(2)
}

export function formatNumber(value, digits = 0) {
  if (value === null || value === undefined || value === '') return '0'
  const n = Number(value)
  return Number.isNaN(n) ? '0' : n.toFixed(digits)
}

export function formatPercent(value, digits = 0) {
  const n = Number(value || 0)
  return `${n.toFixed(digits)}%`
}

/** 空值统一显示破折号 */
export function dash(value) {
  return value === null || value === undefined || value === '' ? '—' : value
}

// ---------------- 状态字典（与后端 tinyint 一一对应） ----------------
export const NOTICE_STATUS = {
  0: { text: '未开始', type: 'default' },
  1: { text: '申报中', type: 'brand' },
  2: { text: '评审中', type: 'warning' },
  3: { text: '已结束', type: 'info' }
}

export const AUDIT_STATUS = {
  0: { text: '待审', type: 'warning' },
  1: { text: '通过', type: 'success' },
  2: { text: '退回', type: 'danger' }
}

export const FINAL_STATUS = {
  0: { text: '评审中', type: 'brand' },
  1: { text: '通过', type: 'success' },
  2: { text: '未通过', type: 'danger' }
}

export const TASK_STATUS = {
  0: { text: '待评', type: 'warning' },
  1: { text: '已评', type: 'success' }
}

export const PUBLISH_STATUS = {
  0: { text: '草稿', type: 'default' },
  1: { text: '已发布', type: 'success' },
  2: { text: '已下线', type: 'info' }
}

export const ROLE_LABEL = {
  admin: '系统管理员',
  hr: '人事处',
  college: '学院初审员',
  expert: '评审专家',
  teacher: '申报教师'
}

/** 申报总进度文案：把三个状态位合成一句话 */
export function progressText(row) {
  if (row.finalStatus === 1) return '已通过'
  if (row.finalStatus === 2) return '未通过'
  if (row.collegeStatus === 2) return '学院退回补正'
  if (row.collegeStatus === 0) return '待学院初审'
  if (row.hrStatus === 2) return '人事退回补正'
  if (row.hrStatus === 0) return '待人事复审'
  if (row.totalScore !== null && row.totalScore !== undefined) return '专家评审完成'
  return '专家评审中'
}
