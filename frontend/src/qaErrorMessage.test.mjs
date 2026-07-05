import assert from 'node:assert/strict'
import test from 'node:test'
import { professionalQaErrorMessage } from './qaErrorMessage.js'

test('maps known AI provider failure codes to actionable messages', () => {
  assert.equal(professionalQaErrorMessage('insufficient_balance'), 'AI 服务余额不足，请充值后重试。')
  assert.equal(professionalQaErrorMessage('unauthorized'), 'AI 服务密钥未配置或无效，请检查配置后重试。')
  assert.equal(professionalQaErrorMessage('rate_limit'), 'AI 服务请求过于频繁，请稍后重试。')
})

test('falls back to a generic professional QA failure message', () => {
  assert.equal(professionalQaErrorMessage('ai_call_failed'), '专业问答生成失败，请稍后重试。')
  assert.equal(professionalQaErrorMessage(''), '专业问答生成失败，请稍后重试。')
})
