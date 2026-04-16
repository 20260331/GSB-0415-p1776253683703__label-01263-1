<template>
  <div class="rule-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="规则名称">
          <el-input
            v-model="queryParams.ruleName"
            placeholder="请输入规则名称"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="规则类型">
          <el-select
            v-model="queryParams.ruleType"
            placeholder="请选择规则类型"
            clearable
            style="width: 180px"
          >
            <el-option label="晚查寝" value="NIGHT_CHECK" />
            <el-option label="午查寝" value="NOON_CHECK" />
            <el-option label="自定义" value="CUSTOM" />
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
        <el-table-column prop="ruleName" label="规则名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="ruleType" label="规则类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="ruleTypeTagMap[row.ruleType]" effect="light">
              {{ ruleTypeTextMap[row.ruleType] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="checkInStart" label="签到开始时间" width="140" align="center">
          <template #default="{ row }">{{ formatTime(row.checkInStart) }}</template>
        </el-table-column>
        <el-table-column prop="checkInEnd" label="签到结束时间" width="140" align="center">
          <template #default="{ row }">{{ formatTime(row.checkInEnd) }}</template>
        </el-table-column>
        <el-table-column prop="lateMinutes" label="迟到容忍(分钟)" width="140" align="center" />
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
      :title="isEdit ? '编辑考勤规则' : '添加考勤规则'"
      width="560px"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="130px"
        label-position="right"
      >
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="formData.ruleName" placeholder="请输入规则名称" />
        </el-form-item>
        <el-form-item label="规则类型" prop="ruleType">
          <el-select v-model="formData.ruleType" placeholder="请选择规则类型" style="width: 100%">
            <el-option label="晚查寝" value="NIGHT_CHECK" />
            <el-option label="午查寝" value="NOON_CHECK" />
            <el-option label="自定义" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item label="签到开始时间" prop="checkInStart">
          <el-time-picker
            v-model="formData.checkInStart"
            placeholder="请选择开始时间"
            format="HH:mm"
            value-format="HH:mm"
            style="width: 100%"
            @change="formRef?.validateField?.('checkInEnd')"
          />
        </el-form-item>
        <el-form-item label="签到结束时间" prop="checkInEnd">
          <el-time-picker
            v-model="formData.checkInEnd"
            placeholder="请选择结束时间"
            format="HH:mm"
            value-format="HH:mm"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="迟到容忍分钟数" prop="lateMinutes">
          <el-input-number
            v-model="formData.lateMinutes"
            :min="0"
            :max="120"
            style="width: 100%"
          />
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
  getAttendanceRulePage,
  addAttendanceRule,
  updateAttendanceRule,
  updateAttendanceRuleStatus,
  deleteAttendanceRule
} from '@/api/attendance'

const ruleTypeTextMap = {
  NIGHT_CHECK: '晚查寝',
  NOON_CHECK: '午查寝',
  CUSTOM: '自定义'
}
const ruleTypeTagMap = {
  NIGHT_CHECK: 'warning',
  NOON_CHECK: 'success',
  CUSTOM: ''
}

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  ruleName: '',
  ruleType: '',
  status: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getAttendanceRulePage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取考勤规则列表失败')
  } finally {
    tableLoading.value = false
  }
}

const handleSearch = () => {
  queryParams.pageNum = 1
  fetchList()
}

const handleReset = () => {
  queryParams.ruleName = ''
  queryParams.ruleType = ''
  queryParams.status = ''
  queryParams.pageNum = 1
  fetchList()
}

const handleStatusChange = async (row) => {
  try {
    await updateAttendanceRuleStatus(row.id, row.status)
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
  ruleName: '',
  ruleType: '',
  checkInStart: '',
  checkInEnd: '',
  lateMinutes: 15,
  status: 1,
  description: ''
})

const formatTime = (val) => {
  if (!val) return '-'
  if (typeof val === 'string') return val.substring(0, 5)
  return val
}

const formData = reactive(getDefaultFormData())

const validateCheckInEnd = (rule, value, callback) => {
  if (!value || !formData.checkInStart) {
    callback()
    return
  }
  if (value <= formData.checkInStart) {
    callback(new Error('签到结束时间必须大于开始时间'))
  } else {
    callback()
  }
}
const formRules = reactive({
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  ruleType: [{ required: true, message: '请选择规则类型', trigger: 'change' }],
  checkInStart: [{ required: true, message: '请选择签到开始时间', trigger: 'change' }],
  checkInEnd: [
    { required: true, message: '请选择签到结束时间', trigger: 'change' },
    { validator: validateCheckInEnd, trigger: 'change' }
  ]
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
    ruleName: row.ruleName,
    ruleType: row.ruleType,
    checkInStart: row.checkInStart ? String(row.checkInStart).substring(0, 5) : '',
    checkInEnd: row.checkInEnd ? String(row.checkInEnd).substring(0, 5) : '',
    lateMinutes: row.lateMinutes ?? 15,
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

  const toTimeStr = (v) => {
    if (!v) return ''
    if (typeof v === 'string') return v.substring(0, 5)
    if (v instanceof Date) return `${String(v.getHours()).padStart(2, '0')}:${String(v.getMinutes()).padStart(2, '0')}`
    return String(v).substring(0, 5)
  }
  const payload = {
    ruleName: String(formData.ruleName ?? '').trim(),
    ruleType: String(formData.ruleType ?? '').trim(),
    checkInStart: toTimeStr(formData.checkInStart),
    checkInEnd: toTimeStr(formData.checkInEnd),
    lateMinutes: formData.lateMinutes ?? 15,
    status: formData.status ?? 1,
    description: (formData.description ?? '').trim()
  }
  if (isEdit.value && formData.id) payload.id = formData.id

  if (!payload.ruleName || !payload.ruleType || !payload.checkInStart || !payload.checkInEnd) {
    ElMessage.warning('请完整填写规则名称、规则类型、签到开始时间、签到结束时间')
    return
  }

  submitLoading.value = true
  try {
    if (isEdit.value) {
      await updateAttendanceRule(payload)
      ElMessage.success('编辑成功')
    } else {
      await addAttendanceRule(payload)
      ElMessage.success('添加成功')
    }
    formVisible.value = false
    fetchList()
  } catch (e) {
    const msg = e?.message || e?.data?.message || (isEdit.value ? '编辑失败' : '添加失败')
    ElMessage.error(msg)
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
    await ElMessageBox.confirm('确定删除该考勤规则吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteAttendanceRule(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// ==================== Init ====================
onMounted(() => {
  fetchList()
})
</script>

<style lang="scss" scoped>
.rule-page {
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
