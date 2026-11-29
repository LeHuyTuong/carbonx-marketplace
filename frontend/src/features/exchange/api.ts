import { api } from '@/shared/api/client'

export interface ExchangeLevel {
  price: string | number
  quantity: number
}

export interface OrderBook {
  bids: ExchangeLevel[]
  asks: ExchangeLevel[]
}

export interface Candle {
  market: string
  interval: string
  bucketStart: string
  open: string | number
  high: string | number
  low: string | number
  close: string | number
  volume: number
}

export interface ExchangeTrade {
  buyOrderId: number
  sellOrderId: number
  price: string | number
  quantity: number
  takerSide: 'BUY' | 'SELL'
}

export interface ExchangeOrderView {
  id: number
  orderCode?: string
  companyId: number
  userId: number
  side: 'BUY' | 'SELL'
  type: 'LIMIT' | 'MARKET'
  price: string | number | null
  quantity: number
  filledQuantity: number
  status: 'OPEN' | 'PARTIAL' | 'FILLED' | 'CANCELLED' | 'REJECTED'
  createdAt: string
}

export interface PlaceOrderInput {
  side: 'BUY' | 'SELL'
  type: 'LIMIT' | 'MARKET'
  price?: string
  quantity: number
  holdingId?: number | null
  idempotencyKey: string
}

export interface HoldingOption {
  id: number
  batchCode?: string
  availableQty?: number
}

export const MARKET = 'VM0038-USD'

export const exchangeApi = {
  orderBook: (depth = 20) => api.get<OrderBook>('/exchange/orderbook', { depth }),
  candles: (interval = '5m', limit = 120) =>
    api.get<Candle[]>('/exchange/candles', { market: MARKET, interval, limit }),
  trades: (limit = 30) => api.get<ExchangeTrade[]>('/exchange/trades', { limit }),
  myOrders: () => api.get<ExchangeOrderView[]>('/exchange/orders/my'),
  holdings: () => api.get<HoldingOption[]>('/my/credits/batches'),
  place: (input: PlaceOrderInput) =>
    api.post<{ orderId: number; status: string; fills: ExchangeTrade[] }>(
      '/exchange/orders',
      {
        side: input.side,
        type: input.type,
        price: input.type === 'LIMIT' ? input.price : undefined,
        quantity: input.quantity,
        holdingId: input.side === 'SELL' ? input.holdingId : undefined,
      },
      { headers: { 'Idempotency-Key': input.idempotencyKey } },
    ),
  cancel: (orderId: number) => api.delete(`/exchange/orders/${orderId}`),
}
