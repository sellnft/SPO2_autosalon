<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import aiApi from '@/services/api/aiApi'
import CurrencyConverter from '@/components/ai/CurrencyConverter.vue'

const activeTab = ref('chat')
const activeTopic = ref('general')
const draft = ref('')
const messages = ref([])
const isSending = ref(false)
const chatError = ref('')
const messagesContainer = ref(null)
const draftInput = ref(null)

const topics = [
  {
    id: 'general',
    label: 'Общие вопросы',
    description: 'Объяснит характеристики, сравнит модели и поможет разобраться в авто-теме',
    icon: '✦'
  },
  {
    id: 'car-selection',
    label: 'Подбор автомобиля',
    description: 'Учитывает бюджет, параметры и опубликованные объявления CarVibe',
    icon: '⌕'
  },
  {
    id: 'maintenance',
    label: 'Обслуживание',
    description: 'Подскажет, что проверить и какие данные нужны для регламента',
    icon: '⚙'
  },
  {
    id: 'inspection',
    label: 'Проверка перед покупкой',
    description: 'Составит список проверок кузова, документов и техники',
    icon: '✓'
  }
]

const activeTopicInfo = computed(() => topics.find(item => item.id === activeTopic.value) || topics[0])

const examples = computed(() => {
  const prompts = {
    general: [
      'На что смотреть при выборе первого автомобиля?',
      'Чем отличается вариатор от классического автомата?',
      'Какие расходы учитывать кроме цены покупки?'
    ],
    'car-selection': [
      'Подбери седан или универсал до 1 500 000 ₽ для города и трассы',
      'Нужен надёжный автомат, бюджет до 2 млн ₽, пробег желательно до 120 000 км',
      'Какие варианты есть в каталоге CarVibe до 1 млн ₽?'
    ],
    maintenance: [
      'Как составить план обслуживания автомобиля после покупки?',
      'Какие данные нужны, чтобы определить регламент замены масла в АКПП?',
      'Что проверить, если двигатель начал перегреваться?'
    ],
    inspection: [
      'Составь чек-лист осмотра подержанного автомобиля',
      'Как проверить кузов толщиномером и какие зоны смотреть?',
      'Что обязательно проверить на диагностике перед покупкой?'
    ]
  }
  return prompts[activeTopic.value] || prompts.general
})


watch(
  () => [messages.value.length, isSending.value],
  async () => {
    await nextTick()
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  }
)

function selectTopic(topic) {
  activeTopic.value = topic
  chatError.value = ''
}

function addExample(prompt) {
  draft.value = prompt
  nextTick(() => draftInput.value?.focus())
}

async function sendMessage() {
  const content = draft.value.trim()
  if (!content || isSending.value) return

  const userMessage = { role: 'user', content }
  messages.value.push(userMessage)
  draft.value = ''
  chatError.value = ''
  isSending.value = true

  try {
    const history = messages.value
      .filter(message => !message.isError)
      .slice(-12)
      .map(({ role, content: text }) => ({ role, content: text }))

    const response = await aiApi.chat({
      topic: activeTopic.value,
      messages: history
    })

    messages.value.push({ role: 'assistant', content: response.answer })
  } catch (error) {
    chatError.value = error?.message || 'Не удалось получить ответ. Проверьте подключение и попробуйте ещё раз.'
  } finally {
    isSending.value = false
    await nextTick()
    draftInput.value?.focus()
  }
}

function clearChat() {
  if (isSending.value) return
  messages.value = []
  chatError.value = ''
  draft.value = ''
}

function handleComposerKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    sendMessage()
  }
}

// Калькулятор утильсбора
const feeForm = ref({
  engineVolumeCc: 1998,
  powerHp: 150,
  vehicleOlderThanThreeYears: false,
  personalUse: false
})
const feeResult = ref(null)
const feeError = ref('')
const feeLoading = ref(false)

const formatRoubles = value => new Intl.NumberFormat('ru-RU', {
  style: 'currency',
  currency: 'RUB',
  maximumFractionDigits: 0
}).format(Number(value) || 0)

async function calculateFee() {
  feeLoading.value = true
  feeError.value = ''
  feeResult.value = null

  try {
    feeResult.value = await aiApi.calculateRecycleFee({
      engineVolumeCc: Number(feeForm.value.engineVolumeCc),
      powerHp: Number(feeForm.value.powerHp),
      vehicleOlderThanThreeYears: feeForm.value.vehicleOlderThanThreeYears,
      personalUse: feeForm.value.personalUse
    })
  } catch (error) {
    feeError.value = error?.message || 'Не удалось выполнить расчёт. Попробуйте позже.'
  } finally {
    feeLoading.value = false
  }
}
</script>

