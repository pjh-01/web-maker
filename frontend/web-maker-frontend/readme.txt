1.
src\layouts\BasicLayout.vue里的
    <a-layout-content class="content">
      <router-view />
    </a-layout-content>

    <router-view/> 只是一个占位符，Vue Router 会在它的位置渲染当前 匹配路径对应的组件
当浏览器地址栏是 / 时，路由器匹配到第一条规则，把 HomeView 插进去；地址栏是 /about 时，匹配第二条，会异步加载并渲染 AboutView.vue

2.
routes: [
  {
    path: '/',
    name: 'home',
    component: HomeView,
  },
  {
    path: '/about',
    name: 'about',
    // route level code-splitting
    // this generates a separate chunk (About.[hash].js) for this route
    // which is lazy-loaded when the route is visited.
    component: () => import('../views/AboutView.vue'),
  },
],
观察上述代码，会发现component支持直接传入组件、或者使用import按需懒加载组件，按需加载是一种优化
首次打开站点性能的方式。

3.
openapi自动生成后端接口（需要后端打开）
在根目录配置openapi2ts.config.ts，注意：schemaPath不是swagger的可视化html路径，而是json接口
在package.json/scripts 配置"openapi2ts": "openapi2ts"