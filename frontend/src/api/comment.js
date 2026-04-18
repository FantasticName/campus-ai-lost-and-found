import request from './axios'

export const publishComment = (itemId, content, parentId) => 
  request.post('/comment/publish', null, { params: { itemId, content, parentId } })

export const getCommentList = (itemId) => 
  request.get(`/comment/list/${itemId}`)

export const submitReport = (data, submitToken) => 
  request.post('/report/submit', null, { 
    params: data,
    headers: { 'X-Submit-Token': submitToken } 
  })
