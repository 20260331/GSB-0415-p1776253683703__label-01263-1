<template>
  <div class="pending-page">
    <!-- Statistics -->
    <div class="card-box stat-row">
      <span class="stat-item">待分配学生总人数：<strong>{{ stats.total || 0 }}</strong> 人</span>
      <span class="stat-divider" />
      <span class="stat-item">男生人数：<strong>{{ stats.male || 0 }}</strong> 人</span>
      <span class="stat-divider" />
      <span class="stat-item">女生人数：<strong>{{ stats.female || 0 }}</strong> 人</span>
    </div>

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
        <el-form-item label="姓名">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入姓名"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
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
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
          <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- Toolbar -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-button type="primary" @click="handleImportAll">一键导入</el-button>
        <el-button type="primary" :icon="Plus" @click="handleAdd">添加</el-button>
        <el-dropdown @command="handleImportCommand">
          <el-button :icon="Upload">
            名单导入<el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="import">导入</el-dropdown-item>
              <el-dropdown-item command="template">导入模板下载</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button :icon="Download" @click="handleExport">导出</el-button>
        <el-button
          type="danger"
          :icon="Delete"
          :disabled="!selectedRows.length"
          @click="handleBatchDelete"
        >批量删除</el-button>
      </div>
    </div>

    <!-- Table -->
    <div class="card-box">
      <el-table
        v-loading="tableLoading"
        :data="tableData"
        border
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column prop="campusName" label="所属校区" min-width="110" show-overflow-tooltip />
        <el-table-column prop="studentNo" label="学号" min-width="140" show-overflow-tooltip />
        <el-table-column prop="name" label="姓名" min-width="100" show-overflow-tooltip />
        <el-table-column prop="gender" label="性别" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.gender === 1 ? '' : 'danger'" effect="light">
              {{ row.gender === 1 ? '男' : '女' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="grade" label="年级" width="90" align="center" />
        <el-table-column prop="departmentName" label="院系" min-width="120" show-overflow-tooltip />
        <el-table-column prop="majorName" label="专业" min-width="120" show-overflow-tooltip />
        <el-table-column prop="className" label="班级" min-width="120" show-overflow-tooltip />
        <el-table-column prop="phone" label="联系电话" min-width="130" show-overflow-tooltip />
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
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

    <!-- Add Drawer -->
    <el-drawer
      v-model="addVisible"
      title="添加待分配学生"
      size="900px"
      direction="rtl"
      @close="resetAddDrawer"
    >
      <div class="add-drawer-body">
        <div class="add-left">
          <div class="add-left-title">组织架构</div>
          <el-input
            v-model="treeFilterText"
            placeholder="搜索院系/专业/班级"
            clearable
            :prefix-icon="Search"
            class="tree-search"
          />
          <el-tree
            ref="treeRef"
            :data="orgTreeData"
            :props="treeProps"
            :node-key="getTreeNodeKey"
            highlight-current
            default-expand-all
            :filter-node-method="filterTreeNode"
          >
            <template #default="{ node, data }">
              <span class="tree-node-label" @click.stop="handleTreeNodeClick(data)">{{ node.label }}</span>
            </template>
          </el-tree>
        </div>
        <div class="add-right">
          <div class="add-right-search">
            <el-form :model="addQuery" inline size="default">
              <el-form-item label="学号">
                <el-input
                  v-model="addQuery.studentNo"
                  placeholder="请输入学号"
                  clearable
                  style="width: 140px"
                  @keyup.enter="fetchUnallocatedStudents"
                />
              </el-form-item>
              <el-form-item label="姓名">
                <el-input
                  v-model="addQuery.name"
                  placeholder="请输入姓名"
                  clearable
                  style="width: 120px"
                  @keyup.enter="fetchUnallocatedStudents"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="fetchUnallocatedStudents">搜索</el-button>
              </el-form-item>
            </el-form>
          </div>

          <div class="add-right-stats">
            <span>共 <strong>{{ unallocatedTotal }}</strong> 人</span>
            <span>男：<strong>{{ unallocatedMale }}</strong> 人</span>
            <span>女：<strong>{{ unallocatedFemale }}</strong> 人</span>
          </div>

          <el-table
            ref="addTableRef"
            v-loading="addTableLoading"
            :data="unallocatedStudents"
            border
            stripe
            size="small"
            max-height="400"
            @selection-change="handleAddSelectionChange"
          >
            <el-table-column type="selection" width="45" align="center" />
            <el-table-column prop="studentNo" label="学号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="name" label="姓名" min-width="90" show-overflow-tooltip />
            <el-table-column prop="gender" label="性别" width="70" align="center">
              <template #default="{ row }">
                <el-tag :type="row.gender === 1 ? '' : 'danger'" effect="light" size="small">
                  {{ row.gender === 1 ? '男' : '女' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="departmentName" label="院系" min-width="100" show-overflow-tooltip />
            <el-table-column prop="majorName" label="专业" min-width="100" show-overflow-tooltip />
            <el-table-column prop="className" label="班级" min-width="100" show-overflow-tooltip />
          </el-table>

          <div class="add-right-actions">
            <el-button type="primary" :loading="addAllLoading" @click="handleAddAll">全部导入</el-button>
            <el-button
              type="primary"
              :loading="addSelectedLoading"
              :disabled="!addSelectedRows.length"
              @click="handleAddSelected"
            >选中导入</el-button>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- Import Drawer -->
    <el-drawer
      v-model="importVisible"
      title="名单导入"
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
import { ref, reactive, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Refresh, Plus, Delete, Upload, Download, ArrowDown, UploadFilled
} from '@element-plus/icons-vue'
import {
  getPendingStudentPage,
  getPendingStudentStats,
  importAllPendingStudents,
  addPendingStudentsByIds,
  importPendingStudentFile,
  exportPendingStudents,
  downloadPendingStudentTemplate,
  deletePendingStudent,
  batchDeletePendingStudent
} from '@/api/pendingStudent'
import { downloadBlob } from '@/utils/request'
import { getCampusList } from '@/api/campus'
import {
  getDepartments, getMajors, getClasses, getGrades, getOrgTree
} from '@/api/organization'
import { getUnallocatedStudents } from '@/api/student'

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

const handleCampusChange = () => {
  queryParams.pageNum = 1
  fetchStats()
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

// ==================== Statistics ====================
const stats = ref({ total: 0, male: 0, female: 0 })

const fetchStats = async () => {
  try {
    const res = await getPendingStudentStats()
    stats.value = res.data || { total: 0, male: 0, female: 0 }
  } catch {
    // silent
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
  gender: '',
  name: '',
  studentNo: ''
})
const tableData = ref([])
const total = ref(0)
const tableLoading = ref(false)
const selectedRows = ref([])

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getPendingStudentPage(queryParams)
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch {
    ElMessage.error('获取待分配学生列表失败')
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
  queryParams.gender = ''
  queryParams.name = ''
  queryParams.studentNo = ''
  majorList.value = []
  classList.value = []
  if (campusList.value.length) {
    queryParams.campusId = campusList.value[0].id
  }
  queryParams.pageNum = 1
  fetchStats()
  fetchList()
}

const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// ==================== Import All ====================
const handleImportAll = async () => {
  try {
    await ElMessageBox.confirm('确定将所有未分配学生导入到待分配列表吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await importAllPendingStudents()
    ElMessage.success('一键导入成功')
    fetchStats()
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('一键导入失败')
  }
}

// ==================== Add Drawer ====================
const addVisible = ref(false)
const orgTreeData = ref([])
const treeRef = ref(null)
const treeFilterText = ref('')
const treeProps = { children: 'children', label: 'name' }
const addTableRef = ref(null)
const addTableLoading = ref(false)
const unallocatedStudents = ref([])
const unallocatedTotal = ref(0)
const unallocatedMale = ref(0)
const unallocatedFemale = ref(0)
const addSelectedRows = ref([])
const addAllLoading = ref(false)
const addSelectedLoading = ref(false)
const addQuery = reactive({
  studentNo: '',
  name: '',
  campusId: null,
  departmentId: null,
  majorId: null,
  grade: '',
  classId: null
})

watch(treeFilterText, (val) => {
  treeRef.value?.filter(val)
})

const filterTreeNode = (value, data) => {
  if (!value) return true
  return data.name?.includes(value)
}

const getTreeNodeKey = (data) => {
  if (typeof data.id === 'string') return data.id
  return `${data.type}_${data.id}`
}

const handleAdd = async () => {
  addVisible.value = true
  try {
    const res = await getOrgTree()
    orgTreeData.value = res.data || []
  } catch {
    ElMessage.error('获取组织架构失败')
  }
  unallocatedStudents.value = []
  unallocatedTotal.value = 0
  unallocatedMale.value = 0
  unallocatedFemale.value = 0
}

const handleTreeNodeClick = (data) => {
  addQuery.campusId = null
  addQuery.departmentId = null
  addQuery.majorId = null
  addQuery.grade = ''
  addQuery.classId = null
  const t = data.type
  if (t === 'campus') {
    addQuery.campusId = typeof data.id === 'string' ? parseInt(data.id.replace('campus_', ''), 10) : data.id
  } else if (t === 'department') {
    addQuery.departmentId = data.id
  } else if (t === 'major') {
    addQuery.majorId = data.id
  } else if (t === 'class') {
    addQuery.classId = data.id
    addQuery.grade = data.grade || ''
  } else if (t === 'building' || t === 'room') {
    addQuery.campusId = data.campusId
  }
  treeRef.value?.setCurrentKey(getTreeNodeKey(data))
  fetchUnallocatedStudents()
}

const fetchUnallocatedStudents = async () => {
  addTableLoading.value = true
  try {
    const params = {}
    if (addQuery.studentNo) params.studentNo = addQuery.studentNo
    if (addQuery.name) params.name = addQuery.name
    if (addQuery.campusId) params.campusId = addQuery.campusId
    if (addQuery.departmentId) params.departmentId = addQuery.departmentId
    if (addQuery.majorId) params.majorId = addQuery.majorId
    if (addQuery.grade) params.grade = addQuery.grade
    if (addQuery.classId) params.classId = addQuery.classId
    const res = await getUnallocatedStudents(params)
    const list = res.data || []
    unallocatedStudents.value = list
    unallocatedTotal.value = list.length
    unallocatedMale.value = list.filter((s) => s.gender === 1).length
    unallocatedFemale.value = list.filter((s) => s.gender === 2).length
  } catch {
    ElMessage.error('获取未分配学生列表失败')
  } finally {
    addTableLoading.value = false
  }
}

const handleAddSelectionChange = (rows) => {
  addSelectedRows.value = rows
}

const handleAddAll = async () => {
  if (!unallocatedStudents.value.length) {
    ElMessage.warning('当前没有可导入的学生')
    return
  }
  addAllLoading.value = true
  try {
    const ids = unallocatedStudents.value.map((s) => s.id)
    await addPendingStudentsByIds(ids)
    ElMessage.success('全部导入成功')
    fetchUnallocatedStudents()
    fetchStats()
    fetchList()
  } catch {
    ElMessage.error('导入失败')
  } finally {
    addAllLoading.value = false
  }
}

const handleAddSelected = async () => {
  if (!addSelectedRows.value.length) return
  addSelectedLoading.value = true
  try {
    const ids = addSelectedRows.value.map((s) => s.id)
    await addPendingStudentsByIds(ids)
    ElMessage.success('选中导入成功')
    fetchUnallocatedStudents()
    fetchStats()
    fetchList()
  } catch {
    ElMessage.error('导入失败')
  } finally {
    addSelectedLoading.value = false
  }
}

const resetAddDrawer = () => {
  orgTreeData.value = []
  unallocatedStudents.value = []
  addSelectedRows.value = []
  addQuery.studentNo = ''
  addQuery.name = ''
  addQuery.campusId = null
  addQuery.departmentId = null
  addQuery.majorId = null
  addQuery.grade = ''
  addQuery.classId = null
  treeFilterText.value = ''
}

// ==================== Delete ====================
const DELETE_CONFIRM_MSG = '此操作将删除所选数据，是否继续？'

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(DELETE_CONFIRM_MSG, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deletePendingStudent(row.id)
    ElMessage.success('删除成功')
    fetchStats()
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
    await batchDeletePendingStudent(ids)
    ElMessage.success('批量删除成功')
    fetchStats()
    fetchList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('批量删除失败')
  }
}

// ==================== File Import ====================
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
    const res = await importPendingStudentFile(importFile.value)
    const errors = Array.isArray(res?.data) ? res.data : []
    if (errors.length) {
      importErrors.value = errors
      ElMessage.warning(res?.message || `导入未通过：共 ${errors.length} 处问题，请修正后重试`)
      return
    }
    ElMessage.success('导入成功')
    importVisible.value = false
    fetchStats()
    fetchList()
  } catch (err) {
    const errList = Array.isArray(err?.data) ? err.data : []
    if (errList.length) {
      importErrors.value = errList
    }
  } finally {
    importLoading.value = false
  }
}

const handleDownloadTemplate = async () => {
  try {
    const blob = await downloadPendingStudentTemplate()
    downloadBlob(blob, '待分配学生导入模板.xlsx')
    ElMessage.success('模板下载成功')
  } catch {
    ElMessage.error('模板下载失败')
  }
}

const resetImport = () => {
  importFile.value = null
  importErrors.value = []
  uploadRef.value?.clearFiles()
}

// ==================== Export ====================
const handleExport = async () => {
  try {
    const blob = await exportPendingStudents(queryParams)
    downloadBlob(blob, '待分配学生数据.xlsx')
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

// ==================== Init ====================
onMounted(async () => {
  await fetchCampusList()
  await Promise.all([fetchDepartments(), fetchGrades()])
  fetchStats()
  fetchList()
})
</script>

<style lang="scss" scoped>
.pending-page {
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

.stat-row {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 16px 24px;
  font-size: 14px;
  color: #333333;

  .stat-item {
    strong {
      color: #ff7a45;
      font-size: 18px;
      margin: 0 2px;
    }
  }

  .stat-divider {
    width: 1px;
    height: 20px;
    background: #eeeeee;
  }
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

.add-drawer-body {
  display: flex;
  height: 100%;
  gap: 16px;
}

.add-left {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid #eeeeee;
  padding-right: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow-y: auto;

  .add-left-title {
    font-size: 15px;
    font-weight: 600;
    color: #333333;
  }

  .tree-node-label {
    cursor: pointer;
    display: inline-block;
    padding: 2px 0;
  }
  .tree-search {
    :deep(.el-input__wrapper) {
      border-radius: 6px;
    }
  }
}

.add-right {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;

  .add-right-search {
    :deep(.el-form--inline) {
      flex-wrap: wrap;
      row-gap: 12px;
    }
  }

  .add-right-stats {
    display: flex;
    align-items: center;
    gap: 16px;
    font-size: 13px;
    color: #666;

    strong {
      color: #ff7a45;
    }
  }

  .add-right-actions {
    display: flex;
    justify-content: flex-end;
    gap: 12px;
    padding-top: 8px;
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

:deep(.el-tree) {
  .el-tree-node__content {
    height: 36px;
  }

  .el-tree-node.is-current > .el-tree-node__content {
    background-color: rgba(255, 122, 69, 0.08);
    color: #ff7a45;
  }
}
</style>
