<template>
  <div class="dashboard-page">
    <div class="welcome-section card-box">
      <div class="welcome-text">
        <h2>欢迎回来，{{ userStore.userInfo?.username || '管理员' }} 👋</h2>
        <p>{{ todayText }}，祝您工作顺利！</p>
      </div>
    </div>

    <div class="stats-row">
      <div class="stat-card" v-for="item in statCards" :key="item.label">
        <div class="stat-icon" :style="{ background: item.bgColor }">
          <el-icon :size="28" :color="item.color">
            <component :is="item.icon" />
          </el-icon>
        </div>
        <div class="stat-info">
          <span class="stat-number">{{ item.value }}</span>
          <span class="stat-label">{{ item.label }}</span>
        </div>
      </div>
    </div>

    <div class="quick-links card-box">
      <h3 class="section-title">快捷入口</h3>
      <div class="links-grid">
        <div
          v-for="link in quickLinks"
          :key="link.path"
          class="link-item"
          @click="$router.push(link.path)"
        >
          <el-icon :size="24" color="#FF7A45">
            <component :is="link.icon" />
          </el-icon>
          <span>{{ link.label }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  OfficeBuilding, House, User, UserFilled,
  Connection, Setting, List
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { getBuildingPage } from '@/api/building'
import { getRoomPage } from '@/api/room'
import { getStudentPage } from '@/api/student'
import { getPendingStudentPage } from '@/api/pendingStudent'

const userStore = useUserStore()

const buildingCount = ref(0)
const roomCount = ref(0)
const studentCount = ref(0)
const pendingCount = ref(0)

const todayText = computed(() => {
  const now = new Date()
  const days = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  const y = now.getFullYear()
  const m = String(now.getMonth() + 1).padStart(2, '0')
  const d = String(now.getDate()).padStart(2, '0')
  return `${y}年${m}月${d}日 ${days[now.getDay()]}`
})

const statCards = computed(() => [
  {
    label: '楼栋总数',
    value: buildingCount.value,
    icon: OfficeBuilding,
    color: '#FF7A45',
    bgColor: 'rgba(255, 122, 69, 0.1)'
  },
  {
    label: '寝室总数',
    value: roomCount.value,
    icon: House,
    color: '#1890FF',
    bgColor: 'rgba(24, 144, 255, 0.1)'
  },
  {
    label: '学生总数',
    value: studentCount.value,
    icon: User,
    color: '#52C41A',
    bgColor: 'rgba(82, 196, 26, 0.1)'
  },
  {
    label: '待分配学生数',
    value: pendingCount.value,
    icon: UserFilled,
    color: '#FAAD14',
    bgColor: 'rgba(250, 173, 20, 0.1)'
  }
])

const quickLinks = [
  { path: '/building', label: '楼栋管理', icon: OfficeBuilding },
  { path: '/dormitory', label: '寝室管理', icon: House },
  { path: '/allocation', label: '住宿分配', icon: Connection },
  { path: '/student', label: '学生信息', icon: User },
  { path: '/attendance-rule', label: '考勤规则', icon: Setting },
  { path: '/attendance-record', label: '考勤记录', icon: List }
]

const fetchStats = async () => {
  try {
    const [buildingRes, roomRes, studentRes, pendingRes] = await Promise.allSettled([
      getBuildingPage({ pageNum: 1, pageSize: 1 }),
      getRoomPage({ pageNum: 1, pageSize: 1 }),
      getStudentPage({ pageNum: 1, pageSize: 1 }),
      getPendingStudentPage({ pageNum: 1, pageSize: 1 })
    ])
    if (buildingRes.status === 'fulfilled') buildingCount.value = buildingRes.value?.data?.total ?? 0
    if (roomRes.status === 'fulfilled') roomCount.value = roomRes.value?.data?.total ?? 0
    if (studentRes.status === 'fulfilled') studentCount.value = studentRes.value?.data?.total ?? 0
    if (pendingRes.status === 'fulfilled') pendingCount.value = pendingRes.value?.data?.total ?? 0
  } catch {
    // fallback to zeros
  }
}

onMounted(() => {
  fetchStats()
})
</script>

<style lang="scss" scoped>

.welcome-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;

  h2 {
    font-size: 22px;
    font-weight: 600;
    color: #333;
    margin: 0 0 8px;
  }

  p {
    font-size: 14px;
    color: #8C8C8C;
    margin: 0;
  }
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 20px;
  transition: transform 0.2s, box-shadow 0.2s;
  cursor: default;

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  }
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-number {
  font-size: 28px;
  font-weight: 700;
  color: #333;
  line-height: 1.2;
}

.stat-label {
  font-size: 14px;
  color: #8C8C8C;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0 0 20px;
}

.links-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 16px;
}

.link-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 20px 12px;
  border-radius: 8px;
  background: #FAFAFA;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;

  span {
    font-size: 13px;
    color: #333;
  }

  &:hover {
    background: rgba(255, 122, 69, 0.06);
    border-color: rgba(255, 122, 69, 0.2);

    span {
      color: #FF7A45;
    }
  }
}

@media (max-width: 1024px) {
  .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .links-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 640px) {
  .stats-row {
    grid-template-columns: 1fr;
  }

  .links-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
