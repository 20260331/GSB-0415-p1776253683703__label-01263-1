import request from '@/utils/request'

export function getAttendanceRulePage(params) {
  return request({ url: '/attendance/rule/page', method: 'get', params })
}

export function addAttendanceRule(data) {
  return request({
    url: '/attendance/rule',
    method: 'post',
    data: JSON.parse(JSON.stringify(data)),
    headers: { 'Content-Type': 'application/json; charset=UTF-8' }
  })
}

export function updateAttendanceRule(data) {
  return request({
    url: '/attendance/rule',
    method: 'put',
    data: JSON.parse(JSON.stringify(data)),
    headers: { 'Content-Type': 'application/json; charset=UTF-8' }
  })
}

export function updateAttendanceRuleStatus(id, status) {
  return request({ url: `/attendance/rule/${id}/status`, method: 'patch', params: { status } })
}

export function deleteAttendanceRule(id) {
  return request({ url: `/attendance/rule/${id}`, method: 'delete' })
}

export function getAttendancePointPage(params) {
  return request({ url: '/attendance/point/page', method: 'get', params })
}

export function addAttendancePoint(data) {
  return request({ url: '/attendance/point', method: 'post', data })
}

export function updateAttendancePoint(data) {
  return request({ url: '/attendance/point', method: 'put', data })
}

export function updateAttendancePointStatus(id, status) {
  return request({ url: `/attendance/point/${id}/status`, method: 'patch', params: { status } })
}

export function deleteAttendancePoint(id) {
  return request({ url: `/attendance/point/${id}`, method: 'delete' })
}

export function getAttendanceRecordPage(params) {
  return request({ url: '/attendance/record/page', method: 'get', params })
}

export function faceCheck(data) {
  return request({ url: '/attendance/face-check', method: 'post', data })
}
