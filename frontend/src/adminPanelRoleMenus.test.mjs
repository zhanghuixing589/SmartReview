import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const adminPanel = readFileSync(new URL('./components/AdminPanel.vue', import.meta.url), 'utf8')
const api = readFileSync(new URL('./api.js', import.meta.url), 'utf8')

assert.match(adminPanel, /分配菜单/)
assert.match(adminPanel, /menuAssignDialog/)
assert.match(adminPanel, /<el-tree[\s\S]*show-checkbox[\s\S]*node-key="id"/)
assert.match(adminPanel, /async function openMenuAssignDialog\(row\)/)
assert.match(adminPanel, /await roleApi\.menuIds\(row\.id\)/)
assert.match(adminPanel, /await roleApi\.assignMenus\(menuAssignDialog\.role\.id,/)

assert.match(api, /menuIds\(id\)\s*{[\s\S]*\/system\/roles\/\$\{id\}\/menus/)
assert.match(api, /assignMenus\(id, menuIds\)\s*{[\s\S]*\/system\/roles\/\$\{id\}\/menus/)
