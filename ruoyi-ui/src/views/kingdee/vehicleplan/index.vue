<template>
  <div class="app-container receive-page">
    <div class="page-head">
      <div>
        <h2>采购车辆计划关联查询</h2>
        <p>以单据编号为入口，按 <code>fid → fentryid</code> 两层关联键穿透 {{ metaInfo.tableCount || 5 }} 张业务表</p>
      </div>
      <el-tag :type="modeType" effect="dark" size="small">数据源：{{ modeText }}</el-tag>
    </div>

    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="queryParams" label-width="110px" @submit.native.prevent>
        <el-form-item label="车辆计划单号">
          <el-input
              v-model="queryParams.billNo"
              clearable
              placeholder="请输入单据编号，多个单号用逗号分隔"
              style="width: 320px"
              @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item label="收货通知单号">
          <el-input
              v-model="queryParams.receiveNoticeBillNo"
              clearable
              placeholder="请输入收货通知单号，多个单号用逗号分隔"
              style="width: 320px"
              @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" :loading="loading" @click="handleQuery">查询</el-button>
          <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
          <el-button icon="el-icon-download" :disabled="!canExport" @click="exportJson">导出结果</el-button>
        </el-form-item>
        <el-form-item label="导出 Excel">
          <el-select v-model="exportTable" size="small" style="width: 260px" placeholder="选择导出范围">
            <el-option label="全部表（5 张，每张一个工作表）" value="all"/>
            <el-option
                v-for="t in tableDefs"
                :key="t.name"
                :label="t.label + ' · ' + t.name"
                :value="t.name"
            />
          </el-select>
          <el-button
              type="success"
              icon="el-icon-document"
              :disabled="!canExport"
              :loading="exporting"
              style="margin-left: 8px"
              @click="exportExcel"
          >导出 Excel
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-alert
        v-if="errorMsg"
        :title="errorMsg"
        type="error"
        show-icon
        closable
        class="block-gap"
        @close="errorMsg = ''"
    />

    <el-empty
        v-if="!hasSearched && !loading"
        class="empty-block"
    />

    <!-- 批量查询：所有单据合并成一份结果，各表首列标识来源单据 -->
    <template v-if="dossiers.length > 1">
      <vehicle-plan-panel
          v-if="mergedDossier.found"
          :dossier="mergedDossier"
          :hide-bill-card="true"
          :source-column="sourceColumn"
          :table-defs="tableDefs"
          :column-labels="mergedColumnLabels"
          :relations="metaInfo.relations || []"
      />
      <el-alert
          v-for="(item, idx) in missingBatchItems"
          :key="'missing-' + idx"
          :title="'未找到采购车辆计划：' + (item.billNo || '') + '　' + (item.message || '')"
          type="warning"
          show-icon
          class="block-gap"
      />
    </template>

    <!-- 单号查询 -->
    <vehicle-plan-panel
        v-if="dossiers.length <= 1 && primaryDossier && primaryDossier.found"
        :dossier="primaryDossier"
        :table-defs="tableDefs"
        :column-labels="columnLabels"
        :relations="metaInfo.relations || []"
    />
  </div>
</template>
<script>
import {
  queryVehiclePlan,
  exportVehiclePlanExcel
} from '@/api/kingdee/vehiclePlan'
import VehiclePlanPanel from './VehiclePlanPanel.vue'
import {mergeDossiers, SOURCE_KEY, SOURCE_LABEL} from '../receive/mergeDossier'
import {createVehiclePlanSchema} from '../schema'
import {emptyQueryResult, normalizeQueryResult} from '../queryResult'

