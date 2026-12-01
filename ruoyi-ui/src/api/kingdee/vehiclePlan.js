import request from '@/utils/request'

// 主查询：billNo/fid 查单档案，billNos 传逗号分隔单号查批量结果
export function queryVehiclePlan(params) {
  return request({
    url: '/kingdee/vehicleplan/query',
    method: 'get',
    params
  })
}

// 导出 Excel：table 传 all 导出全部表，传表名只导出该表
export function exportVehiclePlanExcel(params) {
  return request({
    url: '/kingdee/vehicleplan/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

