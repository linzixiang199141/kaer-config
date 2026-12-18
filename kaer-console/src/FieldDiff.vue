<script setup>
import { labels } from './diff.js'
defineProps({ changes: Array, before: String, after: String })
</script>
<template>
  <div class="diff-panel">
    <div class="diff-title"><h3>字段对比</h3><small>{{ before }} → {{ after }}</small></div>
    <p v-if="!changes.length" class="empty">两个快照的字段一致</p>
    <article v-for="item in changes" :key="item.key">
      <slot name="select" :item="item"/><b :class="['tag',item.type]">{{labels[item.type]}}</b> <code>{{item.key}}</code>
      <div class="values"><div v-for="(side,i) in [item.previous,item.current]" :key="i">
        <small>{{i ? after : before}} · {{side?.format || '无此键'}}</small>
        <pre>{{side ? (side.value === '' ? '（空字符串）' : side.value) : '—'}}</pre>
      </div></div>
    </article>
  </div>
</template>
