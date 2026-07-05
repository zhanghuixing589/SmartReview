const GENERIC_QA_FAILURE = '专业问答生成失败，请稍后重试。'

const QA_ERROR_MESSAGES = {
  insufficient_balance: 'AI 服务余额不足，请充值后重试。',
  unauthorized: 'AI 服务密钥未配置或无效，请检查配置后重试。',
  rate_limit: 'AI 服务请求过于频繁，请稍后重试。',
  timeout: 'AI 服务响应超时，请稍后重试。',
  invalid_response: 'AI 服务返回格式异常，请稍后重试。'
}

export function professionalQaErrorMessage(errorCode) {
  return QA_ERROR_MESSAGES[errorCode] || GENERIC_QA_FAILURE
}
