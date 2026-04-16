import request from '@/utils/request'

export function getPendingStudentPage(params) {
  const { pageNum, pageSize, ...rest } = params || {}
  const apiParams = { ...rest, current: pageNum ?? 1, size: pageSize ?? 10 }
  return request({ url: '/pending-student/page', method: 'get', params: apiParams })
}

export function getPendingStudentStats() {
  return request({ url: '/pending-student/stats', method: 'get' })
}

export function importAllPendingStudents() {
  return request({ url: '/pending-student/import-all', method: 'post' })
}

export function addPendingStudentsByCondition(data) {
  return request({ url: '/pending-student/add', method: 'post', params: data })
}

export function addPendingStudentsByIds(studentIds) {
  return request({ url: '/pending-student/add-by-ids', method: 'post', data: studentIds })
}

export function importPendingStudentFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/pending-student/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportPendingStudents(params) {
  return request({
    url: '/pending-student/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

export function downloadPendingStudentTemplate() {
  return request({
    url: '/pending-student/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function deletePendingStudent(id) {
  return request({ url: `/pending-student/${id}`, method: 'delete' })
}

export function batchDeletePendingStudent(ids) {
  return request({ url: '/pending-student/batch', method: 'delete', data: ids })
}
