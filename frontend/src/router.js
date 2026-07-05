import { createRouter, createWebHashHistory } from 'vue-router'
import HomePage from './components/HomePage.vue'
import DrawingDetailPage from './views/DrawingDetailPage.vue'
import DrawingSearchPage from './views/DrawingSearchPage.vue'
import DictRuleManagementPage from './views/DictRuleManagementPage.vue'
import DocumentReviewPage from './views/DocumentReviewPage.vue'
import KnowledgeItemsPage from './views/KnowledgeItemsPage.vue'

export const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', component: HomePage },
    { path: '/welcome', component: HomePage },
    { path: '/drawingSearch', component: DrawingSearchPage },
    { path: '/documentReview', component: DocumentReviewPage },
    { path: '/drawingSearch/detail/:knowledgeItemId', component: DrawingDetailPage },
    { path: '/knowledgeBase/items', component: KnowledgeItemsPage },
    { path: '/statistics/dict-rules', component: DictRuleManagementPage }
  ]
})
