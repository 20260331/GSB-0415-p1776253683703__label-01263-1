<template>
  <div class="page-container">
    <div class="card-box">
      <div class="toolbar">
        <div class="toolbar-left">
          <span class="page-title">组织区域管理</span>
          <el-button type="primary" :icon="Refresh" @click="loadAreaTree">刷新</el-button>
        </div>
      </div>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="tip-alert"
      >
        楼栋添加、寝室添加完成后，数据会自动出现在下方树形结构中。结构：校区 → 楼栋 → 寝室
      </el-alert>
      <el-tree
        v-loading="loading"
        :data="areaTree"
        :props="{ label: 'label', children: 'children' }"
        node-key="id"
        default-expand-all
        class="area-tree"
      >
        <template #default="{ node, data }">
          <span class="tree-node">
            <el-icon v-if="data.type === 'campus'" class="node-icon campus"><OfficeBuilding /></el-icon>
            <el-icon v-else-if="data.type === 'building'" class="node-icon building"><House /></el-icon>
            <el-icon v-else class="node-icon room"><Key /></el-icon>
            <span>{{ node.label }}</span>
          </span>
        </template>
      </el-tree>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAreaTree } from '@/api/organization'
import { Refresh, OfficeBuilding, House, Key } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const areaTree = ref([])

async function loadAreaTree() {
  loading.value = true
  try {
    const res = await getAreaTree()
    areaTree.value = res.data || []
  } catch (e) {
    ElMessage.error('加载组织区域树失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAreaTree()
})
</script>

<style scoped>
.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #333333;
  margin-right: 16px;
}
.tip-alert {
  margin-bottom: 20px;
}
.area-tree {
  margin-top: 16px;
}
.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
}
.node-icon {
  font-size: 18px;
}
.node-icon.campus {
  color: #FF7A45;
}
.node-icon.building {
  color: #52C41A;
}
.node-icon.room {
  color: #1890ff;
}
</style>
