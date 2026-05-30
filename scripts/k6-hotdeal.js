import http from 'k6/http'
import { check, sleep } from 'k6'
import exec from 'k6/execution'

const API = __ENV.API_BASE_URL || 'http://localhost:8080'
const USERS = Number(__ENV.USERS || 1000)
const STOCK = Number(__ENV.STOCK || 100)
const RATE = Number(__ENV.RATE || 300)

export const options = {
  scenarios: {
    hotdeal_open: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: __ENV.DURATION || '1m',
      preAllocatedVUs: Number(__ENV.VUS || 300),
      maxVUs: Number(__ENV.MAX_VUS || 1200),
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.75'],
    http_req_duration: ['p(95)<800'],
  },
}

const headers = { 'Content-Type': 'application/json' }

function post(path, body) {
  return http.post(`${API}${path}`, JSON.stringify(body), { headers })
}

export function setup() {
  const suffix = `${Date.now()}`
  const product = post('/api/admin/products', {
    name: `k6-hotdeal-${suffix}`,
    description: 'load-test product',
    price: 1290000,
  }).json()

  const deal = post('/api/admin/deals', {
    productId: product.id,
    dealPrice: 990000,
    totalStock: STOCK,
    startsAt: new Date(Date.now() - 1000).toISOString(),
    endsAt: new Date(Date.now() + 10 * 60 * 1000).toISOString(),
  }).json()

  http.post(`${API}/api/admin/deals/${deal.id}/open`)

  const users = []
  for (let i = 0; i < USERS; i += 1) {
    const user = post('/api/users', {
      email: `load-${suffix}-${i}@hotdeal.test`,
      name: `load-user-${i}`,
    }).json()
    users.push(user)
  }

  return { dealId: deal.id, users }
}

export default function (data) {
  const index = exec.scenario.iterationInTest % data.users.length
  const user = data.users[index]
  const response = post(`/api/deals/${data.dealId}/orders`, {
    userId: user.id,
    quantity: 1,
    idempotencyKey: `${user.id}-${exec.scenario.iterationInTest}`,
  })

  check(response, {
    'accepted or controlled rejection': (res) => [202, 409, 429].includes(res.status),
  })

  sleep(Math.random() * 0.2)
}
