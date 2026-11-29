import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { apiMessage } from '@/shared/lib/errors'
import { exchangeApi, type PlaceOrderInput } from './api'

export function useExchangeData(interval: string) {
  const book = useQuery({ queryKey: ['exchange', 'book'], queryFn: () => exchangeApi.orderBook(20), refetchInterval: 2000 })
  const candles = useQuery({
    queryKey: ['exchange', 'candles', interval],
    queryFn: () => exchangeApi.candles(interval, 120),
    refetchInterval: 5000,
  })
  const trades = useQuery({ queryKey: ['exchange', 'trades'], queryFn: () => exchangeApi.trades(30), refetchInterval: 3000 })
  const orders = useQuery({ queryKey: ['exchange', 'orders'], queryFn: () => exchangeApi.myOrders(), refetchInterval: 5000 })
  const holdings = useQuery({ queryKey: ['exchange', 'holdings'], queryFn: () => exchangeApi.holdings(), retry: false })
  return { book, candles, trades, orders, holdings }
}

export function usePlaceOrder() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (input: PlaceOrderInput) => exchangeApi.place(input),
    onSuccess: (data) => {
      toast.success('Đặt lệnh thành công', {
        description: `Mã lệnh #${data.orderId} · ${data.status} · khớp ${data.fills.length} lần`,
      })
      void client.invalidateQueries({ queryKey: ['exchange'] })
    },
    onError: (error) => toast.error('Không đặt được lệnh', { description: apiMessage(error) }),
  })
}

export function useCancelOrder() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (orderId: number) => exchangeApi.cancel(orderId),
    onSuccess: () => {
      toast.success('Đã huỷ lệnh', { description: 'Phần tài sản đang giữ đã được hoàn.' })
      void client.invalidateQueries({ queryKey: ['exchange'] })
    },
    onError: (error) => toast.error('Không huỷ được lệnh', { description: apiMessage(error) }),
  })
}
