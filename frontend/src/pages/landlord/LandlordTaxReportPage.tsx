import { useState } from 'react'
import { analyticsApi } from '../../api/analytics.api'
import { extractApiError } from '../../api/client'
import { SidebarLayout } from '../../components/layout/SidebarLayout'
import { useToast } from '../../context/context-defs'
import { LANDLORD_NAV_ITEMS } from './landlord-nav'

export function LandlordTaxReportPage() {
  const { showToast } = useToast()
  const [year, setYear] = useState<number>(2026)
  const [downloading, setDownloading] = useState(false)

  const handleDownloadPdf = async () => {
    setDownloading(true)
    try {
      const blob = await analyticsApi.downloadTaxIncentivesPdf(year)
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `TrentoViva-Report-Incentivi-${year}.pdf`
      a.click()
      URL.revokeObjectURL(url)
      showToast('Report PDF scaricato con successo!', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setDownloading(false)
    }
  }

  return (
    <SidebarLayout title="Report Fiscale per Incentivi Comunali" navItems={LANDLORD_NAV_ITEMS}>
      <div className="tv-card p-4 p-md-5" style={{ maxWidth: 680 }}>
        <div className="d-flex align-items-center gap-3 mb-3">
          <div className="rounded-3 bg-primary-subtle text-primary p-3">
            <i className="bi bi-file-earmark-check fs-3" />
          </div>
          <div>
            <h2 className="h5 fw-bold mb-1">Attestato Riattivazione Spazi Sfitti (IMU / TARI)</h2>
            <p className="text-secondary small mb-0">
              Documento ufficiale rilasciato da Trento Viva per richiedere gli sgravi fiscali al
              Comune di Trento
            </p>
          </div>
        </div>

        <p className="text-secondary small mb-4">
          Il report riepiloga tutti i contratti di affitto flash conclusi con esito positivo nel
          corso dell&apos;anno fiscale selezionato, certificando i giorni totali di effettiva
          riattivazione per ciascun immobile.
        </p>

        <div className="row g-3 align-items-end">
          <div className="col-sm-5">
            <label className="form-label fw-medium">Anno fiscale di riferimento</label>
            <select
              className="form-select"
              value={year}
              onChange={(e) => setYear(Number(e.target.value))}
            >
              <option value={2026}>2026</option>
              <option value={2025}>2025</option>
            </select>
          </div>
          <div className="col-sm-7">
            <button
              type="button"
              className="btn btn-primary w-100 py-2 fw-semibold"
              disabled={downloading}
              onClick={handleDownloadPdf}
            >
              <i className="bi bi-download me-2" />
              {downloading ? 'Generazione PDF in corso...' : 'Genera e Scarica Report PDF'}
            </button>
          </div>
        </div>
      </div>
    </SidebarLayout>
  )
}