<template>
  <el-config-provider :locale="zhCn">
    <router-view />
    <LucianToastStack />
  </el-config-provider>
</template>

<script setup lang="ts">
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import LucianToastStack from '@/components/LucianToastStack.vue'
</script>
