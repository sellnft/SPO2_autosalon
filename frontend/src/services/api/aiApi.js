import api from '@/services/api/axios'

export const aiApi = {
  async chat(payload) {
    const { data } = await api.post('/ai/chat', payload, { timeout: 60000 })
    return data
  },

  async calculateRecycleFee(payload) {
    const { data } = await api.post('/ai/recycle-fee', payload)
    return data
  }
}

export default aiApi
