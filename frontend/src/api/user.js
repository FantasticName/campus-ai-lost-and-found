import request from './axios'

export const login = (data) => request.post('/user/login', data)
export const register = (data) => request.post('/user/register', data)
export const getCurrentUser = () => request.get('/user/current')
export const updateProfile = (data) => request.post('/user/update', data)
export const changePassword = (data) => request.post('/user/password/update', data)
export const uploadAvatar = (formData) => request.post('/user/avatar', formData, {
  headers: {
    'Content-Type': 'multipart/form-data'
  }
})
