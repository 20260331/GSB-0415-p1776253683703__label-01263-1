<template>
  <div class="room-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="所属校区" required>
          <el-select
            v-model="queryParams.campusId"
            placeholder="请选择校区（必填）"
            style="width: 200px"
            @change="handleCampusChange(queryParams)"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="所属楼栋">
          <el-select
            v-model="queryParams.buildingId"
            placeholder="请选择楼栋"
            clearable
            style="width: 200px"
            @change="handleBuildingChange(queryParams)"
          >
            <el-option
              v-for="item in queryBuildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="所属楼层">
          <el-select
            v-model="queryParams.floor"
            placeholder="请选择楼层"
            clearable
            style="width: 140px"
          >
            <el-option
              v-for="f in queryFloorOptions"
              :key="f"
              :label="`第${f}层`"
              :value="f"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="寝室名称">
          <el-input
            v-model="queryParams.roomName"
            placeholder="请输入寝室名称"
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
        <el-button type="primary" :icon="FolderAdd" @click="handleBatchAdd">批量添加</el-button>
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
        <el-table-column prop="roomCode" label="寝室编号" min-width="120" show-overflow-tooltip />
        <el-table-column prop="roomName" label="寝室名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="buildingName" label="所属楼栋" min-width="120" show-overflow-tooltip />
        <el-table-column prop="roomType" label="寝室类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.roomType === 1 ? '' : row.roomType === 2 ? 'danger' : 'warning'" effect="light">
              {{ row.roomType === 1 ? '男寝' : row.roomType === 2 ? '女寝' : '混合寝' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="bedCount" label="床位数量" width="100" align="center" />
        <el-table-column prop="floorNumber" label="楼层" width="80" align="center" />
        <el-table-column prop="campusName" label="所属校区" min-width="120" show-overflow-tooltip />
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
      :title="isEdit ? '编辑寝室' : '添加寝室'"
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
        <el-form-item label="所属校区" prop="campusId">
          <el-select
            v-model="formData.campusId"
            placeholder="请选择校区"
            :disabled="isEdit"
            style="width: 100%"
            @change="handleFormCampusChange"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="所属楼栋" prop="buildingId">
          <el-select
            v-model="formData.buildingId"
            placeholder="请选择楼栋"
            :disabled="isEdit"
            style="width: 100%"
            @change="handleFormBuildingChange"
          >
            <el-option
              v-for="item in formBuildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="寝室编号" prop="roomCode">
          <el-input v-model="formData.roomCode" placeholder="请输入寝室编号" />
        </el-form-item>
        <el-form-item label="寝室名称" prop="roomName">
          <el-input v-model="formData.roomName" placeholder="请输入寝室名称" />
        </el-form-item>
        <el-form-item label="所属楼层" prop="floor">
          <el-select
            v-model="formData.floor"
            placeholder="请选择楼层"
            :disabled="isEdit"
            style="width: 100%"
          >
            <el-option
              v-for="f in formFloorOptions"
              :key="f"
              :label="`第${f}层`"
              :value="f"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="寝室类型" prop="roomType">
          <el-select v-model="formData.roomType" placeholder="请选择寝室类型" style="width: 100%">
            <el-option label="男寝" :value="1" />
            <el-option label="女寝" :value="2" />
            <el-option label="混合寝" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="床位数量" prop="bedCount">
          <el-input-number
            v-model="formData.bedCount"
            :min="1"
            :max="18"
            style="width: 100%"
          />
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

    <!-- Batch Add Drawer -->
    <el-drawer
      v-model="batchFormVisible"
      title="批量添加寝室"
      size="480px"
      @close="resetBatchForm"
    >
      <el-form
        ref="batchFormRef"
        :model="batchFormData"
        :rules="batchFormRules"
        label-width="120px"
        label-position="right"
      >
        <el-form-item label="所属校区" prop="campusId">
          <el-select
            v-model="batchFormData.campusId"
            placeholder="请选择校区"
            style="width: 100%"
            @change="handleBatchCampusChange"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="所属楼栋" prop="buildingId">
          <el-select
            v-model="batchFormData.buildingId"
            placeholder="请选择楼栋"
            style="width: 100%"
          >
            <el-option
              v-for="item in batchBuildingList"
              :key="item.id"
              :label="item.buildingName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="起始楼层" prop="startFloor">
          <el-input-number v-model="batchFormData.startFloor" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="终止楼层" prop="endFloor">
          <el-input-number v-model="batchFormData.endFloor" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="每层寝室数量" prop="roomsPerFloor">
          <el-input-number v-model="batchFormData.roomsPerFloor" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="寝室类型" prop="roomType">
          <el-select v-model="batchFormData.roomType" placeholder="请选择寝室类型（批量添加仅支持男寝/女寝）" style="width: 100%">
            <el-option label="男寝" :value="1" />
            <el-option label="女寝" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="床位数量" prop="bedCount">
          <el-input-number
            v-model="batchFormData.bedCount"
            :min="1"
            :max="18"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="batchFormData.description"
            type="textarea"
            :rows="3"
            :maxlength="100"
            show-word-limit
            placeholder="请输入描述信息"
          />
        </el-form-item>
      </el-form>
      <div class="batch-note">
        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="批量添加时寝室编号自动生成（楼层+递增序号），寝室名称自动生成（楼栋名称-寝室编号），冲突时覆盖已有数据"
        />
      </div>
      <template #footer>
        <el-button @click="batchFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchSubmitLoading" @click="handleBatchSubmit">保存</el-button>
      </template>
    </el-drawer>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="寝室详情" width="560px" >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="寝室编号">{{ detailData.roomCode }}</el-descriptions-item>
        <el-descriptions-item label="寝室名称">{{ detailData.roomName }}</el-descriptions-item>
        <el-descriptions-item label="所属校区">{{ detailData.campusName }}</el-descriptions-item>
        <el-descriptions-item label="所属楼栋">{{ detailData.buildingName }}</el-descriptions-item>
        <el-descriptions-item label="所属楼层">{{ (detailData.floorNumber ?? detailData.floor) ? `第${detailData.floorNumber ?? detailData.floor}层` : '-' }}</el-descriptions-item>
        <el-descriptions-item label="寝室类型">
          <el-tag :type="detailData.roomType === 1 ? '' : detailData.roomType === 2 ? 'danger' : 'warning'" effect="light">
            {{ detailData.roomType === 1 ? '男寝' : detailData.roomType === 2 ? '女寝' : '混合寝' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="床位数量">{{ detailData.bedCount }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">
          {{ detailData.description || '-' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- Import Drawer -->
    <el-drawer
      v-model="importVisible"
      title="导入寝室数据"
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
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Refresh, Plus, Delete, Upload, Download, ArrowDown, UploadFilled, FolderAdd
} from '@element-plus/icons-vue'
import {
  getRoomPage,
  getRoomDetail,
  addRoom,
  batchAddRoom,
  updateRoom,
  deleteRoom,
  batchDeleteRoom,
  importRoom,
  exportRoom,
  downloadRoomTemplate
} from '@/api/room'
import { downloadBlob } from '@/utils/request'
import { getCampusList } from '@/api/campus'
import { getBuildingList } from '@/api/building'

// ==================== Campus & Building Data ====================
const campusList = ref([])
const allBuildingList = ref([])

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

const fetchBuildingList = async (campusId) => {
  try {
    const res = await getBuildingList({ campusId, buildingType: 2 })
    return res.data || []
  } catch {
    ElMessage.error('获取楼栋列表失败')
    return []
  }
}

const getFloorOptions = (buildingId, buildings) => {
  const building = buildings.find((b) => b.id === buildingId)
  if (!building || !building.floorCount) return []
  return Array.from({ length: building.floorCount }, (_, i) => i + 1)
}

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  campusId: '',
  buildingId: '',
  floor: '',
  roomName: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)
const tableRef = ref(null)
const selectedRows = ref([])
const queryBuildingList = ref([])

const queryFloorOptions = computed(() => {
  if (!queryParams.buildingId) return []
  return getFloorOptions(queryParams.buildingId, queryBuildingList.value)
})

const handleCampusChange = async (target) => {
  target.buildingId = ''
  target.floor = ''
  if (target === queryParams) {
    queryBuildingList.value = target.campusId ? await fetchBuildingList(target.campusId) : []
  }
}

const handleBuildingChange = (target) => {
  target.floor = ''
}

const loadQueryBuildings = async () => {
  if (queryParams.campusId) {
    queryBuildingList.value = await fetchBuildingList(queryParams.campusId)
  }
}

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getRoomPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取寝室列表失败')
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
  queryParams.buildingId = ''
  queryParams.floor = ''
  queryParams.roomName = ''
  if (campusList.value.length) {
    queryParams.campusId = campusList.value[0].id
  } else {
    queryParams.campusId = ''
  }
  queryParams.pageNum = 1
  loadQueryBuildings()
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
const formBuildingList = ref([])

const formFloorOptions = computed(() => {
  if (!formData.buildingId) return []
  return getFloorOptions(formData.buildingId, formBuildingList.value)
})

const getDefaultFormData = () => ({
  id: null,
  campusId: '',
  buildingId: '',
  roomCode: '',
  roomName: '',
  floor: '',
  roomType: '',
  bedCount: 4,
  description: ''
})

const formData = reactive(getDefaultFormData())

const formRules = reactive({
  campusId: [{ required: true, message: '请选择所属校区', trigger: 'change' }],
  buildingId: [{ required: true, message: '请选择所属楼栋', trigger: 'change' }],
  roomCode: [{ required: true, message: '请输入寝室编号', trigger: 'blur' }],
  roomName: [{ required: true, message: '请输入寝室名称', trigger: 'blur' }],
  floor: [{ required: true, message: '请选择所属楼层', trigger: 'change' }],
  roomType: [{ required: true, message: '请选择寝室类型', trigger: 'change' }],
  bedCount: [
    { required: true, message: '请输入床位数量', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value != null && (value < 1 || value > 18)) {
          callback(new Error('床位数量最大不能超过18'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
})

const handleFormCampusChange = async () => {
  formData.buildingId = ''
  formData.floor = ''
  formBuildingList.value = formData.campusId ? await fetchBuildingList(formData.campusId) : []
}

const handleFormBuildingChange = () => {
  formData.floor = ''
}

const handleAdd = async () => {
  isEdit.value = false
  Object.assign(formData, getDefaultFormData())
  if (queryParams.campusId) {
    formData.campusId = queryParams.campusId
  } else if (campusList.value.length) {
    formData.campusId = campusList.value[0].id
  }
  formBuildingList.value = formData.campusId ? await fetchBuildingList(formData.campusId) : []
  formVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const handleEdit = async (row) => {
  isEdit.value = true
  try {
    const res = await getRoomDetail(row.id)
    const data = res.data || row
    const floorVal = data.floorNumber ?? data.floor_number ?? data.floor ?? row.floorNumber ?? row.floor
    Object.assign(formData, {
      id: data.id,
      campusId: data.campusId,
      buildingId: data.buildingId,
      roomCode: data.roomCode,
      roomName: data.roomName,
      floor: floorVal,
      roomType: data.roomType,
      bedCount: data.bedCount,
      description: data.description || ''
    })
    formBuildingList.value = formData.campusId ? await fetchBuildingList(formData.campusId) : []
    formVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  } catch {
    ElMessage.error('获取寝室详情失败')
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
    payload.floorNumber = formData.floor ?? payload.floorNumber
    delete payload.floor
    if (isEdit.value) {
      await updateRoom(payload)
      ElMessage.success('编辑成功')
    } else {
      await addRoom(payload)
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

// ==================== Batch Add ====================
const batchFormVisible = ref(false)
const batchSubmitLoading = ref(false)
const batchFormRef = ref(null)
const batchBuildingList = ref([])

const getDefaultBatchFormData = () => ({
  campusId: '',
  buildingId: '',
  startFloor: 1,
  endFloor: 1,
  roomsPerFloor: 1,
  roomType: '',
  bedCount: 4,
  description: ''
})

const batchFormData = reactive(getDefaultBatchFormData())

const batchFormRules = reactive({
  campusId: [{ required: true, message: '请选择所属校区', trigger: 'change' }],
  buildingId: [{ required: true, message: '请选择所属楼栋', trigger: 'change' }],
  startFloor: [{ required: true, message: '请输入起始楼层', trigger: 'blur' }],
  endFloor: [{ required: true, message: '请输入终止楼层', trigger: 'blur' }],
  roomsPerFloor: [{ required: true, message: '请输入每层寝室数量', trigger: 'blur' }],
  roomType: [{ required: true, message: '请选择寝室类型', trigger: 'change' }],
  bedCount: [
    { required: true, message: '请输入床位数量', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value != null && (value < 1 || value > 18)) {
          callback(new Error('床位数量最大不能超过18'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
})

const handleBatchCampusChange = async () => {
  batchFormData.buildingId = ''
  batchBuildingList.value = batchFormData.campusId
    ? await fetchBuildingList(batchFormData.campusId)
    : []
}

const handleBatchAdd = async () => {
  Object.assign(batchFormData, getDefaultBatchFormData())
  if (queryParams.campusId) {
    batchFormData.campusId = queryParams.campusId
  } else if (campusList.value.length) {
    batchFormData.campusId = campusList.value[0].id
  }
  batchBuildingList.value = batchFormData.campusId
    ? await fetchBuildingList(batchFormData.campusId)
    : []
  batchFormVisible.value = true
  nextTick(() => batchFormRef.value?.clearValidate())
}

const handleBatchSubmit = async () => {
  try {
    await batchFormRef.value.validate()
  } catch {
    return
  }

  if (batchFormData.endFloor < batchFormData.startFloor) {
    ElMessage.warning('终止楼层不能小于起始楼层')
    return
  }

  batchSubmitLoading.value = true
  try {
    await batchAddRoom({ ...batchFormData })
    ElMessage.success('批量添加成功')
    batchFormVisible.value = false
    fetchList()
  } catch {
    ElMessage.error('批量添加失败')
  } finally {
    batchSubmitLoading.value = false
  }
}

const resetBatchForm = () => {
  Object.assign(batchFormData, getDefaultBatchFormData())
  batchFormRef.value?.clearValidate()
}

// ==================== Detail ====================
const detailVisible = ref(false)
const detailData = ref({})

const handleDetail = async (row) => {
  try {
    const res = await getRoomDetail(row.id)
    detailData.value = res.data || row
    detailVisible.value = true
  } catch {
    ElMessage.error('获取寝室详情失败')
  }
}

// ==================== Delete ====================
const DELETE_CONFIRM_MSG =
  '删除寝室后需重新分配寝室内人员的床位，需谨慎操作，是否删除？'

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(DELETE_CONFIRM_MSG, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteRoom(row.id)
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
    await batchDeleteRoom(ids)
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
    const res = await importRoom(importFile.value)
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
      const res = await exportRoom(queryParams)
      blob = res
    } else {
      const ids = selectedRows.value.map((r) => r.id)
      if (!ids.length) {
        ElMessage.warning('请先选择要导出的数据')
        return
      }
      const res = await exportRoom(queryParams, ids)
      blob = res
    }
    downloadBlob(blob, '寝室数据.xlsx')
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

const handleDownloadTemplate = async () => {
  try {
    const blob = await downloadRoomTemplate()
    downloadBlob(blob, '寝室导入模板.xlsx')
    ElMessage.success('模板下载成功')
  } catch {
    ElMessage.error('模板下载失败')
  }
}

// ==================== Init ====================
onMounted(async () => {
  await fetchCampusList()
  await loadQueryBuildings()
  fetchList()
})
</script>

<style lang="scss" scoped>
.room-page {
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

.batch-note {
  margin-top: 12px;
  padding: 0 20px;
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
