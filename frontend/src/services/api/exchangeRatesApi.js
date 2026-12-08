// Open Access обновляется раз в день и работает без ключа:
// https://www.exchangerate-api.com/docs/free
const ENDPOINT = 'https://open.er-api.com/v6/latest/RUB'
const CACHE_KEY = 'carvibe.exchange-rates.rub.v1'
const ONE_HOUR = 60 * 60 * 1000

let snapshot
let pending

function isFresh(value) {
  return value?.rates?.RUB === 1 && Number.isFinite(value.updatedAt) && value.expiresAt > Date.now()
}

function readCache() {
  try {
    const stored = JSON.parse(localStorage.getItem(CACHE_KEY))
    return isFresh(stored) ? stored : undefined
  } catch {
    return undefined
  }
}

async function fetchRates() {
  const controller = new AbortController()
  const timeout = setTimeout(() => controller.abort(), 10000)
  let response
  let data
  try {
    response = await fetch(ENDPOINT, { signal: controller.signal, credentials: 'omit' })
    if (response.ok) data = await response.json()
  } catch {
    throw new Error('Не удалось загрузить курсы валют. Проверьте подключение и повторите попытку.')
  } finally {
    clearTimeout(timeout)
  }

  if (response.status === 429) {
    throw new Error('Сервис курсов ограничил число запросов. Повторите попытку позже.')
  }
  if (data?.result !== 'success' || data.base_code !== 'RUB' || data.rates?.RUB !== 1
      || !Number.isFinite(data.time_last_update_unix)) {
    throw new Error('Курсы валют временно недоступны. Повторите попытку позже.')
  }

  const now = Date.now()
  const nextUpdate = data.time_next_update_unix * 1000
  snapshot = {
    rates: data.rates,
    updatedAt: data.time_last_update_unix * 1000,
    expiresAt: nextUpdate > now ? nextUpdate : now + ONE_HOUR
  }
  try {
    localStorage.setItem(CACHE_KEY, JSON.stringify(snapshot))
  } catch {
    // В браузере без localStorage курсы остаются в памяти.
  }
  return snapshot
}

export async function getExchangeRates() {
  if (isFresh(snapshot)) return snapshot
  snapshot = readCache()
  if (snapshot) return snapshot

  pending ??= fetchRates().finally(() => { pending = undefined })
  return pending
}
