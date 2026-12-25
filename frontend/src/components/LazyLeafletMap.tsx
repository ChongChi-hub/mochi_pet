import { Suspense, lazy } from 'react'
import type { LeafletMapProps } from './LeafletMap'

export type { LeafletMapMarker, LeafletMapProps, LeafletMarkerKind } from './LeafletMap'

const LeafletMapLazy = lazy(() =>
  import('./LeafletMap').then((m) => ({ default: m.LeafletMap })),
)

/**
 * Code-split Leaflet map wrapper keeping `leaflet` (~150 kB) out of initial route bundles.
 */
export function LazyLeafletMap(props: LeafletMapProps) {
  const heightClass = props.heightClassName ?? 'h-72'
  return (
    <Suspense
      fallback={
        <div
          className={`${heightClass} flex w-full items-center justify-center rounded-2xl border border-[#12303A]/10 bg-[#F4FAF9] text-xs font-semibold text-[#4A636C]`}
        >
          Đang tải bản đồ...
        </div>
      }
    >
      <LeafletMapLazy {...props} />
    </Suspense>
  )
}
