<template>
  <div class="allocation-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="所属校区">
          <el-select
            v-model="queryParams.campusId"
            placeholder="请选择校区"
            style="width: 180px"
            @change="handleCampusChange"
          >
            <el-option
              v-for="item in campusList"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="院系">
          <el-select
            v-model="queryParams.departmentId"
            placeholder="请选择院系"
            clearable
            style="width: 180px"
            @change="handleDeptChange"
          >
            <el-option
              v-for="item in departmentList"
              :key="item.id"
              :label="item.deptName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="专业">
          <el-select
            v-model="queryParams.majorId"
            placeholder="请选择专业"
            clearable
            :disabled="!queryParams.departmentId"
            style="width: 180px"
            @change="handleMajorChange"
          >
            <el-option
              v-for="item in majorList"
              :key="item.id"
              :label="item.majorName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="年级">
          <el-select
            v-model="queryParams.grade"
            placeholder="请选择年级"
            clearable
            style="width: 140px"
            @change="handleGradeChange"
          >
            <el-option
              v-for="item in gradeList"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="班级">
          <el-select
            v-model="queryParams.classId"
            placeholder="请选择班级"
            clearable
            :disabled="!queryParams.majorId || !queryParams.grade"
            style="width: 160px"
          >
            <el-option
              v-for="item in classList"
              :key="item.id"
              :label="item.className"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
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
            v-model="queryParams.name"
            placeholder="请输入姓名"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="性别">
          <el-select
            v-model="queryParams.gender"
            placeholder="全部"
            clearable
            style="width: 100px"
          >
            <el-option label="男" :value="1" />
            <el-option label="女" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 可用房间管理：床位数量与人员数量匹配 -->
    <div class="card-box stat-row">
      <span class="stat-item">待分配人数：男 <strong>{{ roomStats.malePending || 0 }}</strong> 人，女 <strong>{{ roomStats.femalePending || 0 }}</strong> 人</span>
      <span class="stat-divider" />
      <span class="stat-item">可用床位：男寝 <strong>{{ roomStats.maleBeds || 0 }}</strong> 床，女寝 <strong>{{ roomStats.femaleBeds || 0 }}</strong> 床</span>
    </div>

    <!-- Toolbar -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-button type="primary" @click="handleAutoAssign">一键分配</el-button>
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
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="name" label="姓名" min-width="100" show-overflow-tooltip />
        <el-table-column prop="studentNo" label="学号" min-width="140" show-overflow-tooltip />
        <el-table-column prop="gender" label="性别" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.gender === 1 ? '' : 'danger'" effect="light">
              {{ row.gender === 1 ? '男' : '女' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="departmentName" label="院系" min-width="120" show-overflow-tooltip />
        <el-table-column prop="majorName" label="专业" min-width="120" show-overflow-tooltip />
        <el-table-column prop="grade" label="年级" width="90" align="center" />
        <el-table-column prop="className" label="班级" min-width="120" show-overflow-tooltip />
        <el-table-column prop="education" label="学历" width="80" align="center" />
        <el-table-column prop="phone" label="手机号" min-width="130" show-overflow-tooltip />
        <el-table-column prop="bedInfo" label="床位信息" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.bedInfo || '未分配' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.bedInfo"
              type="primary"
              link
              @click="handleAssign(row)"
            >分配</el-button>
            <el-button
              v-if="row.bedInfo"
              type="primary"
              link
              @click="handleTransfer(row)"
            >调宿</el-button>
            <el-button
              v-if="row.bedInfo"
              type="danger"
              link
              @click="handleCheckout(row)"
            >退宿</el-button>
            <el-button type="primary" link @click="handleDetail(row)">详情</el-button>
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

    <!-- Assign Dialog -->
    <el-dialog
      v-model="assignVisible"
      title="分配床位"
      width="700px"
      @close="resetAssignDialog"
    >
      <div class="assign-content">
        <div class="assign-student-info">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="姓名">{{ currentStudent.name }}</el-descriptions-item>
            <el-descriptions-item label="学号">{{ currentStudent.studentNo }}</el-descriptions-item>
            <el-descriptions-item label="性别">
              <el-tag :type="currentStudent.gender === 1 ? '' : 'danger'" effect="light" size="small">
                {{ currentStudent.gender === 1 ? '男' : '女' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <el-form :model="assignForm" label-width="90px" class="assign-form">
          <el-form-item label="所属校区">
            <el-select v-model="assignForm.campusId" disabled style="width: 100%">
              <el-option
                v-for="item in campusList"
                :key="item.id"
                :label="item.campusName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="寝室类型">
            <el-select v-model="assignForm.roomType" disabled style="width: 100%">
              <el-option label="男寝" :value="1" />
              <el-option label="女寝" :value="2" />
            </el-select>
          </el-form-item>
        </el-form>

        <div class="room-list-section">
          <div class="room-list-header">
            <span class="room-list-title">可用寝室列表</span>
            <el-button type="primary" link :icon="Refresh" @click="fetchAvailableRooms">刷新</el-button>
          </div>
          <el-table
            v-loading="roomLoading"
            :data="availableRooms"
            border
            stripe
            size="small"
            max-height="260"
            highlight-current-row
            @current-change="handleRoomSelect"
          >
            <el-table-column prop="roomName" label="寝室名称" min-width="120" show-overflow-tooltip />
            <el-table-column prop="buildingName" label="楼栋" min-width="100" show-overflow-tooltip />
            <el-table-column label="可用床位" width="200" align="center">
              <template #default="{ row }">
                <el-radio-group v-model="assignForm.bedId" size="small">
                  <el-radio
                    v-for="bed in row.availableBeds"
                    :key="bed.id"
                    :value="bed.id"
                    border
                  >{{ bed.bedName }}</el-radio>
                </el-radio-group>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="assignLoading"
          :disabled="!assignForm.bedId"
          @click="handleAssignConfirm"
        >确认分配</el-button>
      </template>
    </el-dialog>

    <!-- Transfer Dialog -->
    <el-dialog
      v-model="transferVisible"
      title="调宿"
      width="700px"
      @close="resetTransferDialog"
    >
      <div class="assign-content">
        <div class="assign-student-info">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="姓名">{{ currentStudent.name }}</el-descriptions-item>
            <el-descriptions-item label="当前床位">{{ currentStudent.bedInfo }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <el-form :model="transferForm" label-width="90px" class="assign-form">
          <el-form-item label="所属校区">
            <el-select v-model="transferForm.campusId" disabled style="width: 100%">
              <el-option
                v-for="item in campusList"
                :key="item.id"
                :label="item.campusName"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="寝室类型">
            <el-select v-model="transferForm.roomType" disabled style="width: 100%">
              <el-option label="男寝" :value="1" />
              <el-option label="女寝" :value="2" />
            </el-select>
          </el-form-item>
        </el-form>

        <div class="room-list-section">
          <div class="room-list-header">
            <span class="room-list-title">可用寝室列表</span>
            <el-button type="primary" link :icon="Refresh" @click="fetchTransferRooms">刷新</el-button>
          </div>
          <el-table
            v-loading="transferRoomLoading"
            :data="transferAvailableRooms"
            border
            stripe
            size="small"
            max-height="260"
            highlight-current-row
          >
            <el-table-column prop="roomName" label="寝室名称" min-width="120" show-overflow-tooltip />
            <el-table-column prop="buildingName" label="楼栋" min-width="100" show-overflow-tooltip />
            <el-table-column label="可用床位" width="200" align="center">
              <template #default="{ row }">
                <el-radio-group v-model="transferForm.bedId" size="small">
                  <el-radio
                    v-for="bed in row.availableBeds"
                    :key="bed.id"
                    :value="bed.id"
                    border
                  >{{ bed.bedName }}</el-radio>
                </el-radio-group>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="transferLoading"
          :disabled="!transferForm.bedId"
          @click="handleTransferConfirm"
        >确认调宿</el-button>
      </template>
    </el-dialog>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="学生详情" width="640px" >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="姓名">{{ detailData.name }}</el-descriptions-item>
        <el-descriptions-item label="学号">{{ detailData.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="性别">
          <el-tag :type="detailData.gender === 1 ? '' : 'danger'" effect="light">
            {{ detailData.gender === 1 ? '男' : '女' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="学历">{{ detailData.education || '-' }}</el-descriptions-item>
        <el-descriptions-item label="院系">{{ detailData.departmentName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ detailData.majorName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="年级">{{ detailData.grade || '-' }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ detailData.className || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ detailData.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="床位信息">{{ detailData.bedInfo || '未分配' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import {
  getAllocationStudentPage,
  assignBed,
  transferBed,
  checkoutStudent,
  autoAssign,
  getAvailableRooms,
  getRoomMatchStats
} from '@/api/allocation'
import { getCampusList } from '@/api/campus'
import { getDepartments, getMajors, getClasses, getGrades } from '@/api/organization'

// ==================== Base Data ====================
const campusList = ref([])
const departmentList = ref([])
const majorList = ref([])
const gradeList = ref([])
const classList = ref([])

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

const fetchDepartments = async () => {
  try {
    const res = await getDepartments()
    departmentList.value = res.data || []
  } catch {
    ElMessage.error('获取院系列表失败')
  }
}

const fetchGrades = async () => {
  try {
    const res = await getGrades()
    gradeList.value = res.data || []
  } catch {
    ElMessage.error('获取年级列表失败')
  }
}

const fetchMajors = async (departmentId) => {
  if (!departmentId) {
    majorList.value = []
    return
  }
  try {
    const res = await getMajors(departmentId)
    majorList.value = res.data || []
  } catch {
    ElMessage.error('获取专业列表失败')
  }
}

const fetchClasses = async (majorId, grade) => {
  if (!majorId || !grade) {
    classList.value = []
    return
  }
  try {
    const res = await getClasses(majorId, grade)
    classList.value = res.data || []
  } catch {
    ElMessage.error('获取班级列表失败')
  }
}

const roomStats = ref({ malePending: 0, femalePending: 0, maleBeds: 0, femaleBeds: 0 })

const fetchRoomMatchStats = async () => {
  if (!queryParams.campusId) return
  try {
    const res = await getRoomMatchStats(queryParams.campusId)
    roomStats.value = res.data || {}
  } catch {
    roomStats.value = {}
  }
}

const handleCampusChange = () => {
  queryParams.pageNum = 1
  fetchRoomMatchStats()
}

const handleDeptChange = (val) => {
  queryParams.majorId = ''
  queryParams.classId = ''
  majorList.value = []
  classList.value = []
  if (val) fetchMajors(val)
}

const handleMajorChange = () => {
  queryParams.classId = ''
  classList.value = []
  if (queryParams.majorId && queryParams.grade) {
    fetchClasses(queryParams.majorId, queryParams.grade)
  }
}

const handleGradeChange = () => {
  queryParams.classId = ''
  classList.value = []
  if (queryParams.majorId && queryParams.grade) {
    fetchClasses(queryParams.majorId, queryParams.grade)
  }
}

// ==================== Search & Table ====================
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  campusId: '',
  departmentId: '',
  majorId: '',
  grade: '',
  classId: '',
  studentNo: '',
  name: '',
  gender: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getAllocationStudentPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取学生列表失败')
  } finally {
    tableLoading.value = false
  }
}

const handleSearch = () => {
  queryParams.pageNum = 1
  fetchList()
}

const handleReset = () => {
  queryParams.departmentId = ''
  queryParams.majorId = ''
  queryParams.grade = ''
  queryParams.classId = ''
  queryParams.studentNo = ''
  queryParams.name = ''
  queryParams.gender = ''
  majorList.value = []
  classList.value = []
  if (campusList.value.length) {
    queryParams.campusId = campusList.value[0].id
  }
  queryParams.pageNum = 1
  fetchList()
}

// ==================== Auto Assign ====================
const handleAutoAssign = async () => {
  if (!queryParams.campusId) {
    ElMessage.warning('请先选择校区')
    return
  }
  try {
    await ElMessageBox.confirm('确定对当前校区进行一键分配吗？此操作将为所有未分配学生自动分配床位。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await autoAssign(queryParams.campusId)
    ElMessage.success('一键分配成功')
    fetchList()
    fetchRoomMatchStats()
  } catch (e) {
    if (e !== 'cancel') {
      const msg = e?.message || e?.response?.data?.message || '一键分配失败'
      ElMessage.warning(msg)
    }
  }
}

// ==================== Assign Bed ====================
const assignVisible = ref(false)
const assignLoading = ref(false)
const roomLoading = ref(false)
const currentStudent = ref({})
const availableRooms = ref([])
const assignForm = reactive({
  campusId: '',
  roomType: '',
  bedId: ''
})

const handleAssign = (row) => {
  currentStudent.value = { ...row }
  assignForm.campusId = queryParams.campusId
  assignForm.roomType = row.gender === 1 ? 1 : 2
  assignForm.bedId = ''
  assignVisible.value = true
  fetchAvailableRooms()
}

const fetchAvailableRooms = async () => {
  roomLoading.value = true
  try {
    const res = await getAvailableRooms(assignForm.campusId, assignForm.roomType)
    availableRooms.value = res.data || []
  } catch {
    ElMessage.error('获取可用寝室失败')
  } finally {
    roomLoading.value = false
  }
}

const handleRoomSelect = () => {
  // row highlight only, bed selection via radio
}

const handleAssignConfirm = async () => {
  if (!assignForm.bedId) {
    ElMessage.warning('请选择一个床位')
    return
  }
  assignLoading.value = true
  try {
    await assignBed({ studentId: currentStudent.value.id, bedId: assignForm.bedId })
    ElMessage.success('分配成功')
    assignVisible.value = false
    fetchList()
    fetchRoomMatchStats()
  } catch {
    ElMessage.error('分配失败')
  } finally {
    assignLoading.value = false
  }
}

const resetAssignDialog = () => {
  assignForm.campusId = ''
  assignForm.roomType = ''
  assignForm.bedId = ''
  availableRooms.value = []
  currentStudent.value = {}
}

// ==================== Transfer Bed ====================
const transferVisible = ref(false)
const transferLoading = ref(false)
const transferRoomLoading = ref(false)
const transferAvailableRooms = ref([])
const transferForm = reactive({
  campusId: '',
  roomType: '',
  bedId: ''
})

const handleTransfer = (row) => {
  currentStudent.value = { ...row }
  transferForm.campusId = queryParams.campusId
  transferForm.roomType = row.gender === 1 ? 1 : 2
  transferForm.bedId = ''
  transferVisible.value = true
  fetchTransferRooms()
}

const fetchTransferRooms = async () => {
  transferRoomLoading.value = true
  try {
    const res = await getAvailableRooms(transferForm.campusId, transferForm.roomType)
    transferAvailableRooms.value = res.data || []
  } catch {
    ElMessage.error('获取可用寝室失败')
  } finally {
    transferRoomLoading.value = false
  }
}

const handleTransferConfirm = async () => {
  if (!transferForm.bedId) {
    ElMessage.warning('请选择一个床位')
    return
  }
  transferLoading.value = true
  try {
    await transferBed(currentStudent.value.id, transferForm.bedId)
    ElMessage.success('调宿成功')
    transferVisible.value = false
    fetchList()
    fetchRoomMatchStats()
  } catch {
    ElMessage.error('调宿失败')
  } finally {
    transferLoading.value = false
  }
}

const resetTransferDialog = () => {
  transferForm.campusId = ''
  transferForm.roomType = ''
  transferForm.bedId = ''
  transferAvailableRooms.value = []
}

// ==================== Checkout ====================
const handleCheckout = async (row) => {
  try {
    await ElMessageBox.confirm(`确定将 ${row.name} 办理退宿吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await checkoutStudent(row.id)
    ElMessage.success('退宿成功')
    fetchList()
    fetchRoomMatchStats()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('退宿失败')
  }
}

// ==================== Detail ====================
const detailVisible = ref(false)
const detailData = ref({})

const handleDetail = (row) => {
  detailData.value = { ...row }
  detailVisible.value = true
}

// ==================== Init ====================
onMounted(async () => {
  await fetchCampusList()
  await Promise.all([fetchDepartments(), fetchGrades()])
  fetchList()
  fetchRoomMatchStats()
})
</script>

<style lang="scss" scoped>
.allocation-page {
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

.stat-row {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;

  .stat-item {
    font-size: 14px;
    color: #666;

    strong {
      color: #333;
    }
  }

  .stat-divider {
    width: 1px;
    height: 16px;
    background: #ddd;
  }
}

.pagination-box {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.assign-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.assign-student-info {
  margin-bottom: 4px;
}

.assign-form {
  :deep(.el-form-item) {
    margin-bottom: 12px;
  }
}

.room-list-section {
  .room-list-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
  }

  .room-list-title {
    font-size: 14px;
    font-weight: 600;
    color: #333333;
  }
}

:deep(.el-radio-group) {
  flex-wrap: wrap;
  gap: 6px;

  .el-radio.is-bordered {
    margin: 0;
    padding: 4px 10px;
    height: auto;
    line-height: 1.4;
  }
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
