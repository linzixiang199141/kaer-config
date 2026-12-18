import { parseDocument } from 'yaml'

export const formats = ['STRING', 'JSON', 'XML', 'YAML']
export function formatError({ format, value }) {
  try {
    if (format === 'JSON') JSON.parse(value)
    if (format === 'YAML') {
      const doc = parseDocument(value, { schema: 'core' })
      if (doc.errors.length || doc.warnings.length) throw (doc.errors[0] || doc.warnings[0])
    }
    if (format === 'XML') {
      const doc = new DOMParser().parseFromString(value, 'application/xml')
      if (doc.doctype || doc.querySelector('parsererror')) throw Error('请输入完整 XML，并移除 DOCTYPE')
    }
    return ''
  } catch (error) { return format + ' 格式错误 · ' + error.message }
}

export function validateFields(fields) {
  const keys = new Set()
  return fields.map(({ key, format, value }) => {
    if (!key.trim() || keys.has(key)) throw Error('配置键为空或重复：' + key)
    keys.add(key)
    const error = formatError({ format, value })
    if (error) throw Error(key + ' · ' + error)
    return { key, format, value }
  })
}
