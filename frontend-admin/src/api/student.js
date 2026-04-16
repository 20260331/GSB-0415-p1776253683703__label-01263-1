import request from '@/utils/request'

export function getStudentPage(params) {
  const { pageNum, pageSize, ...rest } = params || {}
  const apiParams = { current: pageNum ?? 1, size: pageSize ?? 10 }
  // 过滤掉空值参数，避免传递空字符串给后端
  Object.keys(rest).forEach(key => {
    if (rest[key] !== '' && rest[key] !== null && rest[key] !== undefined) {
      apiParams[key] = rest[key]
    }
  })
  return request({ url: '/student/page', method: 'get', params: apiParams })
}

export function getStudentDetail(id) {
  return request({ url: `/student/${id}`, method: 'get' })
}

export function addStudent(data) {
  return request({ url: '/student', method: 'post', data })
}

export function updateStudent(data) {
  return request({ url: '/student', method: 'put', data })
}

export function getUnallocatedStudents(params) {
  return request({ url: '/student/unallocated', method: 'get', params })
}

export function importStudent(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/student/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportStudent(params, ids) {
  return request({
    url: '/student/export',
    method: 'get',
    params: { ...params, ids: ids?.join(',') },
    responseType: 'blob'
  })
}

export function downloadStudentTemplate() {
  return request({
    url: '/student/template',
    method: 'get',
    responseType: 'blob'
  })
}
