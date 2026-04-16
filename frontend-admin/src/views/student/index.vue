<template>
  <div class="student-page">
    <!-- Search Bar -->
    <div class="card-box search-bar">
      <el-form :model="queryParams" inline>
        <el-form-item label="所属校区">
          <el-select
            v-model="queryParams.campusId"
            placeholder="请选择校区"
            clearable
            style="width: 180px"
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
            @change="handleDepartmentChange"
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
            style="width: 180px"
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
            placeholder="请选择性别"
            clearable
            style="width: 120px"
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
            style="width: 160px"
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
        <el-button type="primary" :icon="Plus" @click="handleAdd">新增学生</el-button>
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
        <el-table-column prop="studentNo" label="学号" min-width="130" show-overflow-tooltip />
        <el-table-column prop="name" label="姓名" min-width="100" show-overflow-tooltip />
        <el-table-column prop="gender" label="性别" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="Number(row.gender) === 1 ? '' : 'danger'" effect="light">
              {{ Number(row.gender) === 1 ? '男' : '女' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="grade" label="年级" width="100" align="center" />
        <el-table-column prop="departmentName" label="院系" min-width="140" show-overflow-tooltip />
        <el-table-column prop="majorName" label="专业" min-width="140" show-overflow-tooltip />
        <el-table-column prop="className" label="班级" min-width="120" show-overflow-tooltip />
        <el-table-column prop="education" label="学历" width="90" align="center" />
        <el-table-column prop="studentType" label="学生类型" width="100" align="center" />
        <el-table-column prop="phone" label="手机号" min-width="130" show-overflow-tooltip />
        <el-table-column prop="bedInfo" label="床位信息" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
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

    <!-- Add/Edit Dialog -->
    <el-dialog v-model="formVisible" :title="isEdit ? '编辑学生' : '新增学生'" width="560px" @close="resetForm">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="学号" prop="studentNo">
          <el-input
            v-model="formData.studentNo"
            placeholder="请输入学号（仅支持数字）"
            :disabled="isEdit"
            maxlength="50"
            @input="formData.studentNo = (formData.studentNo || '').replace(/\D/g, '')"
          />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="formData.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-select v-model="formData.gender" placeholder="请选择性别" style="width: 100%">
            <el-option label="男" :value="1" />
            <el-option label="女" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属校区" prop="campusId">
          <el-select v-model="formData.campusId" placeholder="请选择校区" style="width: 100%" @change="handleFormCampusChange">
            <el-option v-for="item in campusList" :key="item.id" :label="item.campusName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="院系" prop="departmentId">
          <el-select v-model="formData.departmentId" placeholder="请选择院系" clearable style="width: 100%" @change="handleFormDeptChange">
            <el-option v-for="item in departmentList" :key="item.id" :label="item.deptName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业" prop="majorId">
          <el-select v-model="formData.majorId" placeholder="请选择专业" clearable style="width: 100%" @change="handleFormMajorChange">
            <el-option v-for="item in majorList" :key="item.id" :label="item.majorName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="年级" prop="grade">
          <el-select v-model="formData.grade" placeholder="请选择年级" clearable style="width: 100%" @change="handleFormGradeChange">
            <el-option v-for="item in gradeList" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级" prop="classId">
          <el-select v-model="formData.classId" placeholder="请选择班级" clearable style="width: 100%">
            <el-option v-for="item in classList" :key="item.id" :label="item.className" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="formData.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="学历" prop="education">
          <el-input v-model="formData.education" placeholder="如：本科" />
        </el-form-item>
        <el-form-item label="学生类型" prop="studentType">
          <el-input v-model="formData.studentType" placeholder="如：普通" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- Detail Dialog -->
    <el-dialog v-model="detailVisible" title="学生详情" width="680px" >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="学号">{{ detailData.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ detailData.name }}</el-descriptions-item>
        <el-descriptions-item label="性别">
          <el-tag :type="Number(detailData.gender) === 1 ? '' : 'danger'" effect="light">
            {{ Number(detailData.gender) === 1 ? '男' : '女' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="年级">{{ detailData.grade }}</el-descriptions-item>
        <el-descriptions-item label="院系">{{ detailData.departmentName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ detailData.majorName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ detailData.className || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学历">{{ detailData.education || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学生类型">{{ detailData.studentType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ detailData.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="所属校区">{{ detailData.campusName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="床位信息">{{ detailData.bedInfo || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- Import Drawer -->
    <el-drawer
      v-model="importVisible"
      title="导入学生数据"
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

        <!-- 导入结果统计 -->
        <div v-if="importResult" class="import-result">
          <el-alert
            :title="importResult.successCount > 0 ? '导入完成' : '导入未成功'"
            :type="importResult.successCount > 0 ? 'success' : (importResult.failCount > 0 ? 'error' : 'warning')"
            :closable="false"
            show-icon
          />
          <div class="result-stats">
            <div class="stat-item">
              <span class="stat-label">读取数据：</span>
              <span class="stat-value">{{ importResult.totalRows }} 条</span>
            </div>
            <div class="stat-item success">
              <span class="stat-label">成功导入：</span>
              <span class="stat-value">{{ importResult.successCount }} 条</span>
            </div>
            <div v-if="importResult.skipCount > 0" class="stat-item warning">
              <span class="stat-label">跳过：</span>
              <span class="stat-value">{{ importResult.skipCount }} 条</span>
            </div>
            <div v-if="importResult.failCount > 0" class="stat-item error">
              <span class="stat-label">失败：</span>
              <span class="stat-value">{{ importResult.failCount }} 条</span>
            </div>
          </div>
        </div>

        <!-- 详细错误/跳过信息 -->
        <div v-if="importErrors.length" class="import-errors">
          <el-alert 
            :title="importResult?.failCount > 0 ? '错误详情：' : '跳过详情：'" 
            :type="importResult?.failCount > 0 ? 'error' : 'warning'" 
            :closable="false" 
            show-icon 
          />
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Plus, Upload, Download, ArrowDown, UploadFilled } from '@element-plus/icons-vue'
import {
  getStudentPage,
  getStudentDetail,
  addStudent,
  updateStudent,
  importStudent,
  exportStudent,
  downloadStudentTemplate
} from '@/api/student'
import { downloadBlob } from '@/utils/request'
import { getCampusList } from '@/api/campus'
import { getDepartments, getMajors, getClasses, getGrades } from '@/api/organization'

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
const tableRef = ref(null)
const selectedRows = ref([])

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

const handleDepartmentChange = (val) => {
  queryParams.majorId = ''
  queryParams.classId = ''
  majorList.value = []
  classList.value = []
  if (val) {
    fetchMajors(val)
  }
}

const fetchMajors = async (departmentId) => {
  try {
    const res = await getMajors(departmentId)
    majorList.value = res.data || []
  } catch {
    ElMessage.error('获取专业列表失败')
  }
}

const handleMajorChange = () => {
  queryParams.classId = ''
  classList.value = []
  fetchClassList()
}

const handleGradeChange = () => {
  queryParams.classId = ''
  classList.value = []
  fetchClassList()
}

const fetchClassList = async () => {
  if (!queryParams.majorId || !queryParams.grade) return
  try {
    const res = await getClasses(queryParams.majorId, queryParams.grade)
    classList.value = res.data || []
  } catch {
    ElMessage.error('获取班级列表失败')
  }
}

const fetchList = async () => {
  tableLoading.value = true
  try {
    const res = await getStudentPage(queryParams)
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
  queryParams.gender = ''
  queryParams.name = ''
  queryParams.studentNo = ''
  majorList.value = []
  classList.value = []
  if (campusList.value.length) {
    queryParams.campusId = campusList.value[0].id
  } else {
    queryParams.campusId = ''
  }
  queryParams.pageNum = 1
  fetchList()
}

const formVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)
const formData = reactive({
  id: null,
  studentNo: '',
  name: '',
  gender: null,
  campusId: null,
  departmentId: null,
  majorId: null,
  classId: null,
  grade: '',
  phone: '',
  education: '',
  studentType: ''
})
const phoneValidator = (rule, value, callback) => {
  if (!value || !value.trim()) {
    callback()
    return
  }
  const phoneReg = /^1[3-9]\d{9}$/
  if (!phoneReg.test(value.trim())) {
    callback(new Error('请输入正确的11位手机号'))
  } else {
    callback()
  }
}
const formRules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d+$/, message: '学号只能填写数字', trigger: 'blur' }
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  campusId: [{ required: true, message: '请选择所属校区', trigger: 'change' }],
  phone: [{ validator: phoneValidator, trigger: 'blur' }]
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  formVisible.value = true
}

const handleEdit = async (row) => {
  isEdit.value = true
  formData.id = row.id
  formData.studentNo = row.studentNo
  formData.name = row.name
  formData.gender = row.gender
  formData.campusId = row.campusId
  formData.departmentId = row.departmentId
  formData.majorId = row.majorId
  formData.classId = row.classId
  formData.grade = row.grade
  formData.phone = row.phone || ''
  formData.education = row.education || ''
  formData.studentType = row.studentType || ''
  if (row.departmentId) await fetchMajors(row.departmentId)
  if (row.majorId && row.grade) await fetchFormClasses()
  formVisible.value = true
}

const handleFormCampusChange = () => {
  formData.departmentId = null
  formData.majorId = null
  formData.classId = null
}

const handleFormDeptChange = () => {
  formData.majorId = null
  formData.classId = null
  if (formData.departmentId) {
    fetchMajors(formData.departmentId)
  } else {
    majorList.value = []
  }
  classList.value = []
}

const handleFormMajorChange = () => {
  formData.classId = null
  if (formData.majorId && formData.grade) {
    fetchFormClasses()
  } else {
    classList.value = []
  }
}

const handleFormGradeChange = () => {
  formData.classId = null
  if (formData.majorId && formData.grade) {
    fetchFormClasses()
  } else {
    classList.value = []
  }
}

const fetchFormClasses = async () => {
  if (!formData.majorId || !formData.grade) return
  try {
    const res = await getClasses(formData.majorId, formData.grade)
    classList.value = res.data || []
  } catch {
    ElMessage.error('获取班级列表失败')
  }
}

const resetForm = () => {
  formData.id = null
  formData.studentNo = ''
  formData.name = ''
  formData.gender = null
  formData.campusId = null
  formData.departmentId = null
  formData.majorId = null
  formData.classId = null
  formData.grade = ''
  formData.phone = ''
  formData.education = ''
  formData.studentType = ''
  formRef.value?.resetFields()
  // resetFields 会重置为初始值，需在其后设置默认校区
  if (campusList.value.length) {
    formData.campusId = campusList.value[0].id
  }
}

const handleSubmit = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  submitLoading.value = true
  try {
    const payload = {
      studentNo: (formData.studentNo || '').trim(),
      name: (formData.name || '').trim(),
      gender: formData.gender,
      campusId: formData.campusId,
      departmentId: formData.departmentId || null,
      majorId: formData.majorId || null,
      classId: formData.classId || null,
      grade: formData.grade?.trim() || null,
      phone: formData.phone?.trim() || null,
      education: formData.education?.trim() || null,
      studentType: formData.studentType?.trim() || null
    }
    if (isEdit.value) {
      payload.id = formData.id
      await updateStudent(payload)
      ElMessage.success('编辑成功')
    } else {
      await addStudent(payload)
      ElMessage.success('新增成功')
    }
    formVisible.value = false
    fetchList()
  } catch (e) {
    const msg = e?.response?.data?.message ?? e?.message ?? '操作失败'
    ElMessage.error(msg)
  } finally {
    submitLoading.value = false
  }
}

const detailVisible = ref(false)
const detailData = ref({})

const handleDetail = async (row) => {
  try {
    const res = await getStudentDetail(row.id)
    detailData.value = res.data || row
    detailVisible.value = true
  } catch {
    ElMessage.error('获取学生详情失败')
  }
}

const handleSelectionChange = (rows) => {
  selectedRows.value = rows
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

const importResult = ref(null)

const handleImportSubmit = async () => {
  if (!importFile.value) return
  importLoading.value = true
  importErrors.value = []
  importResult.value = null
  try {
    const res = await importStudent(importFile.value)
    const data = res?.data
    importResult.value = data

    // 收集所有错误和跳过原因用于展示
    const allMessages = []
    if (data?.failReasons?.length) {
      allMessages.push(...data.failReasons)
    }
    if (data?.skipReasons?.length) {
      allMessages.push(...data.skipReasons)
    }
    
    if (allMessages.length) {
      importErrors.value = allMessages
    }

    // 显示汇总信息
    const summary = res?.message || data?.summary || '导入完成'
    if (data?.successCount > 0) {
      ElMessage.success(summary)
      // 导入成功后清除所有筛选条件，确保能看到导入的数据
      queryParams.campusId = ''
      queryParams.departmentId = ''
      queryParams.majorId = ''
      queryParams.grade = ''
      queryParams.classId = ''
      queryParams.gender = ''
      queryParams.name = ''
      queryParams.studentNo = ''
      majorList.value = []
      classList.value = []
      queryParams.pageNum = 1
      fetchList()
    } else if (data?.failCount > 0) {
      ElMessage.error(summary)
    } else {
      ElMessage.warning(summary)
    }
  } catch {
    ElMessage.error('导入失败，请检查文件内容')
  } finally {
    importLoading.value = false
  }
}

const resetImport = () => {
  importFile.value = null
  importErrors.value = []
  importResult.value = null
  uploadRef.value?.clearFiles()
}

// ==================== Export ====================
const handleExportCommand = async (command) => {
  try {
    let blob
    if (command === 'all') {
      const res = await exportStudent(queryParams)
      blob = res
    } else {
      const ids = selectedRows.value.map((r) => r.id)
      if (!ids.length) {
        ElMessage.warning('请先选择要导出的数据')
        return
      }
      const res = await exportStudent(queryParams, ids)
      blob = res
    }
    downloadBlob(blob, '学生数据.xlsx')
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

const handleDownloadTemplate = async () => {
  try {
    const blob = await downloadStudentTemplate()
    downloadBlob(blob, '学生导入模板.xlsx')
    ElMessage.success('模板下载成功')
  } catch {
    ElMessage.error('模板下载失败')
  }
}

onMounted(async () => {
  await fetchCampusList()
  fetchDepartments()
  fetchGrades()
  fetchList()
})
</script>

<style lang="scss" scoped>
.student-page {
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

.import-result {
  .result-stats {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
    margin-top: 12px;
    padding: 12px;
    background: #f5f7fa;
    border-radius: 6px;

    .stat-item {
      display: flex;
      align-items: center;
      gap: 4px;

      .stat-label {
        color: #8c8c8c;
        font-size: 13px;
      }

      .stat-value {
        font-weight: 600;
        font-size: 14px;
        color: #333;
      }

      &.success .stat-value {
        color: #52c41a;
      }

      &.warning .stat-value {
        color: #faad14;
      }

      &.error .stat-value {
        color: #f5222d;
      }
    }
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
</style>
