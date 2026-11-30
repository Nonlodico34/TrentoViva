import { useEffect, useState } from 'react'
import { analyticsApi } from '../../api/analytics.api'
import { extractApiError } from '../../api/client'
import type { HeatmapPoint, MunicipalityDashboardResponse } from '../../api/types'
import { SidebarLayout, type SidebarNavItem } from '../../components/layout/SidebarLayout'
import { useToast } from '../../context/context-defs'

const MUNICIPALITY_NAV_ITEMS: SidebarNavItem[] = [
  { to: '/municipality/dashboard', icon: 'bi-bar-chart-line', label: 'Cruscotto Statistico' },
  { to: '/profile', icon: 'bi-person', label: 'Profilo Istituzionale' },
]

export function MunicipalityDashboardPage() {
  const { showToast } = useToast()

  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [filterTick, setFilterTick] = useState(0)

  const [dashboard, setDashboard] = useState<MunicipalityDashboardResponse | null>(null)
  const [heatmap, setHeatmap] = useState<HeatmapPoint[]>([])
  const [loading, setLoading] = useState(true)
  const [exporting, setExporting] = useState(false)

  useEffect(() => {
    let active = true
    Promise.all([
      analyticsApi.getMunicipalityDashboard(fromDate || undefined, toDate || undefined),
      analyticsApi.getHeatmap().catch(() => [] as HeatmapPoint[]),
    ])
      .then(([dash, heat]) => {
        if (!active) return
        setDashboard(dash)
        setHeatmap(heat)
      })
      .catch((err) => {
        if (active) showToast(extractApiError(err), 'danger')
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filterTick, showToast])

  const handleApplyRange = () => {
    setLoading(true)
    setFilterTick((prev) => prev + 1)
  }

  const handleExportCsv = async () => {
    setExporting(true)
    try {
      const blob = await analyticsApi.exportCsv(fromDate || undefined, toDate || undefined)
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `TrentoViva-Statistiche-Comune-${new Date().toISOString().slice(0, 10)}.csv`
      a.click()
      URL.revokeObjectURL(url)
      showToast('Esportazione CSV completata!', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setExporting(false)
    }
  }

  const maxMonthlyCount = dashboard?.monthlyTrend?.length
    ? Math.max(...dashboard.monthlyTrend.map((m) => m.bookingsCount), 1)
    : 1

  return (
    <SidebarLayout
      title="Osservatorio Rigenerazione — Comune di Trento"
      navItems={MUNICIPALITY_NAV_ITEMS}
      headerRight={
        <button
          type="button"
          className="btn btn-primary btn-sm"
          disabled={exporting}
          onClick={handleExportCsv}
        >
          <i className="bi bi-filetype-csv me-1" />
          {exporting ? 'Esportazione...' : 'Esporta CSV'}
        </button>
      }
    >
      <div className="tv-card p-3 mb-4">
        <div className="row g-2 align-items-end">
          <div className="col-md-4">
            <label className="form-label small fw-medium">Data inizio analisi</label>
            <input
              type="date"
              className="form-control form-control-sm"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-medium">Data fine analisi</label>
            <input
              type="date"
              className="form-control form-control-sm"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
            />
          </div>
          <div className="col-md-4">
            <button
              type="button"
              className="btn btn-primary btn-sm w-100"
              onClick={handleApplyRange}
            >
              <i className="bi bi-funnel me-1" /> Aggiorna periodo
            </button>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : !dashboard ? (
        <div className="tv-card p-4 text-center">Dati statistici non disponibili.</div>
      ) : (
        <>
          <div className="row g-3 mb-4">
            <div className="col-md-4">
              <div className="tv-card p-4 h-100">
                <div className="text-secondary small fw-medium mb-1">Spazi Riattivati</div>
                <div className="display-6 fw-bold text-primary">
                  {dashboard.reactivatedSpacesCount}
                </div>
                <div className="small text-secondary mt-1">Locali sfitti rimessi in circolo</div>
              </div>
            </div>

            <div className="col-md-4">
              <div className="tv-card p-4 h-100">
                <div className="text-secondary small fw-medium mb-1">Contratti Affitto Flash</div>
                <div className="display-6 fw-bold">{dashboard.totalBookings}</div>
                <div className="small text-secondary mt-1">Iniziative temporanee attivate</div>
              </div>
            </div>

            <div className="col-md-4">
              <div className="tv-card p-4 h-100">
                <div className="text-secondary small fw-medium mb-1">Giornate di Apertura</div>
                <div className="display-6 fw-bold text-success">
                  {dashboard.totalReactivatedDays}
                </div>
                <div className="small text-secondary mt-1">Giorni effettivi di attività urbana</div>
              </div>
            </div>
          </div>

          <div className="row g-4">
            <div className="col-lg-7">
              <div className="tv-card p-4 h-100">
                <h2 className="h5 fw-bold mb-3">Andamento Mensile Riattivazioni</h2>
                {dashboard.monthlyTrend.length === 0 ? (
                  <p className="text-secondary small mb-0">
                    Nessuna riattivazione registrata nel periodo selezionato.
                  </p>
                ) : (
                  <div className="d-flex flex-column gap-3">
                    {dashboard.monthlyTrend.map((m) => {
                      const widthPct = Math.max(
                        8,
                        Math.round((m.bookingsCount / maxMonthlyCount) * 100),
                      )
                      return (
                        <div key={m.month}>
                          <div className="d-flex justify-content-between small mb-1">
                            <span className="fw-semibold">{m.month}</span>
                            <span className="text-secondary">{m.bookingsCount} contratti</span>
                          </div>
                          <div className="progress" style={{ height: 12 }}>
                            <div
                              className="progress-bar bg-primary"
                              style={{ width: `${widthPct}%` }}
                            />
                          </div>
                        </div>
                      )
                    })}
                  </div>
                )}
              </div>
            </div>

            <div className="col-lg-5">
              <div className="tv-card p-4 h-100">
                <h2 className="h5 fw-bold mb-3">Concentrazione Urbana (Heatmap)</h2>
                {heatmap.length === 0 ? (
                  <p className="text-secondary small mb-0">
                    Nessun dato geografico aggregato disponibile.
                  </p>
                ) : (
                  <div className="d-flex flex-column gap-2">
                    {heatmap.map((pt, idx) => (
                      <div
                        key={`${pt.latitude}-${pt.longitude}-${idx}`}
                        className="border rounded-3 p-2 px-3 d-flex justify-content-between align-items-center"
                      >
                        <div>
                          <div className="fw-semibold small">
                            {pt.neighborhood || 'Trento Centro'}
                          </div>
                          <div className="text-secondary" style={{ fontSize: '0.75rem' }}>
                            Lat {pt.latitude.toFixed(4)}, Lng {pt.longitude.toFixed(4)}
                          </div>
                        </div>
                        <span className="badge bg-primary rounded-pill">Peso: {pt.weight}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </SidebarLayout>
  )
}