<template>
  <div class="cv-ai-page">
    <header class="cv-ai-heading">
      <div class="cv-ai-eyebrow"><span class="cv-ai-eyebrow__spark">✦</span> CARVIBE INTELLIGENCE</div>
      <div class="cv-ai-heading__row">
        <div>
          <h1>AI-помощник</h1>
          <p>Автомобильные решения — от подбора машины до планирования обслуживания.</p>
        </div>
        <div class="cv-ai-heading__status"><span></span> AI через backend</div>
      </div>
    </header>

    <div class="cv-ai-tabs" role="tablist" aria-label="Инструменты AI-помощника">
      <button
        type="button"
        class="cv-ai-tab"
        :class="{ 'cv-ai-tab--active': activeTab === 'chat' }"
        role="tab"
        :aria-selected="activeTab === 'chat'"
        @click="activeTab = 'chat'"
      >
        <span>✦</span> AI-консультант
      </button>
      <button
        type="button"
        class="cv-ai-tab"
        :class="{ 'cv-ai-tab--active': activeTab === 'fee' }"
        role="tab"
        :aria-selected="activeTab === 'fee'"
        @click="activeTab = 'fee'"
      >
        <span>▤</span> Калькулятор утильсбора
      </button>
    </div>

    <section v-if="activeTab === 'chat'" class="cv-ai-workspace">
      <main class="cv-ai-chat-card">
        <div class="cv-ai-chat-card__top">
          <div class="cv-ai-identity">
            <div class="cv-ai-avatar">CV<span>✦</span></div>
            <div>
              <strong>CarVibe AI</strong>
              <small>Автомобильный консультант</small>
            </div>
          </div>
          <div class="cv-ai-chat-card__tools">
            <span class="cv-ai-secure-label">Запросы отправляются AI-провайдеру</span>
            <button type="button" class="cv-ai-clear" :disabled="!messages.length || isSending" @click="clearChat">
              Очистить
            </button>
          </div>
        </div>

        <div class="cv-ai-topic-strip" aria-label="Тема диалога">
          <button
            v-for="topic in topics"
            :key="topic.id"
            type="button"
            class="cv-ai-topic-chip"
            :class="{ 'cv-ai-topic-chip--active': activeTopic === topic.id }"
            @click="selectTopic(topic.id)"
          >
            <span>{{ topic.icon }}</span>{{ topic.label }}
          </button>
        </div>

        <div ref="messagesContainer" class="cv-ai-messages" aria-live="polite">
          <div v-if="!messages.length" class="cv-ai-welcome">
            <div class="cv-ai-welcome__symbol">✦</div>
            <h2>Чем помочь с автомобилем?</h2>
            <p>{{ activeTopicInfo.description }}. Задайте вопрос обычным языком — помощник уточнит детали, если их будет недостаточно.</p>
            <div class="cv-ai-examples">
              <button v-for="example in examples" :key="example" type="button" @click="addExample(example)">
                <span>↗</span>{{ example }}
              </button>
            </div>
          </div>

          <div
            v-for="(message, index) in messages"
            :key="`${message.role}-${index}`"
            class="cv-ai-message"
            :class="message.role === 'user' ? 'cv-ai-message--user' : 'cv-ai-message--assistant'"
          >
            <div v-if="message.role === 'assistant'" class="cv-ai-message__avatar">✦</div>
            <div class="cv-ai-message__body">
              <div class="cv-ai-message__name">{{ message.role === 'user' ? 'Вы' : 'CarVibe AI' }}</div>
              <div class="cv-ai-message__bubble">{{ message.content }}</div>
            </div>
            <div v-if="message.role === 'user'" class="cv-ai-message__user-avatar">Вы</div>
          </div>

          <div v-if="isSending" class="cv-ai-message cv-ai-message--assistant">
            <div class="cv-ai-message__avatar">✦</div>
            <div class="cv-ai-message__body">
              <div class="cv-ai-message__name">CarVibe AI</div>
              <div class="cv-ai-typing"><i></i><i></i><i></i><span>Анализирую запрос</span></div>
            </div>
          </div>
        </div>

        <div v-if="chatError" class="cv-ai-error" role="alert">
          <span>!</span>{{ chatError }}
        </div>

        <form class="cv-ai-composer" @submit.prevent="sendMessage">
          <textarea
            ref="draftInput"
            v-model="draft"
            rows="1"
            maxlength="2500"
            placeholder="Напишите свой вопрос об автомобиле..."
            aria-label="Сообщение AI-помощнику"
            :disabled="isSending"
            @keydown="handleComposerKeydown"
          ></textarea>
          <div class="cv-ai-composer__bottom">
            <span>Enter — отправить · Shift + Enter — новая строка</span>
            <button type="submit" :disabled="!draft.trim() || isSending" aria-label="Отправить сообщение">
              <span v-if="isSending" class="cv-ai-spinner"></span>
              <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="m22 2-7 20-4-9-9-4Z" />
                <path d="M22 2 11 13" />
              </svg>
              Отправить
            </button>
          </div>
        </form>
        <p class="cv-ai-disclaimer">Текст запроса передаётся внешнему AI-провайдеру. Не отправляйте персональные данные, контакты или VIN. Ответы носят информационный характер; важные технические и юридические решения проверяйте по официальным источникам и у специалистов.</p>
      </main>

      <aside class="cv-ai-sidebar">
        <div class="cv-ai-side-card cv-ai-side-card--highlight">
          <div class="cv-ai-side-card__icon">✦</div>
          <span class="cv-ai-side-card__label">ВАШ ПОМОЩНИК</span>
          <h3>Больше ясности в каждом решении</h3>
          <p>Сравнивайте варианты, уточняйте слабые места моделей и готовьтесь к покупке вместе с AI.</p>
          <div class="cv-ai-side-card__line"></div>
          <div class="cv-ai-side-stat"><span>4 направления</span><strong>один диалог</strong></div>
        </div>

        <div class="cv-ai-side-card">
          <div class="cv-ai-side-card__heading"><span>▤</span><h3>Полезные инструменты</h3></div>
          <button type="button" class="cv-ai-tool-link" @click="activeTab = 'fee'">
            <span class="cv-ai-tool-link__icon">₽</span>
            <span><strong>Расчёт утильсбора</strong><small>Коэффициенты и сумма по параметрам авто</small></span>
            <b>→</b>
          </button>
          <RouterLink to="/announcements" class="cv-ai-tool-link">
            <span class="cv-ai-tool-link__icon">⌕</span>
            <span><strong>Каталог автомобилей</strong><small>Посмотрите все доступные объявления</small></span>
            <b>→</b>
          </RouterLink>
        </div>

        <div class="cv-ai-side-note">
          <span>i</span>
          <p>В режиме подбора AI получает список последних публичных объявлений CarVibe и может рекомендовать конкретные варианты из каталога.</p>
        </div>
      </aside>
    </section>

    <section v-else class="cv-ai-fee-layout">
      <div class="cv-ai-fee-controls">
        <div class="cv-ai-fee-card">
          <div class="cv-ai-fee-card__eyebrow">CALCULATOR / 2026</div>
          <h2>Расчёт утилизационного сбора</h2>
          <p class="cv-ai-fee-card__intro">Укажите характеристики автомобиля и условия ввоза. Сумма рассчитывается на backend по коэффициентам 2026 года, без генерации цифр языковой моделью.</p>

          <form class="cv-ai-fee-form" @submit.prevent="calculateFee">
            <label class="cv-ai-field">
              <span>Объём двигателя, см³</span>
              <input v-model.number="feeForm.engineVolumeCc" type="number" min="500" max="10000" step="1" required />
              <small>Например: 1998 для двигателя 2.0</small>
            </label>

            <label class="cv-ai-field">
              <span>Мощность, л.с.</span>
              <input v-model.number="feeForm.powerHp" type="number" min="1" max="1000" step="1" required />
              <small>Указывайте мощность двигателя из документов на автомобиль</small>
            </label>

            <label class="cv-ai-field">
              <span>Возраст автомобиля</span>
              <select v-model="feeForm.vehicleOlderThanThreeYears">
                <option :value="false">Не более 3 лет с даты выпуска</option>
                <option :value="true">Более 3 лет с даты выпуска</option>
              </select>
            </label>

            <label class="cv-ai-check">
              <input v-model="feeForm.personalUse" type="checkbox" />
              <span class="cv-ai-check__box"></span>
              <span><strong>Ввоз для личного пользования</strong><small>Отметьте только после проверки всех законодательных условий. Если не уверены, оставьте выключенным — применится стандартный коэффициент</small></span>
            </label>

            <div class="cv-ai-fee-actions">
              <button type="submit" class="cv-ai-calculate" :disabled="feeLoading">
                <span v-if="feeLoading" class="cv-ai-spinner"></span>
                {{ feeLoading ? 'Рассчитываем...' : 'Рассчитать сбор' }}
                <span v-if="!feeLoading">→</span>
              </button>
              <span>Базовая ставка: 20 000 ₽</span>
            </div>
          </form>

          <div v-if="feeError" class="cv-ai-error cv-ai-fee-error" role="alert"><span>!</span>{{ feeError }}</div>
        </div>
        <CurrencyConverter :fee-amount="feeResult?.amountRubles" />
      </div>

      <aside class="cv-ai-fee-result-column">
        <div v-if="feeResult" class="cv-ai-fee-result">
          <div class="cv-ai-fee-result__top"><span>РАСЧЁТ ГОТОВ</span><b>✓</b></div>
          <small>Предварительная сумма утильсбора</small>
          <strong class="cv-ai-fee-result__amount">{{ formatRoubles(feeResult.amountRubles) }}</strong>
          <div class="cv-ai-fee-result__rows">
            <div><span>Коэффициент</span><b>{{ feeResult.coefficient }}</b></div>
            <div><span>Базовая ставка</span><b>{{ formatRoubles(feeResult.baseRateRubles) }}</b></div>
            <div><span>Объём двигателя</span><b>{{ feeResult.vehicleCategory }}</b></div>
            <div><span>Мощность</span><b>{{ feeResult.powerCategory }}</b></div>
            <div><span>Год ставок</span><b>{{ feeResult.calculationYear }}</b></div>
            <div><span>Льготный коэффициент</span><b>{{ feeResult.preferentialRateApplied ? 'Применён' : 'Не применён' }}</b></div>
          </div>
          <p class="cv-ai-fee-result__note">{{ feeResult.note }}</p>
        </div>

        <div v-else class="cv-ai-fee-placeholder">
          <div class="cv-ai-fee-placeholder__icon">₽</div>
          <h3>Здесь появится расчёт</h3>
          <p>Заполните параметры автомобиля слева и нажмите «Рассчитать сбор».</p>
          <div class="cv-ai-fee-placeholder__formula">20 000 ₽ × коэффициент = сумма сбора</div>
        </div>

        <div class="cv-ai-legal-note">
          <strong>Важно перед использованием</strong>
          <p>Это предварительный калькулятор для легковых автомобилей с классическим ДВС. Электромобили и гибриды пока не поддерживаются. Калькулятор не проверяет документы, регистрацию, частоту ввоза и все юридические условия льготы. Возраст определяется от даты выпуска. Для особых случаев ввоза и официальной оплаты требуется отдельная проверка.</p>
          <a href="https://www.nalog.gov.ru/rn77/taxation/util_sbor/" target="_blank" rel="noopener noreferrer">Информация ФНС об утильсборе ↗</a>
        </div>
      </aside>
    </section>
  </div>
