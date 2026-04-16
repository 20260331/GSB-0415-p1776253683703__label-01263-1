import request from '@/utils/request'

export function getBuildingPage(params) {
  const { pageNum, pageSize, ...rest } = params || {}
  const apiParams = { ...rest, current: pageNum ?? 1, size: pageSize ?? 10 }
  return request({ url: '/building/page', method: 'get', params: apiParams })
}

export function getBuildingDetail(id) {
  return request({ url: `/building/${id}`, method: 'get' })
}

export function addBuilding(data) {
  return request({ url: '/building', method: 'post', data })
}

export function updateBuilding(data) {
  return request({ url: '/building', method: 'put', data })
}

export function deleteBuilding(id) {
  return request({ url: `/building/${id}`, method: 'delete' })
}

export function batchDeleteBuilding(ids) {
  return request({ url: '/building/batch', method: 'delete', data: ids })
}

export function importBuilding(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/building/import',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportBuilding(params, ids) {
  return request({
    url: '/building/export',
    method: 'get',
    params: { ...params, ids: ids?.join(',') },
    responseType: 'blob'
  })
}

export function downloadBuildingTemplate() {
  return request({
    url: '/building/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function getBuildingList(params) {
  return request({ url: '/building/list', method: 'get', params })
}
