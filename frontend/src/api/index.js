import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// Rules API
export const getRules = () => api.get('/rules')
export const createRule = (rule) => api.post('/rules', rule)
export const updateRule = (id, rule) => api.put(`/rules/${id}`, rule)
export const deleteRule = (id) => api.delete(`/rules/${id}`)

// Execution API
export const startExecution = (initialValue) => 
  api.post('/execution/start', { initialValue })
export const resetExecution = () => api.post('/execution/reset')
export const getExecutionState = () => api.get('/execution/state')

export default api
