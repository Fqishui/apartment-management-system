<template>
  <div class="stat-card" :class="tone">
    <div class="stat-icon">
      <el-icon><component :is="icon" /></el-icon>
    </div>
    <div class="stat-body">
      <div class="stat-label">{{ label }}</div>
      <div class="stat-value">
        {{ value }}<span v-if="unit" class="stat-unit">{{ unit }}</span>
      </div>
      <div v-if="hint" class="stat-hint">{{ hint }}</div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, default: '' },
  value: { type: [Number, String], default: 0 },
  unit: { type: String, default: '' },
  icon: { type: String, default: 'DataLine' },
  hint: { type: String, default: '' },
  tone: { type: String, default: 'blue' }
})
</script>

<style scoped>
.stat-card {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  background: #fff;
  border-radius: 12px;
  padding: 18px;
  box-shadow: 0 2px 12px rgba(20, 40, 90, 0.06);
  border: 1px solid rgba(47, 99, 242, 0.05);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  background: #eaf0ff;
  color: #2f63f2;
}

.stat-label {
  font-size: 13px;
  color: #6b7a90;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  margin-top: 6px;
  line-height: 1.1;
  color: #1f2d3d;
}

.stat-unit {
  font-size: 13px;
  font-weight: 500;
  margin-left: 3px;
  color: #6b7a90;
}

.stat-hint {
  font-size: 12px;
  color: #93a0b4;
  margin-top: 6px;
}

.stat-card.green .stat-icon {
  background: #e7f7f1;
  color: #17a67c;
}

.stat-card.orange .stat-icon {
  background: #fff3e6;
  color: #e08a22;
}

.stat-card.purple .stat-icon {
  background: #f0ecff;
  color: #7059d8;
}
</style>
