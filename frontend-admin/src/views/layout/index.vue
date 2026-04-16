<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '64px' : '200px'" class="sidebar">
      <div class="logo-area">
        <img v-if="!isCollapse" src="" alt="" class="logo-icon" style="display: none" />
        <span v-if="!isCollapse" class="logo-text">宿舍管理系统</span>
        <span v-else class="logo-text-mini">宿</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :default-openeds="['accommodation']"
        router
        :collapse="isCollapse"
        background-color="#001529"
        text-color="rgba(255, 255, 255, 0.65)"
        active-text-color="#FF7A45"
        class="sidebar-menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页</template>
        </el-menu-item>
        <el-sub-menu index="accommodation">
          <template #title>
            <el-icon><Grid /></el-icon>
            <span>住宿管理</span>
          </template>
          <el-menu-item index="/organization-area">
            <el-icon><Share /></el-icon>
            <template #title>组织区域管理</template>
          </el-menu-item>
          <el-menu-item index="/building">
            <el-icon><OfficeBuilding /></el-icon>
            <template #title>楼栋管理</template>
          </el-menu-item>
          <el-menu-item index="/dormitory">
            <el-icon><House /></el-icon>
            <template #title>寝室管理</template>
          </el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/student">
          <el-icon><User /></el-icon>
          <template #title>学生信息管理</template>
        </el-menu-item>
        <el-menu-item index="/pending-student">
          <el-icon><UserFilled /></el-icon>
          <template #title>待分配学生管理</template>
        </el-menu-item>
        <el-menu-item index="/allocation">
          <el-icon><Connection /></el-icon>
          <template #title>住宿分配</template>
        </el-menu-item>
        <el-menu-item index="/attendance-rule">
          <el-icon><Setting /></el-icon>
          <template #title>考勤规则配置</template>
        </el-menu-item>
        <el-menu-item index="/attendance-point">
          <el-icon><MapLocation /></el-icon>
          <template #title>考勤点配置</template>
        </el-menu-item>
        <el-menu-item index="/attendance-record">
          <el-icon><List /></el-icon>
          <template #title>考勤记录</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="main-wrapper">
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentRoute.meta?.title && currentRoute.path !== '/dashboard'">
              {{ currentRoute.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-icon><UserFilled /></el-icon>
              <span class="username">{{ userStore.userInfo?.username || '管理员' }}</span>
              <el-icon class="arrow"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  HomeFilled, OfficeBuilding, House, Connection, UserFilled,
  User, Setting, MapLocation, List, Fold, Expand, ArrowDown, SwitchButton, Grid
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)

const activeMenu = computed(() => route.path)
const currentRoute = computed(() => route)

const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

const handleCommand = async (command) => {
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await userStore.logout()
      ElMessage.success('已退出登录')
      router.push('/login')
    } catch {
      // cancelled
    }
  }
}

onMounted(async () => {
  if (!userStore.userInfo) {
    try {
      await userStore.getUserInfo()
    } catch {
      router.push('/login')
    }
  }
})
</script>

<style lang="scss" scoped>
.layout-container {
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  background-color: #001529;
  overflow-y: auto;
  overflow-x: hidden;
  transition: width 0.3s ease;

  &::-webkit-scrollbar {
    width: 4px;
  }

  &::-webkit-scrollbar-thumb {
    background: rgba(255, 255, 255, 0.15);
    border-radius: 2px;
  }
}

.logo-area {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-text {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  letter-spacing: 2px;
}

.logo-text-mini {
  color: #FF7A45;
  font-size: 20px;
  font-weight: 700;
}

.sidebar-menu {
  border-right: none;

  &:not(.el-menu--collapse) {
    width: 200px;
  }

  :deep(.el-menu-item),
  :deep(.el-sub-menu__title) {
    height: 48px;
    line-height: 48px;

    &:hover {
      background-color: rgba(255, 255, 255, 0.06) !important;
    }
  }

  :deep(.el-menu-item.is-active) {
    background-color: rgba(255, 122, 69, 0.15) !important;
    border-right: 3px solid #FF7A45;
  }
}

.main-wrapper {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.header {
  min-height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  row-gap: 8px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #333;
  transition: color 0.2s;

  &:hover {
    color: #FF7A45;
  }
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: #333;
  font-size: 14px;
  outline: none;

  &:hover {
    color: #FF7A45;
  }
}

.username {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.arrow {
  font-size: 12px;
}

.main-content {
  background-color: #F5F7FA;
  padding: 24px;
  overflow-y: auto;
  flex: 1;
}
</style>
