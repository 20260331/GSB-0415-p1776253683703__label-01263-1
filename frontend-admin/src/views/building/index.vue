<template>
  <div class="building-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="所属校区" required>
          <el-select
            v-model="queryParams.campusId"
            placeholder="请选择校区（必填）"
            style="width: 200px"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="楼栋编号">
          <el-input
            v-model="queryParams.buildingCode"
            placeholder="请输入楼栋编号"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="楼栋名称">
          <el-input
            v-model="queryParams.buildingName"
            placeholder="请输入楼栋名称"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Toolbar -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-button type="primary" :icon="Plus" @click="handleAdd">添加</el-button>
        <el-button
          type="danger"
          :icon="Delete"
          :disabled="!selectedRows.length"
          @click="handleBatchDelete"
        >批量删除</el-button>
        <el-dropdown @command="handleImportCommand">
          <el-button :icon="Upload">
            导入<el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="import">导入</el-dropdown-item>
              <el-dropdown-item command="template">导入模板下载</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-dropdown @command="handleExportCommand">
          <el-button :icon="Download">
            导出<el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="all">导出全部</el-dropdown-item>
              <el-dropdown-item command="selected" :disabled="!selectedRows.length">
                选中导出
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- Table -->
    <div class="card-box">
      <el-table
        ref="tableRef"
        v-loading="tableLoading"
        :data="tableData"
        border
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="buildingCode" label="楼栋编号" min-width="120" show-overflow-tooltip />
        <el-table-column prop="buildingName" label="楼栋名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="floorCount" label="楼层数量" width="100" align="center" />
        <el-table-column prop="buildingType" label="楼栋类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.buildingType === 1 ? 'warning' : 'success'" effect="light">
              {{ row.buildingType === 1 ? '教学楼' : '宿舍楼' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="campusName" label="所属校区" min-width="120" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleDetail(row)">详情</el-button>
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-box">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="(s) => { queryParams.pageSize = s; fetchList() }"
          @current-change="(p) => { queryParams.pageNum = p; fetchList() }"
        />
      </div>
    </div>

    <!-- Add/Edit Drawer -->
    <el-drawer
      v-model="formVisible"
      :title="isEdit ? '编辑楼栋' : '添加楼栋'"
      size="480px"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="100px"
        label-position="right"
      >
        <el-form-item label="楼栋类型" prop="buildingType">
          <el-radio-group
            v-model="formData.buildingType"
            :disabled="isEdit"
            @change="() => {
              if (formData.buildingType === 1) {
                formData.dormType = ''
                formData.managerEmployeeNo = ''
                nextTick(() => formRef.value?.clearValidate('dormType'))
              }
            }"
          >
            <el-radio :value="1">教学楼</el-radio>
            <el-radio :value="2">宿舍楼</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="所属校区" prop="campusId">
          <el-select
            v-model="formData.campusId"
            placeholder="请选择校区"
            :disabled="isEdit"
            style="width: 100%"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="楼栋编号" prop="buildingCode">
          <el-input
            v-model="formData.buildingCode"
            placeholder="请输入楼栋编号"
            :disabled="isEdit"
          />
        </el-form-item>
        <el-form-item label="楼栋名称" prop="buildingName">
          <el-input v-model="formData.buildingName" placeholder="请输入楼栋名称" />
        </el-form-item>
        <el-form-item label="主体层高" prop="floorCount">
          <el-input-number
            v-model="formData.floorCount"
            :min="1"
            :max="30"
            :disabled="isEdit"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item
          v-if="formData.buildingType === 2"
          label="宿舍类型"
          prop="dormType"
        >
          <el-select v-model="formData.dormType" placeholder="请选择宿舍类型" style="width: 100%">
            <el-option label="男" :value="1" />
            <el-option label="女" :value="2" />
            <el-option label="混合楼" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="formData.buildingType === 2" label="宿管员学工号" prop="managerEmployeeNo">
          <el-input v-model="formData.managerEmployeeNo" placeholder="请输入宿管员学工号（可选）" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            :maxlength="100"
            show-word-limit
            placeholder="请输入描述信息"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      </template>
    </el-drawer>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="楼栋详情" width="560px" >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="楼栋编号">{{ detailData.buildingCode }}</el-descriptions-item>
        <el-descriptions-item label="楼栋名称">{{ detailData.buildingName }}</el-descriptions-item>
        <el-descriptions-item label="楼栋类型">
          <el-tag :type="detailData.buildingType === 1 ? 'warning' : 'success'" effect="light">
            {{ detailData.buildingType === 1 ? '教学楼' : '宿舍楼' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="所属校区">{{ detailData.campusName }}</el-descriptions-item>
        <el-descriptions-item label="楼层数量">{{ detailData.floorCount }}</el-descriptions-item>
        <template v-if="detailData.buildingType === 2">
          <el-descriptions-item label="宿舍类型">
            {{ dormTypeMap[detailData.dormType] || '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="宿管员">
            {{ detailData.managerName || detailData.managerEmployeeNo || '-' }}
          </el-descriptions-item>
        </template>
        <el-descriptions-item label="描述" :span="2">
          {{ detailData.description || '-' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- Import Drawer -->
    <el-drawer
      v-model="importVisible"
      title="导入楼栋数据"
      size="480px"
      direction="rtl"
      @close="resetImport"
    >
      <div class="import-content">
        <el-upload
          ref="uploadRef"
          drag
          :auto-upload="false"
          :limit="1"
          :on-change="handleFileChange"
          :on-exceed="handleExceed"
          accept=".xls,.xlsx"
          class="import-upload"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xls / .xlsx 格式文件，大小不超过 300MB</div>
          </template>
        </el-upload>

        <div class="import-template">
          <el-link type="primary" :underline="false" @click="handleDownloadTemplate">
            <el-icon><Download /></el-icon> 下载导入模板
          </el-link>
        </div>

        <div v-if="importErrors.length" class="import-errors">
          <el-alert title="导入失败，存在以下错误：" type="error" :closable="false" show-icon />
          <div class="error-list">
            <p v-for="(err, idx) in importErrors" :key="idx">{{ err }}</p>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="importLoading"
          :disabled="!importFile"
          @click="handleImportSubmit"
        >确认导入</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Refresh, Plus, Delete, Upload, Download, ArrowDown, UploadFilled
} from '@element-plus/icons-vue'
import {
  getBuildingPage,
  getBuildingDetail,
  addBuilding,
  updateBuilding,
  deleteBuilding,
  batchDeleteBuilding,
  importBuilding,
  exportBuilding,
  downloadBuildingTemplate
} from '@/api/building'
import { downloadBlob } from '@/utils/request'
import { getCampusList } from '@/api/campus'

const dormTypeMap = { 1: '男', 2: '女', 3: '混合楼' }

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  campusId: '',
  buildingCode: '',
  buildingName: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)
const tableRef = ref(null)
const selectedRows = ref([])
const campusList = ref([])

const fetchCampusList = async () => {
  try {
    const res = await getCampusList()
    campusList.value = res.data || []
    if (campusList.value.length && !queryParams.campusId) {
      queryParams.campusId = campusList.value[0].id
    }
  } catch {
    ElMessage.error('获取校区列表失败')
  }
}

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getBuildingPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取楼栋列表失败')
  } finally {
    tableLoading.value = false
  }
}

const handleSearch = () => {
  if (!queryParams.campusId) {
    ElMessage.warning('请先选择所属校区')
    return
  }
  queryParams.pageNum = 1
  fetchList()
}

const handleReset = () => {
  queryParams.buildingCode = ''
  queryParams.buildingName = ''
  if (campusList.value.length) {
    queryParams.campusId = campusList.value[0].id
  } else {
    queryParams.campusId = ''
  }
  queryParams.pageNum = 1
  fetchList()
}

const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// ==================== Add / Edit ====================
const formVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

const getDefaultFormData = () => ({
  id: null,
  buildingType: 1,
  campusId: '',
  buildingCode: '',
  buildingName: '',
  floorCount: 1,
  dormType: '',
  managerEmployeeNo: '',
  description: ''
})

const formData = reactive(getDefaultFormData())

const specialCharPattern = /^[A-Za-z0-9\u4e00-\u9fa5\-_]+$/

const formRules = reactive({
  buildingType: [{ required: true, message: '请选择楼栋类型', trigger: 'change' }],
  campusId: [{ required: true, message: '请选择所属校区', trigger: 'change' }],
  buildingCode: [{ required: true, message: '请输入楼栋编号', trigger: 'blur' }],
  buildingName: [
    { required: true, message: '请输入楼栋名称', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value && !specialCharPattern.test(value)) {
          callback(new Error('楼栋名称不能包含特殊字符'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  floorCount: [
    { required: true, message: '请输入主体层高', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value != null && (value < 1 || value > 30)) {
          callback(new Error('主体层高最大值为30'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  dormType: [
    {
      validator: (_rule, value, callback) => {
        if (formData.buildingType === 2 && !value) {
          callback(new Error('宿舍楼时请选择宿舍类型'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ]
})

const handleAdd = () => {
  isEdit.value = false
  Object.assign(formData, getDefaultFormData())
  formData.campusId = queryParams.campusId || (campusList.value[0]?.id ?? '')
  formVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const handleEdit = async (row) => {
  isEdit.value = true
  try {
    const res = await getBuildingDetail(row.id)
    const data = res.data || row
    Object.assign(formData, {
      id: data.id,
      buildingType: data.buildingType,
      campusId: data.campusId,
      buildingCode: data.buildingCode,
      buildingName: data.buildingName,
      floorCount: data.floorCount,
      dormType: data.dormType || '',
      managerEmployeeNo: data.managerEmployeeNo || '',
      description: data.description || ''
    })
    formVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  } catch {
    ElMessage.error('获取楼栋详情失败')
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitLoading.value = true
  try {
    const payload = { ...formData }
    if (payload.buildingType === 1) {
      delete payload.dormType
      delete payload.managerEmployeeNo
    }
    if (isEdit.value) {
      await updateBuilding(payload)
      ElMessage.success('编辑成功')
    } else {
      await addBuilding(payload)
      ElMessage.success('添加成功，新楼栋已自动出现在组织区域树中')
    }
    formVisible.value = false
    fetchList()
  } catch {
    ElMessage.error(isEdit.value ? '编辑失败' : '添加失败')
  } finally {
    submitLoading.value = false
  }
}

const resetForm = () => {
  Object.assign(formData, getDefaultFormData())
  formRef.value?.clearValidate()
}

// ==================== Detail ====================
const detailVisible = ref(false)
const detailData = ref({})

const handleDetail = async (row) => {
  try {
    const res = await getBuildingDetail(row.id)
    detailData.value = res.data || row
    detailVisible.value = true
  } catch {
    ElMessage.error('获取楼栋详情失败')
  }
}

// ==================== Delete ====================
const DELETE_CONFIRM_MSG =
  '删除楼栋后需重新配置与楼栋相关的教务配置、后勤配置及教室、寝室房间数据，需谨慎操作，是否删除？'

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(DELETE_CONFIRM_MSG, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteBuilding(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const handleBatchDelete = async () => {
  if (!selectedRows.value.length) return
  try {
    await ElMessageBox.confirm(DELETE_CONFIRM_MSG, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const ids = selectedRows.value.map((r) => r.id)
    await batchDeleteBuilding(ids)
    ElMessage.success('批量删除成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('批量删除失败')
  }
}

// ==================== Import ====================
const importVisible = ref(false)
const importLoading = ref(false)
const importFile = ref(null)
const importErrors = ref([])
const uploadRef = ref(null)

const handleImportCommand = (command) => {
  if (command === 'import') {
    importVisible.value = true
  } else if (command === 'template') {
    handleDownloadTemplate()
  }
}

const handleFileChange = (file) => {
  importErrors.value = []
  const errors = []
  const maxSize = 300 * 1024 * 1024
  const validExts = ['.xls', '.xlsx']
  const ext = file.name.substring(file.name.lastIndexOf('.')).toLowerCase()

  if (!validExts.includes(ext)) {
    errors.push('文件格式不正确，仅支持 .xls 和 .xlsx 格式')
  }
  if (file.size > maxSize) {
    errors.push('文件大小不能超过 300MB')
  }

  if (errors.length) {
    importErrors.value = errors
    importFile.value = null
    uploadRef.value?.clearFiles()
    return
  }
  importFile.value = file.raw
}

const handleExceed = () => {
  ElMessage.warning('只能上传一个文件，请先移除已有文件')
}

const handleImportSubmit = async () => {
  if (!importFile.value) return
  importLoading.value = true
  importErrors.value = []
  try {
    const res = await importBuilding(importFile.value)
    const errors = Array.isArray(res?.data) ? res.data : []
    if (errors.length) {
      importErrors.value = errors
      ElMessage.warning(res?.message || `导入未通过：共 ${errors.length} 处问题，请修正后重试`)
      return
    }
    ElMessage.success('导入成功')
    importVisible.value = false
    fetchList()
  } catch {
    ElMessage.error('导入失败，请检查文件内容')
  } finally {
    importLoading.value = false
  }
}

const resetImport = () => {
  importFile.value = null
  importErrors.value = []
  uploadRef.value?.clearFiles()
}

// ==================== Export ====================
const handleExportCommand = async (command) => {
  try {
    let blob
    if (command === 'all') {
      const res = await exportBuilding(queryParams)
      blob = res
    } else {
      const ids = selectedRows.value.map((r) => r.id)
      if (!ids.length) {
        ElMessage.warning('请先选择要导出的数据')
        return
      }
      const res = await exportBuilding(queryParams, ids)
      blob = res
    }
    downloadBlob(blob, '楼栋数据.xlsx')
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

const handleDownloadTemplate = async () => {
  try {
    const blob = await downloadBuildingTemplate()
    downloadBlob(blob, '楼栋导入模板.xlsx')
    ElMessage.success('模板下载成功')
  } catch {
    ElMessage.error('模板下载失败')
  }
}

// ==================== Init ====================
onMounted(async () => {
  await fetchCampusList()
  fetchList()
})
</script>

<style lang="scss" scoped>
.building-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-box {
  background: #ffffff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  border: 1px solid #eeeeee;
}

.search-bar {
  :deep(.el-form--inline) {
    row-gap: 12px;
  }
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 12px;
  }
}

.pagination-box {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

:deep(.el-button--primary) {
  --el-button-bg-color: #ff7a45;
  --el-button-border-color: #ff7a45;
  --el-button-hover-bg-color: #ff9566;
  --el-button-hover-border-color: #ff9566;
  --el-button-active-bg-color: #e56a35;
  --el-button-active-border-color: #e56a35;
}

:deep(.el-button--primary.is-link) {
  --el-button-text-color: #ff7a45;
  --el-button-hover-text-color: #ff9566;
  --el-button-active-text-color: #e56a35;
  --el-button-bg-color: transparent;
  --el-button-border-color: transparent;
  --el-button-hover-bg-color: transparent;
  --el-button-hover-border-color: transparent;
  --el-button-active-bg-color: transparent;
  --el-button-active-border-color: transparent;
}

:deep(.el-pagination.is-background .el-pager li.is-active) {
  background-color: #ff7a45;
}

:deep(.el-radio__input.is-checked .el-radio__inner) {
  border-color: #ff7a45;
  background: #ff7a45;
}

:deep(.el-radio__input.is-checked + .el-radio__label) {
  color: #ff7a45;
}

:deep(.el-drawer__header) {
  margin-bottom: 0;
  padding: 16px 20px;
  border-bottom: 1px solid #eeeeee;
}

:deep(.el-drawer__body) {
  padding: 20px;
}

:deep(.el-drawer__footer) {
  border-top: 1px solid #eeeeee;
  padding: 12px 20px;
}

:deep(.el-table) {
  --el-table-header-bg-color: #f5f7fa;
  --el-table-border-color: #eeeeee;

  th.el-table__cell {
    color: #333333;
    font-weight: 600;
  }
}

.import-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.import-upload {
  :deep(.el-upload-dragger) {
    border-color: #dcdfe6;
    border-radius: 8px;
    padding: 40px 20px;
    transition: border-color 0.2s;

    &:hover {
      border-color: #ff7a45;
    }
  }

  :deep(.el-icon--upload) {
    font-size: 48px;
    color: #c0c4cc;
    margin-bottom: 8px;
  }
}

.import-template {
  text-align: center;

  :deep(.el-link) {
    --el-link-text-color: #ff7a45;
    --el-link-hover-text-color: #ff9566;
    font-size: 14px;
  }
}

.import-errors {
  .error-list {
    max-height: 200px;
    overflow-y: auto;
    margin-top: 8px;
    padding: 12px;
    background: #fef0f0;
    border-radius: 4px;
    font-size: 13px;
    color: #f56c6c;

    p {
      margin: 0 0 4px;
      line-height: 1.6;

      &:last-child {
        margin-bottom: 0;
      }
    }
  }
}

:deep(.el-descriptions__label) {
  width: 100px;
  font-weight: 600;
  color: #333333;
  background: #f5f7fa;
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid #eeeeee;
  padding-bottom: 16px;
}
</style>
