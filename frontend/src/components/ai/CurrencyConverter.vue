<script setup>
import { computed, onMounted, ref } from 'vue'
import { getExchangeRates } from '@/services/api/exchangeRatesApi'

const props = defineProps({
  feeAmount: { type: Number, default: null }
})

const currencies = [
  ['RUB', 'Российский рубль'],
  ['USD', 'Доллар США'],
  ['EUR', 'Евро'],
  ['CNY', 'Китайский юань'],
  ['JPY', 'Японская иена'],
  ['KRW', 'Южнокорейская вона'],
  ['AED', 'Дирхам ОАЭ'],
  ['KZT', 'Казахстанский тенге'],
  ['BYN', 'Белорусский рубль'],
  ['TRY', 'Турецкая лира']
]

const amount = ref(1000)
const from = ref('RUB')
const to = ref('USD')
const rates = ref(null)
const loading = ref(false)
const error = ref('')
const amountIsValid = computed(() => Number.isFinite(amount.value) && amount.value >= 0)
const rate = computed(() => {
  if (from.value === to.value) return 1
  const source = rates.value?.rates[from.value]
  const target = rates.value?.rates[to.value]
  return Number.isFinite(source) && source > 0 && Number.isFinite(target) && target > 0
    ? target / source
    : null
})
const result = computed(() => amountIsValid.value && rate.value !== null ? amount.value * rate.value : null)
const rateFormat = new Intl.NumberFormat('ru-RU', { maximumSignificantDigits: 7 })
const updateFormat = new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'long', year: 'numeric' })

function formatAmount(value, currency) {
  return new Intl.NumberFormat('ru-RU', { style: 'currency', currency, currencyDisplay: 'code' }).format(value)
}

async function loadRates() {
  loading.value = true
  error.value = ''
  try {
    rates.value = await getExchangeRates()
  } catch (failure) {
    error.value = failure.message
  } finally {
    loading.value = false
  }
}

function swapCurrencies() {
  const previous = from.value
  from.value = to.value
  to.value = previous
}

function useFeeAmount() {
  if (to.value === 'RUB') to.value = from.value === 'RUB' ? 'USD' : from.value
  from.value = 'RUB'
  amount.value = props.feeAmount
}

onMounted(loadRates)
</script>

<template>
  <section class="cv-currency" aria-labelledby="currency-converter-title">
    <h3 id="currency-converter-title">Конвертер валют</h3>
    <div class="cv-currency__fields">
      <label>
        <span>Сумма</span>
        <input v-model.number="amount" type="number" inputmode="decimal" min="0" step="any" />
      </label>
      <label>
        <span>Из валюты</span>
        <select v-model="from">
          <option v-for="[code, name] in currencies" :key="code" :value="code">{{ code }} — {{ name }}</option>
        </select>
      </label>
      <button type="button" class="cv-currency__swap" aria-label="Поменять валюты местами" @click="swapCurrencies">⇄</button>
      <label>
        <span>В валюту</span>
        <select v-model="to">
          <option v-for="[code, name] in currencies" :key="code" :value="code">{{ code }} — {{ name }}</option>
        </select>
      </label>
    </div>

    <button v-if="feeAmount !== null" type="button" class="cv-currency__action" @click="useFeeAmount">
      Подставить сумму утильсбора
    </button>

    <div class="cv-currency__result" aria-live="polite">
      <p v-if="!amountIsValid">Введите сумму от нуля.</p>
      <template v-else-if="Number.isFinite(result)">
        <output>{{ formatAmount(result, to) }}</output>
        <p v-if="from !== to">1 {{ from }} = {{ rateFormat.format(rate) }} {{ to }}</p>
      </template>
      <p v-else-if="loading">Загружаем курсы…</p>
      <p v-else-if="error">{{ error }}</p>
      <p v-else-if="rate === null">Для выбранной пары курс недоступен.</p>
      <p v-else>Слишком большая сумма.</p>
    </div>
    <button v-if="error" type="button" class="cv-currency__action" @click="loadRates">Повторить загрузку</button>

    <footer class="cv-currency__source">
      <span v-if="rates">Курс на {{ updateFormat.format(rates.updatedAt) }}</span>
      <a href="https://www.exchangerate-api.com" target="_blank" rel="noopener noreferrer">Курсы от ExchangeRate-API</a>
      <a href="https://app.exchangerate-api.com/sign-up" target="_blank" rel="noopener noreferrer">Получить API-ключ</a>
    </footer>
  </section>
</template>

<style scoped>
.cv-currency {
  min-width: 0;
  padding: clamp(20px, 3vw, 32px);
  border: 1px solid var(--ai-border);
  border-radius: 18px;
  background: linear-gradient(155deg, rgba(23, 23, 27, .96), rgba(13, 13, 16, .96));
  box-shadow: 0 18px 45px rgba(0, 0, 0, .18);
}
.cv-currency h3 { margin: 0 0 16px; font-size: 19px; }
.cv-currency__fields {
  display: grid;
  grid-template-columns: minmax(0, .8fr) minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: end;
  gap: 10px;
}
.cv-currency__fields label { display: grid; min-width: 0; gap: 8px; }
.cv-currency__fields label > span { color: var(--ai-text); font-size: 11px; font-weight: 650; }
.cv-currency__fields input,
.cv-currency__fields select,
.cv-currency__swap {
  min-width: 0;
  height: 44px;
  padding: 0 10px;
  border: 1px solid var(--ai-border);
  border-radius: 9px;
  background: rgba(7, 7, 9, .62);
  color: var(--ai-text);
  color-scheme: dark;
  font: inherit;
  font-size: 13px;
}
.cv-currency__fields input, .cv-currency__fields select { width: 100%; }
.cv-currency__swap { width: 44px; padding: 0; color: var(--ai-bronze-light); font-size: 20px; cursor: pointer; }
.cv-currency__fields :focus-visible, .cv-currency__action:focus-visible {
  outline: 2px solid var(--ai-bronze);
  outline-offset: 2px;
}
.cv-currency__action {
  min-height: 36px;
  padding: 4px 0;
  border: 0;
  background: transparent;
  color: var(--ai-bronze-light);
  font: inherit;
  font-size: 12px;
  text-decoration: underline;
  cursor: pointer;
}
.cv-currency__result { display: grid; gap: 4px; min-height: 42px; margin: 14px 0; overflow-wrap: anywhere; }
.cv-currency__result output { color: var(--ai-bronze-light); font-size: 21px; font-weight: 750; }
.cv-currency__result p { margin: 0; color: var(--ai-muted); font-size: 12px; }
.cv-currency__source {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  padding-top: 12px;
  border-top: 1px solid var(--ai-border);
  color: var(--ai-muted);
  font-size: 11px;
}
.cv-currency__source a { color: var(--ai-bronze-light); text-decoration: underline; }
@media (max-width: 600px) {
  .cv-currency__fields { grid-template-columns: minmax(0, 1fr) auto; }
  .cv-currency__fields label { grid-column: 1 / -1; }
  .cv-currency__fields label:last-child { grid-column: 1; grid-row: 3; }
  .cv-currency__swap { grid-column: 2; grid-row: 3; }
}
</style>
