<template>
  <div class="point-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="考勤点名称">
          <el-input
            v-model="queryParams.pointName"
            placeholder="请输入考勤点名称"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="所属楼栋">
          <el-select
            v-model="queryParams.buildingId"
            placeholder="请选择楼栋"
            clearable
            style="width: 200px"
          >
            <el-option
              v-for="item in buildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select
            v-model="queryParams.status"
            placeholder="请选择状态"
            clearable
            style="width: 140px"
          >
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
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
      </div>
    </div>

    <!-- Table -->
    <div class="card-box">
      <el-table
        v-loading="tableLoading"
        :data="tableData"
        border
        stripe
      >
        <el-table-column prop="pointCode" label="考勤点编号" min-width="130" show-overflow-tooltip />
        <el-table-column prop="pointName" label="考勤点名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="location" label="位置" min-width="140" show-overflow-tooltip />
        <el-table-column prop="buildingName" label="所属楼栋" min-width="120" show-overflow-tooltip />
        <el-table-column prop="ruleName" label="关联规则" min-width="120" show-overflow-tooltip />
        <el-table-column prop="deviceSerial" label="设备序列号" min-width="140" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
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

    <!-- Add/Edit Dialog -->
    <el-dialog
      v-model="formVisible"
      :title="isEdit ? '编辑考勤点' : '添加考勤点'"
      width="560px"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        label-position="right"
      >
        <el-form-item label="考勤点名称" prop="pointName">
          <el-input v-model="formData.pointName" placeholder="请输入考勤点名称" />
        </el-form-item>
        <el-form-item label="考勤点编号" prop="pointCode">
          <el-input v-model="formData.pointCode" placeholder="请输入考勤点编号" />
        </el-form-item>
        <el-form-item label="位置" prop="location">
          <el-input v-model="formData.location" placeholder="请输入位置" />
        </el-form-item>
        <el-form-item label="所属楼栋" prop="buildingId">
          <el-select v-model="formData.buildingId" placeholder="请选择楼栋" style="width: 100%">
            <el-option
              v-for="item in buildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关联考勤规则" prop="ruleId">
          <el-select v-model="formData.ruleId" placeholder="请选择考勤规则" clearable style="width: 100%">
            <el-option
              v-for="item in ruleList"
              :key="item.id"
              :label="item.ruleName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="设备序列号" prop="deviceSerial">
          <el-input v-model="formData.deviceSerial" placeholder="请输入设备序列号" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-switch
            v-model="formData.status"
            :active-value="1"
            :inactive-value="0"
          />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            :maxlength="200"
            show-word-limit
            placeholder="请输入描述信息"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import {
  getAttendancePointPage,
  addAttendancePoint,
  updateAttendancePoint,
  updateAttendancePointStatus,
  deleteAttendancePoint,
  getAttendanceRulePage
} from '@/api/attendance'
import { getBuildingList } from '@/api/building'

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  pointName: '',
  buildingId: '',
  status: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)

const buildingList = ref([])
const ruleList = ref([])

const fetchBuildingList = async () => {
  try {
    const res = await getBuildingList({ buildingType: 2 })
    buildingList.value = res.data || []
  } catch {
    ElMessage.error('获取楼栋列表失败')
  }
}

const fetchRuleList = async () => {
  try {
    const res = await getAttendanceRulePage({ pageNum: 1, pageSize: 1000 })
    ruleList.value = res.data?.records || []
  } catch {
    ElMessage.error('获取考勤规则列表失败')
  }
}

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getAttendancePointPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取考勤点列表失败')
  } finally {
    tableLoading.value = false
  }
}

const handleSearch = () => {
  queryParams.pageNum = 1
  fetchList()
}

const handleReset = () => {
  queryParams.pointName = ''
  queryParams.buildingId = ''
  queryParams.status = ''
  queryParams.pageNum = 1
  fetchList()
}

const handleStatusChange = async (row) => {
  try {
    await updateAttendancePointStatus(row.id, row.status)
    ElMessage.success('状态更新成功')
  } catch {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error('状态更新失败')
  }
}

// ==================== Add / Edit ====================
const formVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

const getDefaultFormData = () => ({
  id: null,
  pointName: '',
  pointCode: '',
  location: '',
  buildingId: '',
  ruleId: '',
  deviceSerial: '',
  status: 1,
  description: ''
})

const formData = reactive(getDefaultFormData())

const formRules = reactive({
  pointName: [{ required: true, message: '请输入考勤点名称', trigger: 'blur' }],
  pointCode: [{ required: true, message: '请输入考勤点编号', trigger: 'blur' }],
  buildingId: [{ required: true, message: '请选择所属楼栋', trigger: 'change' }]
})

const handleAdd = () => {
  isEdit.value = false
  Object.assign(formData, getDefaultFormData())
  formVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(formData, {
    id: row.id,
    pointName: row.pointName,
    pointCode: row.pointCode,
    location: row.location || '',
    buildingId: row.buildingId || '',
    ruleId: row.ruleId || '',
    deviceSerial: row.deviceSerial || '',
    status: row.status ?? 1,
    description: row.description || ''
  })
  formVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitLoading.value = true
  try {
    if (isEdit.value) {
      await updateAttendancePoint({ ...formData })
      ElMessage.success('编辑成功')
    } else {
      await addAttendancePoint({ ...formData })
      ElMessage.success('添加成功')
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

// ==================== Delete ====================
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该考勤点吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteAttendancePoint(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// ==================== Init ====================
onMounted(() => {
  fetchBuildingList()
  fetchRuleList()
  fetchList()
})
</script>

<style lang="scss" scoped>
.point-page {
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

:deep(.el-table) {
  --el-table-header-bg-color: #f5f7fa;
  --el-table-border-color: #eeeeee;

  th.el-table__cell {
    color: #333333;
    font-weight: 600;
  }
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid #eeeeee;
  padding-bottom: 16px;
}
</style>
