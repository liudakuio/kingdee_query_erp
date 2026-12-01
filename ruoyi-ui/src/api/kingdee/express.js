import request from '@/utils/request'

// 主查询：billNo/fid 查单档案，billNos 传逗号分隔单号查批量结果
export function queryExpress(params) {
  return request({
    url: '/kingdee/express/query',
    method: 'get',
    params
  })
}

// 导出 Excel：table 传 all 导出全部表，传表名只导出该表
export function exportExpressExcel(params) {
  return request({
    url: '/kingdee/express/export',
    method: 'get',
    params,
    responseType: 'blob'
  })
}

// 批量导出 Excel：每个单据的数据追加到同一张表，末尾标注来源单据编号
export function exportExpressBatchExcel(params) {
  return request({
    url: '/kingdee/express/exportBatch',
    method: 'get',
    params,
    responseType: 'blob'
  })
}