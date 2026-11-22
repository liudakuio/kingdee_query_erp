import request from '@/utils/request'

// 通用 Excel 模板下载：key 由后端模板注册表维护
export function downloadExcelTemplate(key) {
  return request({
    url: '/kingdee/template/download',
    method: 'get',
    params: { key },
    responseType: 'blob'
  })
}
