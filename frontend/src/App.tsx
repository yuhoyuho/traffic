import { useEffect, useMemo, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import {
  Activity,
  Ban,
  CheckCircle2,
  CreditCard,
  Database,
  Gauge,
  PackagePlus,
  Play,
  Plus,
  RefreshCcw,
  ShoppingCart,
  UserPlus,
  Zap,
} from 'lucide-react'
import './App.css'

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'
const INITIAL_TIME = Date.now()

type Product = {
  id: number
  name: string
  description: string
  price: string
  status: string
}

type Deal = {
  id: number
  product: Product
  dealPrice: string
  totalStock: number
  soldCount: number
  remainingStock: number | null
  startsAt: string
  endsAt: string
  status: string
}

type User = {
  id: number
  email: string
  name: string
}

type Order = {
  orderId: number
  userId: number
  dealId: number
  quantity: number
  amount: string
  orderStatus: string
  reservedUntil: string
  createdAt: string
  updatedAt: string
}

type OrderSummary = {
  orderId: number
  dealId: number
  productName: string
  quantity: number
  amount: string
  status: string
  reservedUntil: string
  createdAt: string
}

type DealMetrics = {
  dealId: number
  requestCount: number
  totalOrders: number
  pendingOrders: number
  paidOrders: number
  failedOrders: number
  canceledOrders: number
  expiredOrders: number
  remainingStock: number | null
  soldCount: number
  totalStock: number
}

type EventLog = {
  id: number
  eventId: string
  topic: string
  consumerGroup: string
  status: string
  errorMessage: string | null
  processedAt: string
}

type ApiOptions = RequestInit & { json?: unknown }

async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers ?? {}),
    },
    body: options.json === undefined ? options.body : JSON.stringify(options.json),
  })

  if (!response.ok) {
    let message = `HTTP ${response.status}`
    try {
      const error = await response.json()
      message = error.message ?? message
    } catch {
      message = response.statusText || message
    }
    throw new Error(message)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json()
}

