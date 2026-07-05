import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const source = readFileSync(new URL('./components/AdminPanel.vue', import.meta.url), 'utf8')

assert.match(source, /<el-form-item label="角色"[\s\S]*?<el-select[\s\S]*?v-model="userDialog\.form\.roleCode"/)
assert.match(source, /v-for="role in roleOptions\.records"/)
assert.match(source, /async function ensureRoleOptions\(\)/)
assert.match(source, /await ensureRoleOptions\(\)[\s\S]*userDialog\.visible = true/)
