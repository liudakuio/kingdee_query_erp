/** 统一查询结果结构：单查和批量返回完全相同的字段。 */
export function emptyQueryResult() {
  return { total: 0, foundCount: 0, missingCount: 0, totals: {}, mode: 'demo', items: [] }
}

/** 从接口响应中安全取出统一查询结果。 */
export function normalizeQueryResult(res) {
  const data = (res && res.data) || {}
  return {
    total: data.total || 0,
    foundCount: data.foundCount || 0,
    missingCount: data.missingCount || 0,
    totals: data.totals || {},
    mode: data.mode || 'demo',
    items: Array.isArray(data.items) ? data.items : []
  }
}
