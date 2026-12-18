// 快照按配置键比较。空字符串与缺失键分别保留，格式单独变化也计入修改。
export function compareFields(before, after) {
  const index = fields => new Map(fields.filter(f => f.key).map(f => [f.key, f]))
  const old = index(before), next = index(after)
  const changes = []
  for (const key of new Set([...old.keys(), ...next.keys()])) {
    const previous = old.get(key), current = next.get(key)
    if (previous && current && previous.format === current.format && previous.value === current.value) continue
    changes.push({ key, previous, current, type: !previous ? 'added' : !current ? 'deleted' : 'modified' })
  }
  return changes
}
export const labels = { added: '新增', modified: '修改', deleted: '删除' }
