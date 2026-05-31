import request from '../utils/request'

// 登录
export const login = (data) => {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

// 获取话题列表
export const getTopics = () => {
  return request({
    url: '/topics',
    method: 'get'
  })
}

// 创建话题
export const createTopic = (data) => {
  return request({
    url: '/topics',
    method: 'post',
    data
  })
}

// 删除话题
export const deleteTopic = (id) => {
  return request({
    url: `/topics/${id}`,
    method: 'delete'
  })
}

// 获取微博热搜话题
export const getWeiboHotTopics = () => {
  return request({
    url: '/hot-topics/weibo',
    method: 'get'
  })
}

// 获取任务列表
export const getTasks = (params) => {
  return request({
    url: '/tasks',
    method: 'get',
    params
  })
}

// 创建任务
export const createTask = (data) => {
  return request({
    url: '/tasks',
    method: 'post',
    data
  })
}

// 重试任务
export const retryTask = (id) => {
  return request({
    url: `/tasks/${id}/retry`,
    method: 'post'
  })
}

// 停止任务
export const stopTask = (id) => {
  return request({
    url: `/tasks/${id}/stop`,
    method: 'post'
  })
}

// 删除任务
export const deleteTask = (id) => {
  return request({
    url: `/tasks/${id}`,
    method: 'delete'
  })
}

// 获取评论列表
export const getComments = (params) => {
  return request({
    url: '/analysis/comments',
    method: 'get',
    params
  })
}

// 获取情感统计
export const getSentimentSummary = (topicId) => {
  return request({
    url: '/analysis/summary',
    method: 'get',
    params: { topicId }
  })
}

// 获取评论趋势
export const getTrend = (topicId) => {
  return request({
    url: '/analysis/trend',
    method: 'get',
    params: { topicId }
  })
}

export const getAnalysisReport = (topicId) => request({
  url: '/analysis/report',
  method: 'get',
  params: { topicId }
})

export const getAdminUsers = () => request({
  url: '/admin/users',
  method: 'get'
})

export const createAdminUser = (data) => request({
  url: '/admin/users',
  method: 'post',
  data
})

export const deleteAdminUser = (id) => request({
  url: `/admin/users/${id}`,
  method: 'delete'
})

export const getWeiboCookies = () => request({
  url: '/weibo-cookies',
  method: 'get'
})

export const createWeiboCookie = (data) => request({
  url: '/weibo-cookies',
  method: 'post',
  data
})

export const updateWeiboCookieEnabled = (id, enabled) => request({
  url: `/weibo-cookies/${id}/enabled`,
  method: 'post',
  data: { enabled }
})

export const deleteWeiboCookie = (id) => request({
  url: `/weibo-cookies/${id}`,
  method: 'delete'
})

export const testWeiboCookie = (id) => request({
  url: `/weibo-cookies/${id}/test`,
  method: 'post'
})
