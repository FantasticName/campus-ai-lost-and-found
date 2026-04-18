import request from './axios'

export const getUserPage = (params) => request.get('/admin/user/page', { params })
export const banUser = (userId, status) => request.post('/admin/user/ban', null, { params: { userId, status } })
export const getItemPage = (params) => request.get('/admin/item/page', { params })
export const deleteAdminItem = (id) => request.delete(`/admin/item/${id}`)
export const getReportPage = (params) => request.get('/admin/report/page', { params })
export const auditReport = (reportId, status) => request.post('/admin/report/audit', null, { params: { reportId, status } })
export const getStatistics = () => request.get('/admin/statistics')
