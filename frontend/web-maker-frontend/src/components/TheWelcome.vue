<template>
  <div class="home-content">
    <!-- Hero区域 -->
    <section class="hero">
      <div class="container hero-content">
        <div class="hero-text">
          <h1>AI驱动的零代码开发平台</h1>
          <p class="hero-desc">无需编写代码，通过AI智能生成，3分钟快速搭建企业级应用、表单、流程，大幅降低开发成本</p>
          <div class="hero-actions">
            <a-button type="primary" size="large">免费试用</a-button>
            <a-button type="default" style="margin-left: 16px">查看演示</a-button>
          </div>
        </div>
        <div class="hero-image">
          <div class="mockup-card">
            <div class="card-header">AI应用生成器</div>
            <div class="card-body">
              <div class="form-item">
                <label>应用名称</label>
                <a-input placeholder="输入您的应用名称" />
              </div>
              <div class="form-item">
                <label>功能描述</label>
                <a-textarea placeholder="描述您需要的功能，AI将自动生成" />
              </div>
              <a-button type="primary" block>生成应用</a-button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 核心功能 -->
    <section id="features" class="features">
      <div class="container">
        <h2 class="section-title">核心功能</h2>
        <p class="section-desc">一站式满足企业数字化需求，AI赋能全流程开发</p>
        <div class="features-grid">
          <div class="feature-card" v-for="feature in features" :key="feature.id">
            <div class="feature-icon">{{ feature.icon }}</div>
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- 平台优势 -->
    <section id="advantages" class="advantages">
      <div class="container">
        <h2 class="section-title">平台优势</h2>
        <div class="advantages-grid">
          <div class="advantage-item" v-for="advantage in advantages" :key="advantage.id">
            <h3>{{ advantage.title }}</h3>
            <p>{{ advantage.desc }}</p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

// 核心功能数据
const features = ref([
  {
    id: 1,
    icon: '🧩',
    title: 'AI智能生成',
    desc: '输入自然语言描述，AI自动生成应用、表单、流程，无需编写任何代码'
  },
  {
    id: 2,
    icon: '⚡',
    title: '极速部署',
    desc: '生成的应用一键部署到云端，支持私有化部署，分钟级上线'
  },
  {
    id: 3,
    icon: '🔧',
    title: '可视化配置',
    desc: '拖拽式界面设计，可视化配置业务规则，零基础也能上手'
  },
  {
    id: 4,
    icon: '📱',
    title: '多端适配',
    desc: '自动适配PC、移动端、平板，一次生成全端可用'
  },
  {
    id: 5,
    icon: '🔗',
    title: 'API集成',
    desc: '无缝对接第三方系统，支持自定义API扩展，满足复杂业务需求'
  },
  {
    id: 6,
    icon: '🛡️',
    title: '安全可靠',
    desc: '多重数据加密，权限精细化控制，符合企业级安全标准'
  }
])

// 平台优势数据
const advantages = ref([
  {
    id: 1,
    title: '降低90%开发成本',
    desc: '无需专业开发人员，业务人员即可完成应用搭建，大幅节省人力成本'
  },
  {
    id: 2,
    title: '提升80%开发效率',
    desc: '传统开发数月的应用，零代码平台3分钟生成，快速响应业务需求'
  },
  {
    id: 3,
    title: '灵活扩展',
    desc: '支持功能迭代和业务变更，可视化调整，无需重新开发'
  },
  {
    id: 4,
    title: '易维护易上手',
    desc: '统一的管理后台，可视化运维，非技术人员也能轻松维护'
  }
])
</script>

<style scoped>
/* 基础变量（复用全局主色调） */
:root {
  --primary: #165DFF;
  --primary-light: #E8F3FF;
  --gray-100: #F5F7FA;
  --gray-200: #E5E6EB;
  --gray-600: #86909C;
  --gray-800: #4E5969;
  --gray-900: #1D2129;
  --white: #FFFFFF;
  --shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  --radius: 8px;
}

/* 容器适配：继承布局的content样式，移除重复的全局重置 */
.home-content {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}

/* Hero区域 */
.hero {
  background: linear-gradient(135deg, #F0F7FF 0%, #E8F3FF 100%);
  padding: 80px 0;
  margin: -24px -24px 40px -24px; /* 适配布局content的24px内边距 */
}

.hero-content {
  display: flex;
  align-items: center;
  gap: 60px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.hero-text {
  flex: 1;
}

.hero-text h1 {
  font-size: 40px;
  color: var(--gray-900);
  line-height: 1.3;
  margin-bottom: 20px;
}

.hero-desc {
  font-size: 18px;
  color: var(--gray-800);
  line-height: 1.6;
  margin-bottom: 30px;
}

.hero-image {
  flex: 1;
}

.mockup-card {
  background: var(--white);
  border-radius: 12px;
  box-shadow: var(--shadow);
  overflow: hidden;
}

.card-header {
  background: var(--primary);
  color: var(--white);
  padding: 16px;
  font-weight: 600;
}

.card-body {
  padding: 20px;
}

.form-item {
  margin-bottom: 16px;
}

.form-item label {
  display: block;
  margin-bottom: 8px;
  color: var(--gray-800);
  font-size: 14px;
}

/* 核心功能 */
.features {
  padding: 40px 0 80px;
}

.section-title {
  font-size: 32px;
  color: var(--gray-900);
  text-align: center;
  margin-bottom: 16px;
}

.section-desc {
  font-size: 16px;
  color: var(--gray-600);
  text-align: center;
  margin-bottom: 60px;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 30px;
}

.feature-card {
  background: var(--white);
  padding: 30px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  transition: transform 0.2s;
}

.feature-card:hover {
  transform: translateY(-5px);
}

.feature-icon {
  font-size: 32px;
  margin-bottom: 16px;
}

.feature-card h3 {
  font-size: 18px;
  color: var(--gray-900);
  margin-bottom: 12px;
}

.feature-card p {
  color: var(--gray-600);
  line-height: 1.6;
}

/* 平台优势 */
.advantages {
  background: var(--gray-100);
  padding: 80px 0;
  margin: 0 -24px; /* 适配布局content的24px内边距 */
}

.advantages-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 40px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.advantage-item h3 {
  font-size: 24px;
  color: var(--primary);
  margin-bottom: 12px;
}

.advantage-item p {
  color: var(--gray-800);
  line-height: 1.6;
}

/* 响应式适配 */
@media (max-width: 992px) {
  .hero-content {
    flex-direction: column;
    gap: 40px;
  }
  
  .features-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .hero-text h1 {
    font-size: 32px;
  }
}

@media (max-width: 576px) {
  .hero {
    padding: 40px 0;
  }
  
  .hero-text h1 {
    font-size: 28px;
  }
  
  .features-grid {
    grid-template-columns: 1fr;
  }
  
  .advantages-grid {
    grid-template-columns: 1fr;
  }
}
</style>