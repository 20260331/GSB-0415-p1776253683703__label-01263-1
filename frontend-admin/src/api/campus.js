import request from '@/utils/request'

export function getCampusList() {
  return request({ url: '/campus/list', method: 'get' })
}

export function addCampus(data) {
  return request({ url: '/campus', method: 'post', data })
}
