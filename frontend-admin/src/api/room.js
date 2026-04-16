import request from '@/utils/request'

export function getRoomPage(params) {
  const { pageNum, pageSize, floor, ...rest } = params || {}
  const apiParams = {
    ...rest,
    current: pageNum ?? 1,
    size: pageSize ?? 10,
    floorNumber: floor ?? undefined
  }
  return request({ url: '/room/page', method: 'get', params: apiParams })
}

export function getRoomDetail(id) {
  return request({ url: `/room/${id}`, method: 'get' })
}

export function addRoom(data) {
  return request({ url: '/room', method: 'post', data })
}

export function batchAddRoom(data) {
  return request({ url: '/room/batch', method: 'post', data })
}

export function updateRoom(data) {
  return request({ url: '/room', method: 'put', data })
}

export function deleteRoom(id) {
  return request({ url: `/room/${id}`, method: 'delete' })
}

export function batchDeleteRoom(ids) {
  return request({ url: '/room/batch', method: 'delete', data: ids })
}

export function importRoom(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/room/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportRoom(params, ids) {
  const { pageNum, pageSize, floor, ...rest } = params || {}
  const apiParams = {
    ...rest,
    current: pageNum ?? 1,
    size: pageSize ?? 10,
    floorNumber: floor ?? undefined,
    ids: ids?.join(',')
  }
  return request({
    url: '/room/export',
    method: 'get',
    params: apiParams,
    responseType: 'blob'
  })
}

export function downloadRoomTemplate() {
  return request({
    url: '/room/template',
    method: 'get',
    responseType: 'blob'
  })
}
