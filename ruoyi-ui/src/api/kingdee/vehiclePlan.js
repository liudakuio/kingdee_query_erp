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

// 批量导出 Excel：每个单据的数据追加到同一张表，末尾标注来源单据编号
export function exportVehiclePlanBatchExcel(params) {
  return request({
    url: '/kingdee/vehicleplan/exportBatch',
    method: 'get',
    params,
    responseType: 'blob'
  })
}