import request from '@/utils/request'

export function getAllocationStudentPage(params) {
  const { pageNum, pageSize, ...rest } = params || {}
  const apiParams = { ...rest, current: pageNum ?? 1, size: pageSize ?? 10 }
  return request({ url: '/allocation/students/page', method: 'get', params: apiParams })
}

export function assignBed(data) {
  return request({ url: '/allocation/assign', method: 'post', data })
}

export function transferBed(studentId, newBedId) {
  return request({ url: '/allocation/transfer', method: 'post', params: { studentId, newBedId } })
}

export function checkoutStudent(studentId) {
  return request({ url: '/allocation/checkout', method: 'post', params: { studentId } })
}

export function autoAssign(campusId) {
  return request({ url: '/allocation/auto-assign', method: 'post', params: { campusId }, skipGlobalError: true })
}

export function getAvailableRooms(campusId, roomType) {
  return request({ url: '/allocation/available-rooms', method: 'get', params: { campusId, roomType } })
}

export function getRoomMatchStats(campusId) {
  return request({ url: '/allocation/room-match-stats', method: 'get', params: { campusId } })
}
