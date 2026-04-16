import request from '@/utils/request'

export function getDepartments() {
  return request({ url: '/org/departments', method: 'get' })
}

export function getMajors(departmentId) {
  return request({ url: '/org/majors', method: 'get', params: { departmentId } })
}

export function getClasses(majorId, grade) {
  return request({ url: '/org/classes', method: 'get', params: { majorId, grade } })
}

export function getGrades() {
  return request({ url: '/org/grades', method: 'get' })
}

export function getOrgTree() {
  return request({ url: '/org/tree', method: 'get' })
}

export function getAreaTree() {
  return request({ url: '/org/area-tree', method: 'get' })
}
