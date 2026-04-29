import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

export const getRules = () => api.get('/rules')
export const createRule = (rule) => api.post('/rules', rule)
export const updateRule = (id, rule) => api.put(`/rules/${id}`, rule)
export const deleteRule = (id) => api.delete(`/rules/${id}`)
export const reorderRules = (orderedIds) => api.post('/rules/reorder', orderedIds)
export const moveRuleUp = (id) => api.post(`/rules/${id}/move-up`)
export const moveRuleDown = (id) => api.post(`/rules/${id}/move-down`)

export const getVariables = () => api.get('/variables')
export const getPrimaryVariable = () => api.get('/variables/primary')
export const createVariable = (variable) => api.post('/variables', variable)
export const updateVariable = (id, variable) => api.put(`/variables/${id}`, variable)
export const deleteVariable = (id) => api.delete(`/variables/${id}`)
export const reorderVariables = (orderedIds) => api.post('/variables/reorder', orderedIds)

export const startExecution = (request) => 
  api.post('/execution/start', request)
export const startExecutionWithValue = (initialValue) => 
  api.post('/execution/start', { initialValue })
export const startExecutionWithVariables = (initialVariables, multiRound = false) => 
  api.post('/execution/start', { initialVariables, multiRound })
export const resetExecution = () => api.post('/execution/reset')
export const getExecutionState = () => api.get('/execution/state')

export const runBatchSimulation = (request) => 
  api.post('/simulate/batch', request)

export default api
