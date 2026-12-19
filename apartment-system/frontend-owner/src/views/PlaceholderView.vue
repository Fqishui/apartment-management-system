<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ route.meta.title }}</h2>
        <p class="page-desc">该模块正在开发中，将在 {{ route.meta.stage }} 阶段交付。</p>
      </div>
    </div>

    <div class="panel">
      <el-empty :image-size="90" description="功能建设中，敬请期待">
        <el-button type="primary" plain @click="router.push('/dashboard')">返回工作台</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
</script>