export default {
  name: 'VehiclePlanIndex',
  components: {VehiclePlanPanel},
  data() {
    return {
      metaInfo: createVehiclePlanSchema(),
      queryParams: {receiveNoticeBillNo: '', billNo: ''},
      exportTable: 'all',
      exporting: false,
      queryResult: emptyQueryResult(),
      loading: false,
      hasSearched: false,
      errorMsg: ''
    }
  },
  computed: {
    columnLabels() {
      return this.metaInfo.columnLabels || {}
    },
    tableDefs() {
      return this.metaInfo.tables || []
    },
    dossiers() {
      return this.queryResult.items
    },
    primaryDossier() {
      return this.dossiers[0] || null
    },
    foundBatchItems() {
      return this.dossiers.filter(item => item.found)
    },
    missingBatchItems() {
      return this.dossiers.filter(item => !item.found)
    },
    // 批量视图：所有单据合并成一份，表格首列标识来源单据
    mergedDossier() {
      return mergeDossiers(this.foundBatchItems, this.tableDefs)
    },
    mergedColumnLabels() {
      return Object.assign({}, this.columnLabels, {[SOURCE_KEY]: SOURCE_LABEL})
    },
    sourceColumn() {
      return {key: SOURCE_KEY, label: SOURCE_LABEL}
    },
    canExport() {
      return this.queryResult.foundCount > 0
    },
    modeType() {
      return this.isRealDb ? 'warning' : 'success'
    },
    modeText() {
      return this.isRealDb ? '真实金蝶库' : 'H2 演示库'
    },
    isRealDb() {
      return this.queryResult.mode === 'kingdee'
    }
  },
  methods: {
    handleQuery() {
      const billNo = (this.queryParams.billNo || '').trim()
      const receiveNoticeBillNo = (this.queryParams.receiveNoticeBillNo || '').trim()
      if (!billNo && !receiveNoticeBillNo) {
        this.$message.warning('请输入采购车辆计划单号或者收货通知单号')
        return
      }
      this.loading = true
      this.errorMsg = ''
      this.queryResult = emptyQueryResult()
      const params = {billNo, receiveNoticeBillNo}
      queryVehiclePlan(params).then(res => {
        this.queryResult = normalizeQueryResult(res)
        this.hasSearched = true
        this.loading = false
      }).catch(error => {
        this.queryResult = emptyQueryResult()
        this.hasSearched = true
        this.loading = false
        this.errorMsg = (error && error.message) || '查询失败'
      })
    },
    resetQuery() {
      this.queryParams = {receiveNoticeBillNo: '', billNo: ''}
      this.queryResult = emptyQueryResult()
      this.hasSearched = false
      this.errorMsg = ''
    },
    exportExcel() {
      if (!this.canExport) return
      this.exporting = true
      const billNo = (this.queryParams.billNo || '').trim()
      const receiveNoticeBillNo = (this.queryParams.receiveNoticeBillNo || '').trim()
      const params = {billNo, receiveNoticeBillNo, table: this.exportTable}
      const request = exportVehiclePlanExcel(params)
      const isBatch = this.dossiers.length > 1
      const subject = isBatch
          ? '批量' + this.dossiers.length + '单'
          : ((this.primaryDossier && this.primaryDossier.billNo) || 'query')
      const name = '采购车辆计划_' + subject + '_' +
          (this.exportTable === 'all' ? '全部表' : this.exportTable) + '.xlsx'
      request.then(res => {
        this.exporting = false
        this.saveExcelBlob(res, name)
      }).catch(error => {
        this.exporting = false
        this.$message.error((error && error.message) || '导出失败')
      })
    },
    saveExcelBlob(res, name) {
      // 后端校验失败时返回 JSON 而非文件，不能把错误提示当成 Excel 下载
      if (res && res.type && /json/i.test(res.type)) {
        const reader = new FileReader()
        reader.onload = () => {
          let msg = '导出失败'
          try {
            msg = (JSON.parse(reader.result) || {}).msg || msg
          } catch (e) { /* 保留默认提示 */
          }
          this.$message.error(msg)
        }
        reader.readAsText(res)
        return
      }
      const blob = res instanceof Blob ? res : new Blob([res])
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = name
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      URL.revokeObjectURL(url)
      this.$message.success('已导出 Excel')
    },
    exportJson() {
      const isBatch = this.dossiers.length > 1
      const content = JSON.stringify(this.queryResult, null, 2)
      const blob = new Blob([content], {type: 'application/json;charset=utf-8'})
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      const subject = isBatch
          ? '批量' + this.dossiers.length + '单'
          : ((this.primaryDossier && this.primaryDossier.billNo) || 'query')
      link.download = '采购车辆计划_' + subject + '.json'
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      URL.revokeObjectURL(url)
      this.$message.success('已导出查询结果')
    }
  }
}
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 14px;
}

.page-head h2 {
  margin: 0 0 6px;
  font-size: 20px;
  color: #1f2d3d;
}

.page-head p {
  margin: 0;
  font-size: 13px;
  color: #7a869a;
}

.search-card {
  border-radius: 8px;
}

.search-card /deep/ .el-card__body {
  padding-bottom: 12px;
}

.search-card /deep/ .el-form-item {
  margin-bottom: 10px;
}

.empty-block {
  margin-top: 18px;
  background: #fff;
  border-radius: 8px;
  padding: 40px 0;
}
</style>
