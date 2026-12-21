<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">收费规则与财务监管</h2>
        <p class="page-desc">本期完成三角色与平台结构调整，收费模块作为独立业务模块在下一阶段开发</p>
      </div>
    </div>

    <div class="panel">
      <div class="plan-head">
        <el-icon><Money /></el-icon>
        <div>
          <div class="plan-title">收费模块规划中</div>
          <div class="plan-desc">当前版本不包含账单、缴费与押金功能，本页仅说明后续建设范围与角色分工</div>
        </div>
      </div>

      <div class="role-grid">
        <div v-for="item in roles" :key="item.role" class="role-card">
          <div class="role-name">{{ item.role }}</div>
          <ul>
            <li v-for="line in item.items" :key="line">{{ line }}</li>
          </ul>
        </div>
      </div>

      <div class="stage">
        <div class="stage-title">后续开发顺序</div>
        <ol>
          <li v-for="item in stages" :key="item">{{ item }}</li>
        </ol>
      </div>
    </div>
  </div>
</template>

<script setup>
import { Money } from '@element-plus/icons-vue'

const roles = [
  {
    role: '系统管理员',
    items: ['收费规则与标准配置', '账单全局监管', '费用减免与退款审批', '财务统计与对账']
  },
  {
    role: '公寓运营人员',
    items: ['账单生成与发布', '线下收款登记', '欠费查询与催缴', '押金结算与费用调整申请']
  },
  {
    role: '业主',
    items: ['查看个人账单', '在线缴费与缴费记录', '下载电子收据', '押金查询与费用异议']
  }
]

const stages = [
  '收费项目与收费标准管理',
  '账单生成与账单明细',
  '业主账单查询与在线缴费',
  '物业线下收款登记与欠费催缴',
  '费用减免、押金抵扣与退款处理',
  '电子收据与收费统计报表'
]
</script>

<style scoped>
.plan-head {
  display: flex;
  gap: 14px;
  align-items: center;
  background: var(--brand-light);
  border-radius: 10px;
  padding: 16px 18px;
}

.plan-head .el-icon {
  font-size: 26px;
  color: var(--brand);
}

.plan-title {
  font-size: 15px;
  font-weight: 600;
}

.plan-desc {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 4px;
}

.role-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-top: 18px;
}

.role-card {
  background: #f7f9fe;
  border-radius: 10px;
  padding: 16px 18px;
}

.role-name {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}

.role-card ul {
  margin: 0;
  padding-left: 18px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 2;
}

.stage {
  margin-top: 18px;
}

.stage-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
}

.stage ol {
  margin: 0;
  padding-left: 20px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 2;
}

@media (max-width: 1100px) {
  .role-grid {
    grid-template-columns: 1fr;
  }
}
</style>
