<template>
  <section class="document-review-page">
    <div class="page-heading">
      <div>
        <h1>文档智能审查</h1>
        <p>该入口已按角色权限开放，后续将承载依据文件、被审文件上传、审查任务、结果列表和预览定位。</p>
      </div>
      <el-tag effect="plain" type="info">建设中</el-tag>
    </div>

    <div class="empty-panel">
      <el-empty description="文档智能审查页面正在接入">
        <el-button type="primary" @click="$router.push('/welcome')">返回首页</el-button>
      </el-empty>
    </div>
  </section>
</template>

<style scoped>
.document-review-page {
  min-height: calc(100dvh - 72px);
  padding: 8px 4px 28px;
}

.page-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-heading h1 {
  margin: 0 0 6px;
  color: #172033;
  font-size: 22px;
}

.page-heading p {
  margin: 0;
  color: #66758a;
  font-size: 14px;
}

.empty-panel {
  display: grid;
  min-height: 360px;
  place-items: center;
  border: 1px solid #d8e3f0;
  border-radius: 8px;
  background: #fff;
}
</style>
