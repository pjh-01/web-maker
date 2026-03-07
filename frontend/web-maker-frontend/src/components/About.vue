<template>
  <div class="about-content">
    <!-- 面包屑 -->
    <div class="breadcrumb">
      <a-breadcrumb>
        <a-breadcrumb-item>
          <router-link to="/">首页</router-link>
        </a-breadcrumb-item>
        <a-breadcrumb-item>关于我们</a-breadcrumb-item>
      </a-breadcrumb>
    </div>

    <!-- 关于我们 -->
    <section class="about-intro">
      <div class="container">
        <h2 class="section-title">关于AI零代码生成平台</h2>
        <div class="intro-content">
          <div class="intro-text">
            <p>AI零代码生成平台是由一支深耕企业数字化领域10年+的团队打造，致力于通过人工智能技术降低企业开发门槛，让每个企业都能快速拥有数字化能力。</p>
            <p class="mt-4">我们坚信，技术的价值在于普惠。传统的软件开发模式成本高、周期长、门槛高，大量中小企业无法承担数字化转型的成本。为此，我们融合大语言模型、低代码引擎、可视化配置等前沿技术，打造了这款AI零代码生成平台，让业务人员无需编写代码，即可完成企业级应用的搭建、部署和运维。</p>
            <p class="mt-4">自平台上线以来，已服务超过1000家企业，覆盖电商、制造、教育、医疗、政务等多个行业，帮助客户平均节省80%的开发成本，90%的应用实现3天内上线。</p>
            <div class="stats">
              <div class="stat-item" v-for="stat in stats" :key="stat.id">
                <span class="stat-number">{{ stat.number }}</span>
                <span class="stat-label">{{ stat.label }}</span>
              </div>
            </div>
          </div>
          <div class="intro-image">
            <a-image 
              src="https://picsum.photos/500/300?random=1" 
              alt="AI零代码平台团队" 
              style="border-radius: 8px; box-shadow: var(--shadow);"
            />
            <p class="image-desc">我们的研发团队</p>
          </div>
        </div>
      </div>
    </section>

    <!-- 核心团队 -->
    <section class="team">
      <div class="container">
        <h2 class="section-title">核心团队</h2>
        <p class="section-desc">专业的团队，打造专业的产品</p>
        <div class="team-grid">
          <div class="team-card" v-for="member in teamMembers" :key="member.id">
            <div class="team-avatar">{{ member.avatar }}</div>
            <h3>{{ member.name }}</h3>
            <p class="position">{{ member.position }}</p>
            <p class="desc">{{ member.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- 联系我们 -->
    <section class="contact">
      <div class="container">
        <h2 class="section-title">联系我们</h2>
        <div class="contact-content">
          <div class="contact-info">
            <div class="info-item">
              <span class="info-icon">📍</span>
              <div class="info-text">
                <h4>公司地址</h4>
                <p>上海市浦东新区张江高科技园区博云路2号</p>
              </div>
            </div>
            <div class="info-item">
              <span class="info-icon">📞</span>
              <div class="info-text">
                <h4>联系电话</h4>
                <p>400-123-4567</p>
              </div>
            </div>
            <div class="info-item">
              <span class="info-icon">📧</span>
              <div class="info-text">
                <h4>邮箱地址</h4>
                <p>contact@ailcplatform.com</p>
              </div>
            </div>
          </div>
          <div class="contact-form">
            <a-form @submit.prevent="submitForm" layout="vertical">
              <a-form-item label="姓名" name="name" :rules="[{ required: true, message: '请输入您的姓名' }]">
                <a-input v-model:value="form.name" placeholder="请输入您的姓名" />
              </a-form-item>
              <a-form-item label="电话" name="phone" :rules="[{ required: true, message: '请输入您的联系电话' }]">
                <a-input v-model:value="form.phone" placeholder="请输入您的联系电话" />
              </a-form-item>
              <a-form-item label="需求描述" name="desc" :rules="[{ required: true, message: '请描述您的需求' }]">
                <a-textarea v-model:value="form.desc" placeholder="请描述您的需求，我们会尽快联系您" rows="4" />
              </a-form-item>
              <a-form-item>
                <a-button type="primary" html-type="submit" block>提交需求</a-button>
              </a-form-item>
            </a-form>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
// import { ElMessage } from 'element-plus' // 可选：如需消息提示，需安装element-plus

// 统计数据
const stats = ref([
  { id: 1, number: '1000+', label: '服务企业' },
  { id: 2, number: '80%', label: '成本节省' },
  { id: 3, number: '3天', label: '平均上线周期' },
  { id: 4, number: '5+', label: '覆盖行业' }
])

// 团队成员
const teamMembers = ref([
  {
    id: 1,
    avatar: '张',
    name: '张明',
    position: '创始人 & CEO',
    desc: '前阿里资深架构师，15年企业级产品研发经验'
  },
  {
    id: 2,
    avatar: '李',
    name: '李华',
    position: 'CTO',
    desc: '人工智能专家，主导多个大模型落地项目'
  },
  {
    id: 3,
    avatar: '王',
    name: '王芳',
    position: '产品总监',
    desc: '10年低代码平台产品设计经验'
  },
  {
    id: 4,
    avatar: '赵',
    name: '赵强',
    position: '运营总监',
    desc: '深耕企业服务领域8年，擅长客户成功体系搭建'
  }
])

// 表单数据
const form = ref({
  name: '',
  phone: '',
  desc: ''
})

// 提交表单
const submitForm = () => {
  // 模拟表单提交
  console.log('表单提交：', form.value)
  // 可选：消息提示
  // ElMessage.success('需求提交成功，我们会尽快联系您！')
  
  // 重置表单
  form.value = {
    name: '',
    phone: '',
    desc: ''
  }
}
</script>

<style scoped>
/* 基础变量 */
:root {
  --primary: #165DFF;
  --primary-light: #E8F3FF;
  --gray-100: #F5F7FA;
  --gray-200: #E5E6EB;
  --gray-300: #C9CDD4;
  --gray-600: #86909C;
  --gray-800: #4E5969;
  --gray-900: #1D2129;
  --white: #FFFFFF;
  --shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  --radius: 8px;
}

/* 容器适配 */
.about-content {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
}

/* 面包屑 */
.breadcrumb {
  margin-bottom: 40px;
}

/* 关于我们 */
.about-intro {
  padding: 20px 0 60px;
}

.section-title {
  font-size: 32px;
  color: var(--gray-900);
  text-align: center;
  margin-bottom: 40px;
}

.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.intro-content {
  display: flex;
  gap: 60px;
  align-items: center;
}

.intro-text {
  flex: 1;
  font-size: 16px;
  line-height: 1.8;
  color: var(--gray-800);
}

.mt-4 {
  margin-top: 16px;
}

.stats {
  display: flex;
  gap: 30px;
  margin-top: 30px;
  flex-wrap: wrap;
}

.stat-item {
  text-align: center;
  flex: 1;
  min-width: 100px;
}

.stat-number {
  display: block;
  font-size: 28px;
  font-weight: 700;
  color: var(--primary);
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: var(--gray-600);
}

.intro-image {
  flex: 1;
  text-align: center;
}

.image-desc {
  margin-top: 16px;
  font-size: 14px;
  color: var(--gray-600);
}

/* 核心团队 */
.team {
  background: var(--gray-100);
  padding: 60px 0;
  margin: 0 -24px; /* 适配布局content的24px内边距 */
}

.section-desc {
  font-size: 16px;
  color: var(--gray-600);
  text-align: center;
  margin-bottom: 60px;
}

.team-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 30px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.team-card {
  background: var(--white);
  padding: 30px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  text-align: center;
  transition: transform 0.2s;
}

.team-card:hover {
  transform: translateY(-5px);
}

.team-avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: var(--primary-light);
  color: var(--primary);
  font-size: 32px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
}

.team-card h3 {
  font-size: 18px;
  color: var(--gray-900);
  margin-bottom: 8px;
}

.position {
  color: var(--primary);
  font-size: 14px;
  margin-bottom: 12px;
  display: block;
}

.desc {
  font-size: 14px;
  color: var(--gray-600);
  line-height: 1.6;
}

/* 联系我们 */
.contact {
  padding: 60px 0;
}

.contact-content {
  display: flex;
  gap: 60px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.contact-info {
  flex: 1;
}

.info-item {
  display: flex;
  gap: 16px;
  margin-bottom: 30px;
  align-items: flex-start;
}

.info-icon {
  font-size: 24px;
  color: var(--primary);
}

.info-text h4 {
  font-size: 18px;
  color: var(--gray-900);
  margin-bottom: 8px;
}

.info-text p {
  font-size: 16px;
  color: var(--gray-600);
  line-height: 1.6;
}

.contact-form {
  flex: 1;
  background: var(--white);
  padding: 30px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}

/* 响应式适配 */
@media (max-width: 992px) {
  .intro-content {
    flex-direction: column;
    gap: 40px;
  }
  
  .team-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .contact-content {
    flex-direction: column;
    gap: 40px;
  }
}

@media (max-width: 768px) {
  .team-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 576px) {
  .section-title {
    font-size: 28px;
  }
  
  .stats {
    flex-direction: column;
    gap: 20px;
  }
}
</style>