<template>
  <div class="record-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="学号">
          <el-input
            v-model="queryParams.studentNo"
            placeholder="请输入学号"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input
            v-model="queryParams.studentName"
            placeholder="请输入姓名"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="考勤点">
          <el-select
            v-model="queryParams.pointId"
            placeholder="请选择考勤点"
            clearable
            style="width: 200px"
          >
            <el-option
              v-for="item in pointList"
              :key="item.id"
              :label="item.pointName"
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
            <el-option label="正常" :value="1" />
            <el-option label="迟到" :value="2" />
            <el-option label="缺勤" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker
            v-model="queryParams.startDate"
            type="date"
            placeholder="请选择开始日期"
            value-format="YYYY-MM-DD"
            style="width: 180px"
          />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker
            v-model="queryParams.endDate"
            type="date"
            placeholder="请选择结束日期"
            value-format="YYYY-MM-DD"
            style="width: 180px"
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
        <el-button type="primary" @click="faceDialogVisible = true">模拟人脸打卡</el-button>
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
        <el-table-column prop="studentNo" label="学号" min-width="130" show-overflow-tooltip />
        <el-table-column prop="studentName" label="姓名" min-width="100" show-overflow-tooltip />
        <el-table-column prop="pointName" label="考勤点" min-width="140" show-overflow-tooltip />
        <el-table-column prop="checkTime" label="签到时间" min-width="170" align="center">
          <template #default="{ row }">{{ formatDateTime(row.checkTime) }}</template>
        </el-table-column>
        <el-table-column prop="checkType" label="签到类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.checkType === 1 ? 'success' : 'info'" effect="light">
              {{ row.checkType === 1 ? '人脸' : '刷卡' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="faceImageUrl" label="人脸图片" width="100" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.faceImageUrl"
              :src="row.faceImageUrl"
              fit="cover"
              style="width: 48px; height: 48px; border-radius: 4px; cursor: pointer"
              :preview-src-list="[row.faceImageUrl]"
              preview-teleported
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagMap[row.status] || 'info'" effect="light">
              {{ statusTextMap[row.status] || '-' }}
            </el-tag>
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

    <!-- Face Check Dialog -->
    <el-dialog
      v-model="faceDialogVisible"
      title="人脸考勤签到"
      width="480px"
      @close="resetFaceForm"
    >
      <el-form
        ref="faceFormRef"
        :model="faceFormData"
        :rules="faceFormRules"
        label-width="110px"
        label-position="right"
      >
        <el-form-item label="学号" prop="studentNo">
          <el-input
            v-model="faceFormData.studentNo"
            placeholder="请输入学号"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="考勤点" prop="pointId">
          <el-select v-model="faceFormData.pointId" placeholder="请选择考勤点" style="width: 100%">
            <el-option
              v-for="item in pointList"
              :key="item.id"
              :label="item.pointName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="人脸图片" prop="faceImageUrl">
          <el-upload
            class="face-upload"
            :auto-upload="false"
            :show-file-list="false"
            accept="image/jpeg,image/png,image/jpg"
            :on-change="handleFaceImageChange"
          >
            <div v-if="faceFormData.faceImageUrl" class="face-preview">
              <img :src="faceFormData.faceImageUrl" alt="人脸预览" />
              <div class="face-cover-hint">点击更换图片</div>
            </div>
            <div v-else class="face-upload-placeholder">
              <el-icon class="upload-icon"><UploadFilled /></el-icon>
              <div class="upload-text">点击或拖拽上传人脸图片</div>
              <div class="upload-tip">支持 JPG、PNG 格式</div>
            </div>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="faceDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="faceSubmitLoading" @click="handleFaceSubmit">签到</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, UploadFilled } from '@element-plus/icons-vue'
import {
  getAttendanceRecordPage,
  faceCheck,
  getAttendancePointPage
} from '@/api/attendance'

const statusTagMap = {
  1: 'success',
  2: 'warning',
  3: 'danger'
}
const statusTextMap = {
  1: '正常',
  2: '迟到',
  3: '缺勤'
}

const formatDateTime = (val) => {
  if (!val) return '-'
  const s = String(val)
  return s.replace('T', ' ').substring(0, 19)
}

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  studentNo: '',
  studentName: '',
  pointId: undefined,
  status: undefined,
  startDate: '',
  endDate: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)

const pointList = ref([])

const fetchPointList = async () => {
  try {
    const res = await getAttendancePointPage({ pageNum: 1, pageSize: 1000 })
    pointList.value = res.data?.records || []
  } catch {
    ElMessage.error('获取考勤点列表失败')
  }
}

const fetchList = async () => {
  tableLoading.value = true
  try {
    const { pageNum, pageSize, ...rest } = queryParams
    const apiParams = { ...rest, current: pageNum, size: pageSize }
    const res = await getAttendanceRecordPage(apiParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取考勤记录失败')
  } finally {
    tableLoading.value = false
  }
}

const handleSearch = () => {
  queryParams.pageNum = 1
  fetchList()
}

const handleReset = () => {
  queryParams.studentNo = ''
  queryParams.studentName = ''
  queryParams.pointId = undefined
  queryParams.status = undefined
  queryParams.startDate = ''
  queryParams.endDate = ''
  queryParams.pageNum = 1
  fetchList()
}

// ==================== Face Check ====================
const faceDialogVisible = ref(false)
const faceSubmitLoading = ref(false)
const faceFormRef = ref(null)

const faceFormData = reactive({
  studentNo: '',
  pointId: '',
  faceImageUrl: ''
})

const faceFormRules = reactive({
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  pointId: [{ required: true, message: '请选择考勤点', trigger: 'change' }]
})

const compressImage = (file, maxW = 400, maxH = 400, quality = 0.8) => {
  return new Promise((resolve) => {
    const img = new Image()
    const url = URL.createObjectURL(file)
    img.onload = () => {
      URL.revokeObjectURL(url)
      let w = img.width
      let h = img.height
      if (w > maxW || h > maxH) {
        const r = Math.min(maxW / w, maxH / h)
        w = Math.round(w * r)
        h = Math.round(h * r)
      }
      const canvas = document.createElement('canvas')
      canvas.width = w
      canvas.height = h
      const ctx = canvas.getContext('2d')
      ctx.drawImage(img, 0, 0, w, h)
      const dataUrl = canvas.toDataURL('image/jpeg', quality)
      resolve(dataUrl)
    }
    img.onerror = () => {
      URL.revokeObjectURL(url)
      resolve(null)
    }
    img.src = url
  })
}

const handleFaceImageChange = async (uploadFile) => {
  const file = uploadFile.raw
  if (!file || !file.type.startsWith('image/')) return
  const dataUrl = await compressImage(file)
  if (dataUrl) {
    faceFormData.faceImageUrl = dataUrl
  } else {
    const reader = new FileReader()
    reader.onload = (e) => {
      faceFormData.faceImageUrl = e.target.result
    }
    reader.readAsDataURL(file)
  }
}

const handleFaceSubmit = async () => {
  try {
    await faceFormRef.value.validate()
  } catch {
    return
  }

  faceSubmitLoading.value = true
  try {
    await faceCheck({ ...faceFormData })
    ElMessage.success('签到成功')
    faceDialogVisible.value = false
    fetchList()
  } catch {
    ElMessage.error('签到失败')
  } finally {
    faceSubmitLoading.value = false
  }
}

const resetFaceForm = () => {
  faceFormData.studentNo = ''
  faceFormData.pointId = ''
  faceFormData.faceImageUrl = ''
  faceFormRef.value?.clearValidate()
}

// ==================== Init ====================
onMounted(() => {
  fetchPointList()
  fetchList()
})
</script>

<style lang="scss" scoped>
.record-page {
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

.face-upload {
  width: 100%;
  :deep(.el-upload) {
    width: 100%;
    border: 1px dashed var(--el-border-color);
    border-radius: 8px;
    cursor: pointer;
    overflow: hidden;
    transition: border-color 0.2s;
    &:hover {
      border-color: var(--el-color-primary);
    }
  }
}
.face-preview {
  position: relative;
  width: 100%;
  min-height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  img {
    max-width: 100%;
    max-height: 200px;
    object-fit: contain;
  }
  .face-cover-hint {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(0, 0, 0, 0.4);
    color: #fff;
    font-size: 14px;
    opacity: 0;
    transition: opacity 0.2s;
  }
  &:hover .face-cover-hint {
    opacity: 1;
  }
}
.face-upload-placeholder {
  width: 100%;
  min-height: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #fafafa;
  color: #909399;
  .upload-icon {
    font-size: 48px;
    margin-bottom: 12px;
  }
  .upload-text {
    font-size: 14px;
    margin-bottom: 4px;
  }
  .upload-tip {
    font-size: 12px;
    color: #c0c4cc;
  }
}
</style>
