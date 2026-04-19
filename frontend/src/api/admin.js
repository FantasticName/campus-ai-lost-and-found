import request from './axios'

export const getUserPage = (params) => request.get('/admin/user/page', { params })
export const banUser = (userId, status) => request.post('/admin/user/ban', null, { params: { userId, status } })
export const getItemPage = (params) => request.get('/admin/item/page', { params })
export const deleteAdminItem = (id) => request.delete(`/admin/item/${id}`)
export const deleteItem = deleteAdminItem // 别名，兼容旧代码
export const getReportPage = (params) => request.get('/admin/report/page', { params })
export const auditReport = (reportId, status) => request.post('/admin/report/audit', null, { params: { reportId, status } })
export const getTopRequestPage = (params) => request.get('/admin/top/page', { params })
export const auditTopRequest = (id, status) => request.post('/admin/top/audit', null, { params: { id, status } })
export const getTodoCount = () => request.get('/admin/todo/count')
export const getBannedUserPage = (params) => request.get('/admin/user/banned', { params })
export const deleteAdminComment = (id) => request.delete(`/admin/comment/${id}`)
export const getStatistics = () => request.get('/admin/statistics')
