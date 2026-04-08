<template>
  <div class="models-page">
    <el-card class="catalog-card">
      <template #header>
        <div class="card-header">
          <span>公开预训练模型库</span>
          <el-button type="primary" @click="loadAll">刷新</el-button>
        </div>
      </template>

      <el-alert
        title="这些模型已经按安检场景整理好，支持图片检测，也能直接用于视频逐帧检测。首次启用远程权重时，推理服务会自动下载并缓存模型。"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
      />

      <el-row :gutter="16">
        <el-col v-for="item in catalog" :key="item.catalogId" :xs="24" :md="12">
          <el-card shadow="hover" class="catalog-item">
            <template #header>
              <div class="catalog-header">
                <div>
                  <div class="catalog-title">{{ item.modelName }}</div>
                  <div class="catalog-subtitle">{{ item.dataset }} · {{ item.versionNo }}</div>
                </div>
                <div class="catalog-state">
                  <el-tag v-if="item.importedModelId" :type="item.importedModelActive === 1 ? 'success' : 'info'">
                    {{ item.importedModelActive === 1 ? '已启用' : '已导入' }}
                  </el-tag>
                  <el-tag v-else type="warning">未导入</el-tag>
                </div>
              </div>
            </template>

            <div class="meta-line">
              <span>适用</span>
              <strong>{{ item.supportsImage ? '图片' : '否' }} / {{ item.supportsVideo ? '视频' : '否' }}</strong>
            </div>
            <div class="meta-line">
              <span>指标</span>
              <strong>mAP50 {{ formatMetric(item.map50) }} / mAP50-95 {{ formatMetric(item.map5095) }}</strong>
            </div>
            <div class="meta-line">
              <span>输入尺寸</span>
              <strong>{{ item.inputSize || '640x640' }}</strong>
            </div>
            <div class="remark">{{ item.remark }}</div>

            <div class="class-wrap">
              <el-tag v-for="label in item.classCodes || []" :key="label" size="small" class="class-tag">
                {{ label }}
              </el-tag>
            </div>

            <div class="link-row">
              <el-link :href="item.sourceUrl" target="_blank" type="primary">权重来源</el-link>
              <el-link :href="item.referenceUrl" target="_blank">数据集/论文</el-link>
            </div>

            <div class="action-row">
              <el-button
                v-if="!item.importedModelId"
                type="primary"
                :loading="importingId === item.catalogId"
                @click="importCatalog(item)"
              >
                导入到系统
              </el-button>
              <el-button
                v-else
                type="success"
                :disabled="item.importedModelActive === 1"
                @click="activateById(item.importedModelId)"
              >
                设为启用
              </el-button>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </el-card>

    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <span>模型版本管理</span>
          <el-button type="primary" @click="open()">新增模型</el-button>
        </div>
      </template>

      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="modelName" label="模型" min-width="180" />
        <el-table-column prop="versionNo" label="版本" width="120" />
        <el-table-column prop="frameworkType" label="框架" width="140" />
        <el-table-column prop="thresholdDefault" label="默认阈值" width="120" />
        <el-table-column prop="isActive" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.isActive === 1 ? 'success' : 'info'">
              {{ row.isActive === 1 ? '启用中' : '未启用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="modelPath" label="模型路径" min-width="300" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="260" show-overflow-tooltip />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="open(row)">编辑</el-button>
            <el-button size="small" type="success" :disabled="row.isActive === 1" @click="activateById(row.id)">启用</el-button>
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-dialog v-model="visible" title="模型版本" width="640px">
        <el-form label-position="top">
          <el-form-item label="模型名称"><el-input v-model="form.modelName" /></el-form-item>
          <el-form-item label="版本号"><el-input v-model="form.versionNo" /></el-form-item>
          <el-form-item label="推理方式"><el-input v-model="form.frameworkType" placeholder="python_service / onnx" /></el-form-item>
          <el-form-item label="模型路径">
            <el-input v-model="form.modelPath" placeholder="本地路径、Hugging Face 直链或 Ultralytics 模型别名" />
          </el-form-item>
          <el-form-item label="输入尺寸"><el-input v-model="form.inputSize" placeholder="例如 640x640" /></el-form-item>
          <el-form-item label="默认阈值">
            <el-input-number v-model="form.thresholdDefault" :min="0" :max="1" :step="0.05" />
          </el-form-item>
          <el-form-item label="是否启用">
            <el-switch v-model="activeSwitch" active-text="启用" inactive-text="不启用" />
          </el-form-item>
          <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="save">保存</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const rows = ref([])
const catalog = ref([])
const visible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const importingId = ref('')

const form = reactive({
  modelName: '',
  versionNo: '',
  frameworkType: 'python_service',
  modelPath: '',
  inputSize: '640x640',
  thresholdDefault: 0.25,
  isActive: 0,
  remark: '',
})
const activeSwitch = ref(false)

async function loadModels() {
  const res = await api.models()
  if (res.success) rows.value = res.data || []
}

async function loadCatalog() {
  const res = await api.modelCatalog()
  if (res.success) catalog.value = res.data || []
}

async function loadAll() {
  await Promise.all([loadModels(), loadCatalog()])
}

function open(row) {
  editingId.value = row?.id || null
  Object.assign(form, {
    modelName: row?.modelName || '',
    versionNo: row?.versionNo || '',
    frameworkType: row?.frameworkType || 'python_service',
    modelPath: row?.modelPath || '',
    inputSize: row?.inputSize || '640x640',
    thresholdDefault: row?.thresholdDefault ?? 0.25,
    isActive: row?.isActive ?? 0,
    remark: row?.remark || '',
  })
  activeSwitch.value = form.isActive === 1
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    form.isActive = activeSwitch.value ? 1 : 0
    const res = editingId.value ? await api.updateModel(editingId.value, form) : await api.createModel(form)
    if (!res.success) throw new Error(res.message)
    ElMessage.success('保存成功')
    visible.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function importCatalog(item) {
  importingId.value = item.catalogId
  try {
    const res = await api.importCatalogModel(item.catalogId)
    if (!res.success) throw new Error(res.message)
    ElMessage.success(`已导入 ${item.modelName}`)
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '导入失败')
  } finally {
    importingId.value = ''
  }
}

async function activateById(id) {
  try {
    const res = await api.activateModel(id)
    if (!res.success) throw new Error(res.message)
    ElMessage.success('模型已启用')
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '启用失败')
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除模型 ${row.modelName} 吗？`, '提示', { type: 'warning' })
  const res = await api.deleteModel(row.id)
  if (res.success) {
    ElMessage.success('已删除')
    await loadAll()
  } else {
    ElMessage.error(res.message || '删除失败')
  }
}

function formatMetric(value) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(3)
}

onMounted(loadAll)
</script>

<style scoped>
.models-page {
  display: grid;
  gap: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.catalog-item {
  margin-bottom: 16px;
  min-height: 260px;
}

.catalog-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.catalog-title {
  font-size: 16px;
  font-weight: 700;
}

.catalog-subtitle {
  color: #666;
  margin-top: 4px;
}

.meta-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
  color: #444;
}

.remark {
  margin: 12px 0;
  color: #555;
  line-height: 1.6;
}

.class-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.class-tag {
  margin: 0;
}

.link-row,
.action-row {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-top: 12px;
}
</style>
