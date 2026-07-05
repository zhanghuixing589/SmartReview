<template>
  <section class="home-page">
    <div class="home-kicker">SmartReview</div>
    <h1>图纸快查与文档智能审查系统</h1>
    <p class="home-lead">
      面向工程资料、图纸知识库和审查流程的内部工作台，帮助团队沉淀图纸条目、维护业务字典，并逐步接入智能检索与专业问答能力。
    </p>

    <div class="home-section">
      <h2>系统定位</h2>
      <p>
        当前系统以知识库管理和图纸智能快查为核心，围绕图纸资料的入库、检索、预览、导出和问答形成基础闭环。后续能力会继续向文档审查、统计分析和流程管理扩展。
      </p>
    </div>

    <div class="home-grid">
      <article>
        <h2>资料治理</h2>
        <p>统一维护知识条目、文件资源、图纸元数据和业务字典，让图纸资料有稳定的结构化入口。</p>
      </article>
      <article>
        <h2>智能检索</h2>
        <p>通过查询模板、自然语言检索和历史结果引用，降低查找图纸和复用审查线索的成本。</p>
      </article>
      <article>
        <h2>审查辅助</h2>
        <p>结合图纸详情、文件预览和专业问答，为后续文档智能审查与规则管理打好基础。</p>
      </article>
    </div>
  </section>
</template>

<style scoped>
.home-page {
  max-width: 980px;
  padding: 12px 4px 28px;
}

.home-kicker {
  margin-bottom: 10px;
  color: #087bd8;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0;
}

.home-page h1 {
  max-width: 760px;
  margin: 0;
  color: #172033;
  font-size: 30px;
  line-height: 1.28;
}

.home-lead {
  max-width: 760px;
  margin: 14px 0 30px;
  color: #536273;
  font-size: 15px;
  line-height: 1.8;
}

.home-section {
  max-width: 820px;
  padding: 22px 0;
  border-top: 1px solid #d9e4f0;
  border-bottom: 1px solid #d9e4f0;
}

.home-section h2,
.home-grid h2 {
  margin: 0 0 10px;
  color: #172033;
  font-size: 17px;
}

.home-section p,
.home-grid p {
  margin: 0;
  color: #5b6878;
  font-size: 14px;
  line-height: 1.75;
}

.home-grid {
  display: grid;
  max-width: 940px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 28px;
  margin-top: 28px;
}

.home-grid article {
  min-width: 0;
}

@media (max-width: 900px) {
  .home-grid {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .home-page h1 {
    font-size: 24px;
  }
}
</style>
