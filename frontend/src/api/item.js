import request from './axios'

export const publishItem = (data, submitToken) => {
  return request.post('/item/publish', data, {
    headers: {
      'X-Submit-Token': submitToken
    }
  })
}

export const getFeed = (params) => request.get('/item/feed', { params })
export const getMyItems = () => request.get('/item/my')
export const getItemDetail = (id) => request.get(`/item/${id}`)
export const updateItem = (id, data) => request.put(`/item/${id}`, data)
export const deleteItem = (id) => request.delete(`/item/${id}`)
export const generateAiDescription = (id) => request.post(`/item/ai-describe/${id}`)
export const applyTop = (id, reason) => request.post('/item/apply-top', null, { params: { id, reason } })

export const getSubmitToken = (businessType) => 
  request.get('/token/get', { params: { businessType } })

export const uploadFile = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/file/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
