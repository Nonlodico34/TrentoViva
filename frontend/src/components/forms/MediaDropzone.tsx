import { useRef, useState, type DragEvent } from 'react'
import type { MediaType } from '../../api/types'

export interface StagedMediaFile {
  id: string
  file: File
  mediaType: MediaType
  previewUrl?: string
}

interface MediaDropzoneProps {
  files: StagedMediaFile[]
  onChange: (files: StagedMediaFile[]) => void
  onError: (msg: string) => void
  mode?: 'ALL' | MediaType
  existingCount?: number
}

const MAX_BYTES = 10 * 1024 * 1024 // 10MB
const MAX_PHOTOS = 10
const MAX_FLOORPLANS = 10

export function MediaDropzone({
  files,
  onChange,
  onError,
  mode = 'ALL',
  existingCount = 0,
}: MediaDropzoneProps) {
  const inputRef = useRef<HTMLInputElement | null>(null)
  const [dragging, setDragging] = useState(false)

  const addSelectedFiles = (incoming: FileList | null) => {
    if (!incoming || incoming.length === 0) return

    const next = [...files]
    let photoCount =
      next.filter((f) => f.mediaType === 'PHOTO').length + (mode === 'PHOTO' ? existingCount : 0)
    let floorplanCount =
      next.filter((f) => f.mediaType === 'FLOORPLAN_DOC').length +
      (mode === 'FLOORPLAN_DOC' ? existingCount : 0)

    for (const file of Array.from(incoming)) {
      if (file.size > MAX_BYTES) {
        onError(`Il file "${file.name}" supera il limite di 10MB.`)
        continue
      }

      const isPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
      const isImage = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)

      if (mode === 'PHOTO' && !isImage) {
        onError(`"${file.name}" non è un'immagine valida. Usa JPG, PNG o WEBP.`)
        continue
      }

      if (mode === 'FLOORPLAN_DOC' && !isPdf) {
        onError(`"${file.name}" non è un PDF. Carica solo planimetrie in formato PDF.`)
        continue
      }

      if (!isPdf && !isImage) {
        onError(`Formato non supportato per "${file.name}". Usa JPG, PNG, WEBP o PDF.`)
        continue
      }

      const mediaType: MediaType = isPdf ? 'FLOORPLAN_DOC' : 'PHOTO'

      if (mediaType === 'PHOTO') {
        if (photoCount >= MAX_PHOTOS) {
          onError('Puoi caricare al massimo 10 fotografie per locale.')
          continue
        }
        photoCount += 1
      } else {
        if (floorplanCount >= MAX_FLOORPLANS) {
          onError('Puoi caricare al massimo 10 planimetrie PDF per locale.')
          continue
        }
        floorplanCount += 1
      }

      next.push({
        id: `${Date.now()}-${Math.random()}`,
        file,
        mediaType,
        previewUrl: isImage ? URL.createObjectURL(file) : undefined,
      })
    }

    onChange(next)
  }

  const handleDrop = (e: DragEvent<HTMLDivElement>) => {
    e.preventDefault()
    setDragging(false)
    addSelectedFiles(e.dataTransfer.files)
  }

  const removeFile = (id: string) => {
    const target = files.find((f) => f.id === id)
    if (target?.previewUrl) {
      URL.revokeObjectURL(target.previewUrl)
    }
    onChange(files.filter((f) => f.id !== id))
  }

  const acceptAttr =
    mode === 'PHOTO'
      ? 'image/jpeg,image/png,image/webp'
      : mode === 'FLOORPLAN_DOC'
        ? 'application/pdf'
        : 'image/jpeg,image/png,image/webp,application/pdf'

  const iconClass =
    mode === 'FLOORPLAN_DOC'
      ? 'bi-file-earmark-pdf-fill text-danger'
      : mode === 'PHOTO'
        ? 'bi-images text-primary'
        : 'bi-cloud-arrow-up-fill text-primary'

  const headline =
    mode === 'PHOTO'
      ? `Trascina qui le fotografie del locale (${existingCount + files.length}/${MAX_PHOTOS}, max 10MB)`
      : mode === 'FLOORPLAN_DOC'
        ? `Trascina qui le planimetrie tecniche PDF (${existingCount + files.length}/${MAX_FLOORPLANS}, max 10MB)`
        : 'Trascina qui fino a 10 foto e 10 planimetrie (max 10MB per file)'

  const subline =
    mode === 'PHOTO'
      ? 'Formati accettati: JPG, PNG, WEBP — la prima foto sarà la copertina dell’annuncio'
      : mode === 'FLOORPLAN_DOC'
        ? 'Formato accettato: PDF — piantine catastali, layout interni e certificazioni'
        : 'Formati accettati: JPG, PNG, WEBP per foto • PDF per planimetrie tecniche'

  return (
    <div>
      <div
        className={`rounded-4 p-4 text-center border border-2 ${
          dragging ? 'border-primary bg-primary-subtle' : 'border-secondary-subtle bg-light'
        }`}
        style={{ borderStyle: 'dashed', cursor: 'pointer' }}
        onClick={() => inputRef.current?.click()}
        onDragOver={(e) => {
          e.preventDefault()
          setDragging(true)
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={handleDrop}
      >
        <i className={`bi ${iconClass} fs-2 d-block mb-2`} />
        <p className="fw-medium mb-1">{headline}</p>
        <p className="text-secondary small mb-0">{subline}</p>
        <input
          ref={inputRef}
          type="file"
          className="d-none"
          multiple
          accept={acceptAttr}
          onChange={(e) => addSelectedFiles(e.target.files)}
        />
      </div>

      {files.length > 0 && (
        <div className="row g-2 mt-3">
          {files.map((item) => (
            <div className="col-6 col-md-4" key={item.id}>
              <div className="border rounded-3 p-2 bg-white d-flex align-items-center justify-content-between gap-2">
                <div className="d-flex align-items-center gap-2 min-w-0">
                  {item.previewUrl ? (
                    <img
                      src={item.previewUrl}
                      alt=""
                      className="rounded object-fit-cover flex-shrink-0"
                      style={{ width: 40, height: 40 }}
                    />
                  ) : (
                    <i className="bi bi-file-earmark-pdf fs-3 text-danger flex-shrink-0" />
                  )}
                  <div className="min-w-0">
                    <div className="small fw-medium text-truncate">{item.file.name}</div>
                    <div className="text-secondary" style={{ fontSize: '0.72rem' }}>
                      <span
                        className={`badge me-1 ${
                          item.mediaType === 'PHOTO' ? 'text-bg-primary' : 'text-bg-secondary'
                        }`}
                      >
                        {item.mediaType === 'PHOTO' ? 'Foto' : 'Planimetria'}
                      </span>
                      {(item.file.size / (1024 * 1024)).toFixed(1)} MB
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-sm btn-outline-danger border-0"
                  aria-label="Rimuovi file"
                  onClick={() => removeFile(item.id)}
                >
                  <i className="bi bi-x-lg" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}