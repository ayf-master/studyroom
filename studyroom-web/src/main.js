import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './style.css'

const app = createApp(App)

// Pinia：全局状态管理（存登录信息等）
app.use(createPinia())
// 路由
app.use(router)
// Element Plus：UI 组件库
app.use(ElementPlus)

app.mount('#app')