function toLocalDateTime(date: Date) {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

function money(value: string | number) {
  return new Intl.NumberFormat('ko-KR', {
    style: 'currency',
    currency: 'KRW',
    maximumFractionDigits: 0,
  }).format(Number(value))
}

function time(value: string) {
  return new Intl.DateTimeFormat('ko-KR', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).format(new Date(value))
}

function App() {
  const [products, setProducts] = useState<Product[]>([])
  const [deals, setDeals] = useState<Deal[]>([])
  const [adminDeals, setAdminDeals] = useState<Deal[]>([])
  const [users, setUsers] = useState<User[]>([])
  const [orders, setOrders] = useState<OrderSummary[]>([])
  const [events, setEvents] = useState<EventLog[]>([])
  const [metrics, setMetrics] = useState<DealMetrics | null>(null)
  const [selectedDealId, setSelectedDealId] = useState<number | null>(null)
  const [lastOrder, setLastOrder] = useState<Order | null>(null)
  const [notice, setNotice] = useState('Ready')
  const [busy, setBusy] = useState(false)

  const [userForm, setUserForm] = useState({
    email: 'buyer@hotdeal.test',
    name: '테스트 구매자',
  })
  const [productForm, setProductForm] = useState({
    name: '스프린트 노트북',
    description: '핫딜 트래픽 테스트용 상품',
    price: '1290000',
  })
  const [dealForm, setDealForm] = useState({
    productId: '',
    dealPrice: '990000',
    totalStock: '100',
    startsAt: toLocalDateTime(new Date(INITIAL_TIME - 60_000)),
    endsAt: toLocalDateTime(new Date(INITIAL_TIME + 60 * 60_000)),
  })
  const [purchaseForm, setPurchaseForm] = useState({
    userId: '',
    quantity: '1',
    idempotencyKey: String(crypto.randomUUID()),
  })

  const visibleDeals = useMemo(() => {
    const byId = new Map<number, Deal>()
    adminDeals.forEach((deal) => byId.set(deal.id, deal))
    deals.forEach((deal) => byId.set(deal.id, deal))
    return Array.from(byId.values())
  }, [adminDeals, deals])

  const selectedDeal = useMemo(
    () => visibleDeals.find((deal) => deal.id === selectedDealId) ?? visibleDeals[0],
    [selectedDealId, visibleDeals],
  )

  async function run(label: string, action: () => Promise<void>) {
    setBusy(true)
    setNotice(label)
    try {
      await action()
      setNotice(`${label} 완료`)
    } catch (error) {
      setNotice(error instanceof Error ? error.message : '요청 실패')
    } finally {
      setBusy(false)
    }
  }

  async function refreshProducts() {
    const data = await api<Product[]>('/api/products')
    setProducts(data)
    if (!dealForm.productId && data.length > 0) {
      setDealForm((current) => ({ ...current, productId: String(data[0].id) }))
    }
  }

  async function refreshDeals() {
    const data = await api<Deal[]>('/api/deals')
    setDeals(data)
    if (!selectedDealId && data.length > 0) {
      setSelectedDealId(data[0].id)
    }
  }

  async function refreshMetrics(dealId = selectedDeal?.id) {
    if (!dealId) return
    setMetrics(await api<DealMetrics>(`/api/admin/deals/${dealId}/metrics`))
  }

  async function refreshEvents() {
    setEvents(await api<EventLog[]>('/api/admin/events'))
  }

  async function refreshOrders(userId = purchaseForm.userId) {
    if (!userId) return
    setOrders(await api<OrderSummary[]>(`/api/users/${userId}/orders`))
  }

  async function refreshAll() {
    await Promise.all([refreshProducts(), refreshDeals(), refreshEvents()])
    await refreshMetrics()
    await refreshOrders()
  }

  useEffect(() => {
    run('초기 데이터 로드', refreshAll)
  }, [])

  useEffect(() => {
    if (!selectedDeal?.id) return
    refreshMetrics(selectedDeal.id).catch(() => undefined)
  }, [selectedDeal?.id])

  useEffect(() => {
    const timer = window.setInterval(() => {
      refreshDeals().catch(() => undefined)
      refreshEvents().catch(() => undefined)
      refreshMetrics().catch(() => undefined)
      if (lastOrder) {
        api<Order>(`/api/orders/${lastOrder.orderId}`)
          .then(setLastOrder)
          .catch(() => undefined)
      }
    }, 5000)
    return () => window.clearInterval(timer)
  }, [lastOrder, selectedDeal?.id])

  function createUser(event: FormEvent) {
    event.preventDefault()
    run('사용자 생성', async () => {
      const user = await api<User>('/api/users', { method: 'POST', json: userForm })
      setUsers((current) => [user, ...current.filter((item) => item.id !== user.id)])
      setPurchaseForm((current) => ({ ...current, userId: String(user.id) }))
      await refreshOrders(String(user.id))
    })
  }

  function createProduct(event: FormEvent) {
    event.preventDefault()
    run('상품 생성', async () => {
      const product = await api<Product>('/api/admin/products', { method: 'POST', json: productForm })
      setProducts((current) => [product, ...current])
      setDealForm((current) => ({ ...current, productId: String(product.id) }))
    })
  }

  function createDeal(event: FormEvent) {
    event.preventDefault()
    run('핫딜 생성', async () => {
      const deal = await api<Deal>('/api/admin/deals', {
        method: 'POST',
        json: {
          productId: Number(dealForm.productId),
          dealPrice: Number(dealForm.dealPrice),
          totalStock: Number(dealForm.totalStock),
          startsAt: new Date(dealForm.startsAt).toISOString(),
          endsAt: new Date(dealForm.endsAt).toISOString(),
        },
      })
      setAdminDeals((current) => [deal, ...current])
      setSelectedDealId(deal.id)
    })
  }

  function openDeal(dealId: number) {
    run('핫딜 오픈', async () => {
      const deal = await api<Deal>(`/api/admin/deals/${dealId}/open`, { method: 'POST' })
      setAdminDeals((current) => [deal, ...current.filter((item) => item.id !== deal.id)])
      setSelectedDealId(deal.id)
      await refreshDeals()
      await refreshMetrics(deal.id)
    })
  }

  function purchase(event: FormEvent) {
    event.preventDefault()
    if (!selectedDeal) return
    run('구매 요청', async () => {
      const order = await api<Order>(`/api/deals/${selectedDeal.id}/orders`, {
        method: 'POST',
        json: {
          userId: Number(purchaseForm.userId),
          quantity: Number(purchaseForm.quantity),
          idempotencyKey: purchaseForm.idempotencyKey,
        },
      })
      setLastOrder(order)
      setPurchaseForm((current) => ({ ...current, idempotencyKey: String(crypto.randomUUID()) }))
      await Promise.all([refreshOrders(String(order.userId)), refreshMetrics(selectedDeal.id), refreshEvents()])
    })
  }

  function cancelOrder(orderId: number) {
    run('주문 취소', async () => {
      const order = await api<Order>(`/api/orders/${orderId}/cancel`, { method: 'POST' })
      setLastOrder(order)
      await Promise.all([refreshOrders(String(order.userId)), refreshMetrics(order.dealId), refreshEvents()])
    })
  }

  function simulatePayment(orderId: number, success: boolean) {
    run(success ? '결제 성공 처리' : '결제 실패 처리', async () => {
      await api(`/api/payments/${orderId}/simulate`, {
        method: 'POST',
        json: { success, failureReason: success ? null : 'MANUAL_FAILURE' },
      })
      const order = await api<Order>(`/api/orders/${orderId}`)
      setLastOrder(order)
      await Promise.all([refreshOrders(String(order.userId)), refreshMetrics(order.dealId), refreshEvents()])
    })
  }

  return (
    <main className="app">
      <header className="topbar">
        <div>
          <p className="eyebrow">Hot Deal Payment Pipeline</p>
          <h1>대용량 트래픽 결제 MVP</h1>
        </div>
        <div className="topbar-actions">
          <span className={busy ? 'status is-busy' : 'status'}>{notice}</span>
          <button className="icon-button" type="button" onClick={() => run('새로고침', refreshAll)} title="새로고침">
            <RefreshCcw size={18} />
          </button>
        </div>
      </header>

      <section className="metric-strip" aria-label="deal metrics">
        <Metric icon={<Gauge size={18} />} label="Requests" value={metrics?.requestCount ?? 0} />
        <Metric icon={<ShoppingCart size={18} />} label="Orders" value={metrics?.totalOrders ?? 0} />
        <Metric icon={<CheckCircle2 size={18} />} label="Paid" value={metrics?.paidOrders ?? 0} />
        <Metric icon={<Database size={18} />} label="Redis Stock" value={metrics?.remainingStock ?? '-'} />
      </section>

      <div className="workbench">
        <section className="workspace-section admin-section">
          <SectionTitle icon={<PackagePlus size={18} />} title="Admin" />
          <form className="form-grid" onSubmit={createUser}>
            <label>
              Email
              <input value={userForm.email} onChange={(event) => setUserForm({ ...userForm, email: event.target.value })} />
            </label>
            <label>
              Name
              <input value={userForm.name} onChange={(event) => setUserForm({ ...userForm, name: event.target.value })} />
            </label>
            <button type="submit">
              <UserPlus size={16} />
              사용자 생성
            </button>
          </form>

          <form className="form-grid" onSubmit={createProduct}>
            <label>
              Product
              <input value={productForm.name} onChange={(event) => setProductForm({ ...productForm, name: event.target.value })} />
            </label>
            <label>
              Price
              <input value={productForm.price} onChange={(event) => setProductForm({ ...productForm, price: event.target.value })} />
            </label>
            <label className="wide">
              Description
              <input
                value={productForm.description}
                onChange={(event) => setProductForm({ ...productForm, description: event.target.value })}
              />
            </label>
            <button type="submit">
              <Plus size={16} />
              상품 생성
            </button>
          </form>

          <form className="form-grid" onSubmit={createDeal}>
            <label>
              Product ID
              <input
                value={dealForm.productId}
                list="products"
                onChange={(event) => setDealForm({ ...dealForm, productId: event.target.value })}
              />
              <datalist id="products">
                {products.map((product) => (
                  <option key={product.id} value={product.id}>
                    {product.name}
                  </option>
                ))}
              </datalist>
            </label>
            <label>
              Deal Price
              <input value={dealForm.dealPrice} onChange={(event) => setDealForm({ ...dealForm, dealPrice: event.target.value })} />
            </label>
            <label>
              Stock
              <input value={dealForm.totalStock} onChange={(event) => setDealForm({ ...dealForm, totalStock: event.target.value })} />
            </label>
            <label>
              Starts
              <input
                type="datetime-local"
                value={dealForm.startsAt}
                onChange={(event) => setDealForm({ ...dealForm, startsAt: event.target.value })}
              />
            </label>
            <label>
              Ends
              <input
                type="datetime-local"
                value={dealForm.endsAt}
                onChange={(event) => setDealForm({ ...dealForm, endsAt: event.target.value })}
              />
            </label>
            <button type="submit">
              <Zap size={16} />
              핫딜 생성
            </button>
          </form>
        </section>

        <section className="workspace-section">
          <SectionTitle icon={<Zap size={18} />} title="Live Deals" />
          <div className="deal-list">
            {visibleDeals.map((deal) => (
              <button
                className={selectedDeal?.id === deal.id ? 'deal-row is-selected' : 'deal-row'}
                key={`${deal.status}-${deal.id}`}
                type="button"
                onClick={() => setSelectedDealId(deal.id)}
              >
                <span>
                  <strong>{deal.product.name}</strong>
                  <small>
                    #{deal.id} · {deal.status} · {money(deal.dealPrice)}
                  </small>
                </span>
                <span className="stock-pill">{deal.remainingStock ?? deal.totalStock}</span>
              </button>
            ))}
          </div>
          {adminDeals
            .filter((deal) => deal.status !== 'OPEN')
            .map((deal) => (
              <button className="full-button" key={deal.id} type="button" onClick={() => openDeal(deal.id)}>
                <Play size={16} />
                #{deal.id} 오픈
              </button>
            ))}
        </section>

        <section className="workspace-section">
          <SectionTitle icon={<ShoppingCart size={18} />} title="Purchase" />
          {selectedDeal && (
            <div className="selected-deal">
              <strong>{selectedDeal.product.name}</strong>
              <span>{money(selectedDeal.dealPrice)}</span>
              <span>남은 수량 {selectedDeal.remainingStock ?? selectedDeal.totalStock}</span>
            </div>
          )}
          <form className="form-grid compact" onSubmit={purchase}>
            <label>
              User ID
              <input
                value={purchaseForm.userId}
                list="users"
                onChange={(event) => setPurchaseForm({ ...purchaseForm, userId: event.target.value })}
              />
              <datalist id="users">
                {users.map((user) => (
                  <option key={user.id} value={user.id}>
                    {user.email}
                  </option>
                ))}
              </datalist>
            </label>
            <label>
              Quantity
              <input
                value={purchaseForm.quantity}
                onChange={(event) => setPurchaseForm({ ...purchaseForm, quantity: event.target.value })}
              />
            </label>
            <label className="wide">
              Idempotency Key
              <input
                value={purchaseForm.idempotencyKey}
                onChange={(event) => setPurchaseForm({ ...purchaseForm, idempotencyKey: event.target.value })}
              />
            </label>
            <button type="submit" disabled={!selectedDeal}>
              <ShoppingCart size={16} />
              구매 요청
            </button>
          </form>
        </section>

        <section className="workspace-section orders-section">
          <SectionTitle icon={<CreditCard size={18} />} title="Orders" />
          {lastOrder && (
            <div className="order-focus">
              <div>
                <strong>#{lastOrder.orderId}</strong>
                <span className={`state ${lastOrder.orderStatus.toLowerCase()}`}>{lastOrder.orderStatus}</span>
              </div>
              <small>
                {money(lastOrder.amount)} · 예약 만료 {time(lastOrder.reservedUntil)}
              </small>
              <div className="button-row">
                <button type="button" onClick={() => simulatePayment(lastOrder.orderId, true)}>
                  <CheckCircle2 size={16} />
                  성공
                </button>
                <button type="button" onClick={() => simulatePayment(lastOrder.orderId, false)}>
                  <Ban size={16} />
                  실패
                </button>
                <button type="button" onClick={() => cancelOrder(lastOrder.orderId)}>
                  <Ban size={16} />
                  취소
                </button>
              </div>
            </div>
          )}
          <div className="table-list">
            {orders.map((order) => (
              <div className="table-row" key={order.orderId}>
                <span>#{order.orderId}</span>
                <span>{order.productName}</span>
                <span className={`state ${order.status.toLowerCase()}`}>{order.status}</span>
                <span>{money(order.amount)}</span>
              </div>
            ))}
          </div>
        </section>

        <section className="workspace-section events-section">
          <SectionTitle icon={<Activity size={18} />} title="Events" />
          <div className="event-list">
            {events.slice(0, 10).map((event) => (
              <div className="event-row" key={event.id}>
                <span className={`dot ${event.status.toLowerCase()}`} />
                <span>
                  <strong>{event.topic}</strong>
                  <small>{event.consumerGroup}</small>
                </span>
                <time>{time(event.processedAt)}</time>
              </div>
            ))}
          </div>
        </section>
      </div>
    </main>
  )
}

function Metric({ icon, label, value }: { icon: ReactNode; label: string; value: string | number }) {
  return (
    <div className="metric">
      {icon}
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  )
}

function SectionTitle({ icon, title }: { icon: ReactNode; title: string }) {
  return (
    <div className="section-title">
      {icon}
      <h2>{title}</h2>
    </div>
  )
}

export default App
