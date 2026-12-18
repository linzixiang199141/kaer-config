<script setup>
import { computed, onMounted, ref } from 'vue'
const props=defineProps({request:Function,scope:String})
const state=ref(null), error=ref(''), busy=ref(false), ticket=ref(''), accepted=ref(false)
const labels={PRIMARY:'可写主站',REPLICA:'只读副本',FENCED:'已封写'}
const dataSetIds=computed(()=>[...new Set([...Object.keys(state.value?.local||{}),...Object.keys(state.value?.observed||{})])].sort())
async function load(){
  busy.value=true; error.value=''; accepted.value=false
  try { state.value=await props.request('site',null,props.scope) }
  catch(e){state.value=null;error.value=e.message}
  finally {busy.value=false}
}
async function apply(){
  const promoting=state.value.role==='REPLICA'
  if (!window.confirm((promoting?'将副本提升为唯一写入端':'停止当前主站的配置写入')+'？工作空间 '+props.scope)) return
  busy.value=true;error.value=''
  try {
    state.value=await props.request('site/'+(promoting?'promote':'fence'),{
      reviewed:state.value,reference:ticket.value.trim(),acceptPossibleLoss:accepted.value},props.scope)
    ticket.value='';accepted.value=false
  } catch(e){error.value=e.message} finally {busy.value=false}
}
onMounted(load)
</script>
<template><section class="site-control">
  <button :disabled="busy" @click="load">刷新修订</button>
  <p v-if="error" role="alert" class="bad">{{error}}</p>
  <template v-if="state">
    <h3>{{labels[state.role]}} · 发布代次 {{state.generation}}</h3>
    <p>目标库 <code>{{state.targetId}}</code></p>
    <p v-if="state.observedAt">上次观察上游：{{new Date(state.observedAt).toLocaleString()}}。此后上游可能还有发布。</p>
    <p v-else-if="state.role==='REPLICA'">尚未取得上游修订，暂无法接管。</p>
    <table class="config-list"><thead><tr><th>配置集</th><th>本地修订</th><th>上次观察的上游修订</th></tr></thead>
    <tbody><tr v-for="dataSetId in dataSetIds" :key="dataSetId"><td>{{dataSetId}}</td><td>{{state.local[dataSetId]??'—'}}</td><td>{{state.observed?.[dataSetId]??'—'}}</td></tr></tbody></table>
    <p v-if="state.changedAt">上次切换 {{new Date(state.changedAt).toLocaleString()}} · {{state.reference}}</p>
    <form v-if="state.enabled && state.role!=='FENCED'" @submit.prevent="apply">
      <label>隔离工单编号 <input v-model="ticket" required maxlength="256"></label>
      <label v-if="state.role==='REPLICA'"><input v-model="accepted" type="checkbox">已隔离旧主，接受从本地修订接管及遗漏发布的风险</label>
      <button :disabled="busy || !ticket.trim() || (state.role==='REPLICA' && (!accepted || !state.observedAt))">{{state.role==='REPLICA'?'确认接管':'封写当前主站'}}</button>
    </form>
  </template>
</section></template>
<style scoped>
.site-control {padding:1.25rem}.site-control form {display:grid;gap:.8rem;justify-items:start;margin-top:1rem}
</style>
