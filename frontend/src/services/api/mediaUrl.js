import config from '@/config'

export function mediaUrl(path) {
  if (!path?.startsWith('/img/') || !/^https?:\/\//i.test(config.api.baseURL)) return path
  return new URL(path, config.api.baseURL).href
}