</template>

<style scoped>
.cv-ai-page {
  --ai-bronze: #c9a961;
  --ai-bronze-light: #e8d5a0;
  --ai-text: rgba(245, 240, 230, .92);
  --ai-muted: rgba(220, 210, 195, .56);
  --ai-border: rgba(201, 169, 97, .16);
  --ai-surface: rgba(18, 18, 21, .88);
  color: var(--ai-text);
  max-width: 1380px;
  margin: 0 auto;
  padding: 4px 0 24px;
}

.cv-ai-heading { margin: 0 0 24px; }
.cv-ai-eyebrow, .cv-ai-fee-card__eyebrow { color: var(--ai-bronze); font-size: 10px; font-weight: 800; letter-spacing: 2.1px; margin-bottom: 10px; }
.cv-ai-eyebrow__spark { color: var(--ai-bronze-light); margin-right: 5px; font-size: 14px; }
.cv-ai-heading__row { display: flex; align-items: flex-end; justify-content: space-between; gap: 20px; }
.cv-ai-heading h1 { font-size: clamp(30px, 4vw, 42px); letter-spacing: -1.5px; }
.cv-ai-heading p { color: var(--ai-muted); font-size: 14px; margin-top: 9px; }
.cv-ai-heading__status { display: inline-flex; align-items: center; gap: 9px; padding: 9px 13px; border: 1px solid rgba(122, 154, 106, .25); border-radius: 99px; background: rgba(122, 154, 106, .08); color: #b8cea8; font-size: 11px; white-space: nowrap; }
.cv-ai-heading__status span { width: 7px; height: 7px; border-radius: 50%; background: #8eaf78; box-shadow: 0 0 12px rgba(142, 175, 120, .7); }

.cv-ai-tabs { display: flex; gap: 8px; border-bottom: 1px solid var(--ai-border); margin-bottom: 18px; }
.cv-ai-tab { display: inline-flex; align-items: center; gap: 9px; padding: 12px 16px; color: var(--ai-muted); font: inherit; font-size: 13px; font-weight: 650; background: transparent; border: 0; border-bottom: 2px solid transparent; cursor: pointer; margin-bottom: -1px; transition: color .2s ease, border-color .2s ease; }
.cv-ai-tab span { color: var(--ai-bronze); font-size: 17px; }
.cv-ai-tab:hover, .cv-ai-tab--active { color: var(--ai-bronze-light); }
.cv-ai-tab--active { border-bottom-color: var(--ai-bronze); }

.cv-ai-workspace { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: 18px; align-items: start; }
.cv-ai-chat-card, .cv-ai-side-card, .cv-ai-fee-card, .cv-ai-fee-result, .cv-ai-fee-placeholder, .cv-ai-legal-note { background: linear-gradient(155deg, rgba(23, 23, 27, .96), rgba(13, 13, 16, .96)); border: 1px solid var(--ai-border); border-radius: 18px; box-shadow: 0 18px 45px rgba(0, 0, 0, .18); }
.cv-ai-chat-card { min-width: 0; overflow: hidden; }
.cv-ai-chat-card__top { display: flex; justify-content: space-between; align-items: center; gap: 14px; padding: 18px 20px; border-bottom: 1px solid rgba(255,255,255,.055); }
.cv-ai-identity { display: flex; align-items: center; gap: 12px; }
.cv-ai-avatar { position: relative; display: grid; place-items: center; width: 42px; height: 42px; border-radius: 14px; color: #17120b; background: linear-gradient(140deg, #f3e3b7, #b88d4d); font-size: 12px; font-weight: 900; box-shadow: 0 7px 20px rgba(201,169,97,.18); }
.cv-ai-avatar span { position: absolute; top: 4px; right: 5px; font-size: 9px; }
.cv-ai-identity strong { display: block; color: var(--ai-text); font-size: 14px; }
.cv-ai-identity small { display: block; color: var(--ai-muted); font-size: 11px; margin-top: 3px; }
.cv-ai-chat-card__tools { display: flex; align-items: center; gap: 15px; }
.cv-ai-secure-label { font-size: 10px; color: var(--ai-muted); }
.cv-ai-clear { background: none; color: #bba477; border: 0; font-size: 11px; cursor: pointer; }
.cv-ai-clear:disabled { opacity: .35; cursor: not-allowed; }
.cv-ai-clear:not(:disabled):hover { color: #f2dfad; }

.cv-ai-topic-strip { display: flex; flex-wrap: wrap; gap: 7px; padding: 13px 18px; border-bottom: 1px solid rgba(255,255,255,.05); }
.cv-ai-topic-chip { display: inline-flex; align-items: center; gap: 7px; padding: 7px 10px; border-radius: 9px; background: rgba(255,255,255,.025); border: 1px solid rgba(255,255,255,.06); color: var(--ai-muted); font: inherit; font-size: 11px; cursor: pointer; transition: all .2s ease; }
.cv-ai-topic-chip span { color: var(--ai-bronze); font-size: 13px; }
.cv-ai-topic-chip:hover { border-color: rgba(201,169,97,.3); color: var(--ai-text); }
.cv-ai-topic-chip--active { color: #f1dda9; background: rgba(201,169,97,.1); border-color: rgba(201,169,97,.34); }

.cv-ai-messages { display: flex; flex-direction: column; gap: 18px; min-height: 370px; max-height: 530px; overflow-y: auto; padding: 24px 22px; scroll-behavior: smooth; }
.cv-ai-welcome { max-width: 590px; margin: auto; text-align: center; padding: 8px 0 12px; }
.cv-ai-welcome__symbol { display: grid; place-items: center; width: 58px; height: 58px; margin: 0 auto 16px; border-radius: 19px; border: 1px solid rgba(201,169,97,.28); color: var(--ai-bronze-light); background: radial-gradient(circle at 50% 0, rgba(201,169,97,.22), rgba(201,169,97,.04)); font-size: 28px; box-shadow: 0 0 34px rgba(201,169,97,.08); }
.cv-ai-welcome h2 { color: var(--ai-text); font-size: 21px; letter-spacing: -.4px; }
.cv-ai-welcome p { max-width: 500px; margin: 9px auto 20px; color: var(--ai-muted); font-size: 12px; line-height: 1.65; }
.cv-ai-examples { display: grid; grid-template-columns: repeat(2, minmax(0,1fr)); gap: 8px; text-align: left; }
.cv-ai-examples button { display: flex; align-items: flex-start; gap: 8px; min-height: 58px; padding: 11px 12px; border-radius: 11px; border: 1px solid rgba(201,169,97,.14); background: rgba(255,255,255,.025); color: rgba(245,240,230,.76); font: inherit; font-size: 11px; line-height: 1.45; text-align: left; cursor: pointer; transition: all .2s ease; }
.cv-ai-examples button span { color: var(--ai-bronze); font-size: 15px; line-height: 1; }
.cv-ai-examples button:hover { border-color: rgba(201,169,97,.38); background: rgba(201,169,97,.07); color: #f5e6bc; transform: translateY(-1px); }

.cv-ai-message { display: flex; align-items: flex-start; gap: 10px; max-width: 94%; }
.cv-ai-message--user { align-self: flex-end; justify-content: flex-end; }
.cv-ai-message__avatar, .cv-ai-message__user-avatar { display: grid; place-items: center; flex: 0 0 30px; width: 30px; height: 30px; border-radius: 10px; font-size: 11px; font-weight: 800; }
.cv-ai-message__avatar { color: #21190d; background: linear-gradient(140deg, #e9d39b, #ad854a); }
.cv-ai-message__user-avatar { color: #e6d7b6; border: 1px solid rgba(201,169,97,.2); background: rgba(201,169,97,.08); }
.cv-ai-message__body { min-width: 0; max-width: 100%; }
.cv-ai-message__name { margin: 0 0 5px 3px; color: var(--ai-muted); font-size: 10px; }
.cv-ai-message__bubble { padding: 12px 14px; border-radius: 3px 13px 13px 13px; background: rgba(255,255,255,.045); border: 1px solid rgba(255,255,255,.06); color: rgba(245,240,230,.88); font-size: 12px; line-height: 1.7; white-space: pre-wrap; overflow-wrap: anywhere; }
.cv-ai-message--user .cv-ai-message__name { text-align: right; margin-right: 3px; }
.cv-ai-message--user .cv-ai-message__bubble { border-radius: 13px 3px 13px 13px; border-color: rgba(201,169,97,.2); background: rgba(201,169,97,.09); }
.cv-ai-typing { display: flex; align-items: center; gap: 5px; padding: 12px 14px; color: var(--ai-muted); border: 1px solid rgba(255,255,255,.06); background: rgba(255,255,255,.035); border-radius: 3px 13px 13px 13px; font-size: 11px; }
.cv-ai-typing i { display: block; width: 5px; height: 5px; border-radius: 50%; background: var(--ai-bronze); animation: cvAiBounce .9s infinite ease-in-out; }
.cv-ai-typing i:nth-child(2) { animation-delay: .12s; }
.cv-ai-typing i:nth-child(3) { animation-delay: .24s; margin-right: 5px; }
@keyframes cvAiBounce { 0%, 80%, 100% { transform: translateY(0); opacity: .45; } 40% { transform: translateY(-4px); opacity: 1; } }

.cv-ai-composer { margin: 0 18px 10px; padding: 11px 12px 9px; border-radius: 13px; background: rgba(7,7,9,.68); border: 1px solid rgba(201,169,97,.2); transition: border-color .2s ease, box-shadow .2s ease; }
.cv-ai-composer:focus-within { border-color: rgba(201,169,97,.55); box-shadow: 0 0 0 3px rgba(201,169,97,.07); }
.cv-ai-composer textarea { display: block; width: 100%; min-height: 42px; max-height: 120px; resize: vertical; border: 0; outline: 0; background: transparent; color: var(--ai-text); font: inherit; font-size: 13px; line-height: 1.55; padding: 3px 2px 8px; }
.cv-ai-composer textarea::placeholder { color: rgba(220,210,195,.35); }
.cv-ai-composer textarea:disabled { opacity: .55; }
.cv-ai-composer__bottom { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding-top: 8px; border-top: 1px solid rgba(255,255,255,.05); }
.cv-ai-composer__bottom > span { color: rgba(220,210,195,.35); font-size: 9px; }
.cv-ai-composer__bottom button { display: inline-flex; justify-content: center; align-items: center; gap: 8px; min-height: 35px; padding: 0 14px; border: 0; border-radius: 9px; background: linear-gradient(135deg, #e8d5a0, #b89150); color: #20180c; font: inherit; font-size: 11px; font-weight: 800; cursor: pointer; transition: transform .2s ease, filter .2s ease; }
.cv-ai-composer__bottom button:not(:disabled):hover { transform: translateY(-1px); filter: brightness(1.07); }
.cv-ai-composer__bottom button:disabled { opacity: .4; cursor: not-allowed; }
.cv-ai-spinner { display: inline-block; width: 13px; height: 13px; border: 2px solid rgba(255,255,255,.28); border-top-color: currentColor; border-radius: 50%; animation: cvAiSpin .7s linear infinite; }
@keyframes cvAiSpin { to { transform: rotate(360deg); } }
.cv-ai-disclaimer { padding: 0 22px 14px; color: rgba(220,210,195,.32); font-size: 9px; line-height: 1.5; }
.cv-ai-error { display: flex; align-items: flex-start; gap: 9px; margin: 0 18px 10px; padding: 10px 12px; border-radius: 9px; border: 1px solid rgba(184,119,85,.25); background: rgba(184,119,85,.08); color: #e8a88a; font-size: 11px; line-height: 1.5; }
.cv-ai-error span { display: grid; place-items: center; flex: 0 0 17px; height: 17px; border-radius: 50%; background: rgba(184,119,85,.16); font-size: 10px; font-weight: 800; }

.cv-ai-sidebar { display: flex; flex-direction: column; gap: 14px; }
.cv-ai-side-card { padding: 18px; }
.cv-ai-side-card--highlight { position: relative; overflow: hidden; background: radial-gradient(ellipse at 85% 0, rgba(201,169,97,.16), transparent 55%), linear-gradient(150deg, rgba(26,24,20,.98), rgba(14,14,16,.98)); }
.cv-ai-side-card__icon { display: grid; place-items: center; width: 35px; height: 35px; margin-bottom: 17px; border: 1px solid rgba(201,169,97,.28); border-radius: 12px; background: rgba(201,169,97,.09); color: var(--ai-bronze-light); font-size: 18px; }
.cv-ai-side-card__label { color: var(--ai-bronze); font-size: 9px; font-weight: 800; letter-spacing: 1.8px; }
.cv-ai-side-card h3 { margin-top: 8px; color: var(--ai-text); font-size: 17px; line-height: 1.32; letter-spacing: -.3px; }
.cv-ai-side-card p { margin-top: 9px; color: var(--ai-muted); font-size: 11px; line-height: 1.65; }
.cv-ai-side-card__line { height: 1px; margin: 17px 0 12px; background: linear-gradient(90deg, rgba(201,169,97,.45), transparent); }
.cv-ai-side-stat { display: flex; justify-content: space-between; color: var(--ai-muted); font-size: 10px; }
.cv-ai-side-stat strong { color: #d9c18c; font-weight: 650; }
.cv-ai-side-card__heading { display: flex; align-items: center; gap: 9px; margin-bottom: 10px; }
.cv-ai-side-card__heading span { color: var(--ai-bronze); font-size: 17px; }
.cv-ai-side-card__heading h3 { margin: 0; font-size: 13px; }
.cv-ai-tool-link { display: flex; align-items: center; gap: 10px; width: 100%; padding: 12px 0; text-decoration: none; background: transparent; border: 0; border-top: 1px solid rgba(255,255,255,.055); text-align: left; cursor: pointer; }
.cv-ai-tool-link__icon { display: grid; place-items: center; flex: 0 0 32px; height: 32px; border-radius: 10px; color: var(--ai-bronze-light); background: rgba(201,169,97,.1); font-size: 16px; }
.cv-ai-tool-link > span:nth-child(2) { min-width: 0; flex: 1; }
.cv-ai-tool-link strong, .cv-ai-tool-link small { display: block; }
.cv-ai-tool-link strong { color: var(--ai-text); font-size: 10px; font-weight: 700; }
.cv-ai-tool-link small { margin-top: 3px; color: var(--ai-muted); font-size: 9px; line-height: 1.4; }
.cv-ai-tool-link b { color: var(--ai-bronze); font-size: 14px; font-weight: 500; transition: transform .2s ease; }
.cv-ai-tool-link:hover b { transform: translateX(3px); }
.cv-ai-tool-link:hover strong { color: var(--ai-bronze-light); }
.cv-ai-side-note { display: flex; align-items: flex-start; gap: 10px; padding: 13px; border: 1px solid rgba(201,169,97,.1); border-radius: 12px; background: rgba(201,169,97,.035); }
.cv-ai-side-note > span { display: grid; place-items: center; flex: 0 0 17px; height: 17px; border-radius: 50%; border: 1px solid rgba(201,169,97,.35); color: var(--ai-bronze); font-size: 10px; }
.cv-ai-side-note p { margin: 0; color: var(--ai-muted); font-size: 10px; line-height: 1.55; }

.cv-ai-fee-layout { display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 18px; align-items: start; }
.cv-ai-fee-controls { display: grid; min-width: 0; gap: 18px; }
.cv-ai-fee-card { padding: clamp(20px, 3vw, 32px); }
.cv-ai-fee-card h2 { font-size: 25px; letter-spacing: -.8px; }
.cv-ai-fee-card__intro { max-width: 700px; margin-top: 9px; color: var(--ai-muted); font-size: 12px; line-height: 1.65; }
.cv-ai-fee-form { display: grid; grid-template-columns: repeat(2, minmax(0,1fr)); gap: 18px; margin-top: 28px; }
.cv-ai-field { display: flex; flex-direction: column; gap: 8px; }
.cv-ai-field > span { color: rgba(245,240,230,.78); font-size: 11px; font-weight: 650; }
.cv-ai-field input, .cv-ai-field select { width: 100%; height: 44px; padding: 0 12px; border: 1px solid rgba(201,169,97,.17); border-radius: 9px; outline: 0; background: rgba(7,7,9,.62); color: var(--ai-text); font: inherit; font-size: 13px; color-scheme: dark; }
.cv-ai-field input:focus, .cv-ai-field select:focus { border-color: rgba(201,169,97,.55); box-shadow: 0 0 0 3px rgba(201,169,97,.07); }
.cv-ai-field small { color: rgba(220,210,195,.36); font-size: 9px; }
.cv-ai-check { grid-column: 1/-1; position: relative; display: flex; align-items: flex-start; gap: 11px; padding: 15px; border: 1px solid rgba(201,169,97,.17); border-radius: 11px; background: rgba(201,169,97,.045); cursor: pointer; }
.cv-ai-check input { position: absolute; opacity: 0; pointer-events: none; }
.cv-ai-check__box { position: relative; flex: 0 0 18px; width: 18px; height: 18px; margin-top: 1px; border: 1px solid rgba(201,169,97,.42); border-radius: 5px; background: rgba(0,0,0,.25); }
.cv-ai-check input:checked + .cv-ai-check__box { background: linear-gradient(135deg, #e8d5a0, #b89150); border-color: transparent; }
.cv-ai-check input:checked + .cv-ai-check__box::after { content: ''; position: absolute; left: 5px; top: 2px; width: 5px; height: 9px; border: solid #20180c; border-width: 0 2px 2px 0; transform: rotate(45deg); }
.cv-ai-check strong, .cv-ai-check small { display: block; }
.cv-ai-check strong { color: var(--ai-text); font-size: 11px; }
.cv-ai-check small { margin-top: 5px; max-width: 590px; color: var(--ai-muted); font-size: 10px; line-height: 1.5; }
.cv-ai-fee-actions { grid-column: 1/-1; display: flex; align-items: center; gap: 15px; flex-wrap: wrap; margin-top: 3px; }
.cv-ai-calculate { display: inline-flex; align-items: center; justify-content: center; gap: 12px; min-height: 45px; padding: 0 19px; border: 0; border-radius: 10px; background: linear-gradient(135deg, #e8d5a0, #b89150); color: #20180c; font: inherit; font-size: 12px; font-weight: 800; cursor: pointer; }
.cv-ai-calculate:disabled { opacity: .55; cursor: wait; }
.cv-ai-fee-actions > span { color: var(--ai-muted); font-size: 10px; }
.cv-ai-fee-error { margin: 0; }
.cv-ai-fee-result-column { display: flex; flex-direction: column; gap: 14px; }
.cv-ai-fee-result { padding: 20px; border-color: rgba(201,169,97,.32); background: radial-gradient(ellipse at 80% 0, rgba(201,169,97,.16), transparent 56%), linear-gradient(150deg, rgba(24,23,20,.98), rgba(13,13,16,.98)); }
.cv-ai-fee-result__top { display: flex; justify-content: space-between; align-items: center; color: #b8cea8; font-size: 9px; letter-spacing: 1.4px; font-weight: 800; }
.cv-ai-fee-result__top b { display: grid; place-items: center; width: 22px; height: 22px; border-radius: 50%; background: rgba(122,154,106,.14); font-size: 12px; }
.cv-ai-fee-result > small { display: block; margin-top: 20px; color: var(--ai-muted); font-size: 10px; }
.cv-ai-fee-result__amount { display: block; margin-top: 4px; color: var(--ai-bronze-light); font-size: clamp(28px, 4vw, 36px); letter-spacing: -1px; font-weight: 800; }
.cv-ai-fee-result__rows { margin-top: 18px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,.07); }
.cv-ai-fee-result__rows div { display: flex; justify-content: space-between; gap: 12px; padding: 7px 0; font-size: 10px; }
.cv-ai-fee-result__rows span { color: var(--ai-muted); }
.cv-ai-fee-result__rows b { color: var(--ai-text); text-align: right; font-weight: 650; }
.cv-ai-fee-result__note { margin-top: 14px; padding-top: 12px; border-top: 1px solid rgba(255,255,255,.07); color: var(--ai-muted); font-size: 9px; line-height: 1.55; }
.cv-ai-fee-placeholder { min-height: 290px; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 25px; text-align: center; }
.cv-ai-fee-placeholder__icon { display: grid; place-items: center; width: 54px; height: 54px; border: 1px solid rgba(201,169,97,.25); border-radius: 17px; background: rgba(201,169,97,.07); color: var(--ai-bronze-light); font-size: 26px; }
.cv-ai-fee-placeholder h3 { margin-top: 17px; font-size: 16px; }
.cv-ai-fee-placeholder p { margin-top: 7px; max-width: 230px; color: var(--ai-muted); font-size: 11px; line-height: 1.6; }
.cv-ai-fee-placeholder__formula { margin-top: 20px; padding: 9px 12px; border-radius: 8px; background: rgba(201,169,97,.06); color: #c7ad78; font-size: 10px; }
.cv-ai-legal-note { padding: 17px; }
.cv-ai-legal-note strong { color: #dfc48d; font-size: 11px; }
.cv-ai-legal-note p { margin-top: 7px; color: var(--ai-muted); font-size: 10px; line-height: 1.6; }
.cv-ai-legal-note a { display: inline-block; margin-top: 10px; color: var(--ai-bronze-light); font-size: 10px; text-decoration: none; }
.cv-ai-legal-note a:hover { text-decoration: underline; }

@media (max-width: 1080px) {
  .cv-ai-workspace { grid-template-columns: minmax(0,1fr) 260px; }
  .cv-ai-fee-layout { grid-template-columns: minmax(0,1fr) 320px; }
}
@media (max-width: 860px) {
  .cv-ai-workspace, .cv-ai-fee-layout { grid-template-columns: 1fr; }
  .cv-ai-sidebar { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); }
  .cv-ai-side-note { grid-column: 1/-1; }
  .cv-ai-fee-result-column { display: grid; grid-template-columns: 1fr 1fr; align-items: stretch; }
  .cv-ai-fee-placeholder { min-height: 240px; }
}
@media (max-width: 600px) {
  .cv-ai-heading__row { align-items: flex-start; flex-direction: column; gap: 12px; }
  .cv-ai-heading p { max-width: 100%; font-size: 12px; }
  .cv-ai-tabs { overflow-x: auto; }
  .cv-ai-tab { white-space: nowrap; padding: 11px 12px; font-size: 11px; }
  .cv-ai-chat-card__top { padding: 14px; }
  .cv-ai-secure-label { display: none; }
  .cv-ai-topic-strip { flex-wrap: nowrap; overflow-x: auto; padding: 11px 12px; }
  .cv-ai-topic-chip { flex: 0 0 auto; }
  .cv-ai-messages { min-height: 330px; max-height: 480px; padding: 18px 13px; }
  .cv-ai-examples { grid-template-columns: 1fr; }
  .cv-ai-message { max-width: 100%; }
  .cv-ai-composer { margin: 0 10px 9px; }
  .cv-ai-composer__bottom > span { max-width: 145px; line-height: 1.35; }
  .cv-ai-composer__bottom button { padding: 0 10px; }
  .cv-ai-disclaimer { padding: 0 13px 13px; }
  .cv-ai-sidebar { grid-template-columns: 1fr; }
  .cv-ai-side-note { grid-column: auto; }
  .cv-ai-fee-form { grid-template-columns: 1fr; gap: 14px; margin-top: 22px; }
  .cv-ai-check, .cv-ai-fee-actions { grid-column: auto; }
  .cv-ai-fee-result-column { grid-template-columns: 1fr; }
  .cv-ai-fee-card h2 { font-size: 21px; }
}
</style>
