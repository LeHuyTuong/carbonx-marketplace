import { useMemo } from 'react'
import type { Candle } from './api'

interface Props {
  candles: Candle[]
}

function value(raw: string | number | undefined): number {
  const n = Number(raw)
  return Number.isFinite(n) ? n : 0
}

/** Minimal SVG candlestick renderer — no extra chart dependency, no fabricated data. */
export function CandleChart({ candles }: Props) {
  const geometry = useMemo(() => {
    const rows = candles.slice(-60)
    if (rows.length === 0) return null
    const highs = rows.map((c) => value(c.high))
    const lows = rows.map((c) => value(c.low))
    const max = Math.max(...highs)
    const min = Math.min(...lows)
    const span = max - min || 1
    const width = 720
    const height = 260
    const step = width / rows.length
    const y = (v: number) => height - ((v - min) / span) * (height - 20) - 10
    return { rows, step, y, bodyWidth: Math.max(2, Math.min(10, step * 0.6)) }
  }, [candles])

  if (!geometry) {
    return <p className="p-6 text-sm text-ink-500">Chưa có nến cho khung thời gian này.</p>
  }

  const { rows, step, y, bodyWidth } = geometry
  return (
    <div className="scrollbar-thin w-full overflow-x-auto" data-testid="candle-chart">
      <svg viewBox="0 0 720 260" className="h-64 w-full min-w-[640px]" role="img" aria-label="Biểu đồ nến giá tín chỉ">
        {rows.map((c, i) => {
          const open = value(c.open)
          const close = value(c.close)
          const up = close >= open
          const x = i * step + step / 2
          const top = Math.min(y(open), y(close))
          const bodyHeight = Math.max(1, Math.abs(y(open) - y(close)))
          const color = up ? '#166534' : '#b91c1c'
          return (
            <g key={`${c.bucketStart}-${i}`}>
              <line x1={x} x2={x} y1={y(value(c.high))} y2={y(value(c.low))} stroke={color} strokeWidth="1" />
              <rect x={x - bodyWidth / 2} y={top} width={bodyWidth} height={bodyHeight} fill={color} />
            </g>
          )
        })}
      </svg>
    </div>
  )
}
