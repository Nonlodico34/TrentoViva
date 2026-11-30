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
}

const MAX_BYTES = 2 * 1024 * 1024 // 2MB
const MAX_PHOTOS = 5

export function MediaDropzone({ files, onChange, onError }: MediaDropzoneProps) {
  const inputRef = useRef<HTMLInputElement | null>(null)
  const [dragging, setDragging] = useState(false)

  const addSelectedFiles = (incoming: FileList | null) => {
    if (!incoming || incoming.length === 0) return

    const next = [...files]
    let photoCount = next.filter((f) => f.mediaType === 'PHOTO').length

    for (const file of Array.from(incoming)) {
      if (file.size > MAX_BYTES) {
        onError(`Il file "${file.name}" supera il limite di 2MB.`)
        continue
      }

      const isPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf')
      const isImage = file.type.startsWith('image/')

      if (!isPdf && !isImage) {
        onError(`Formato non supportato per "${file.name}". Usa JPG, PNG, WEBP o PDF.`)
        continue
      }

      const mediaType: MediaType = isPdf ? 'FLOORPLAN_DOC' : 'PHOTO'

      if (mediaType === 'PHOTO') {
        if (photoCount >= MAX_PHOTOS) {
          onError('Puoi caricare al massimo 5 fotografie per locale.')
          continue
        }
        photoCount += 1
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
        <i className="bi bi-cloud-arrow-up-fill fs-1 text-primary d-block mb-2" />
        <p className="fw-medium mb-1">
          Trascina qui fino a 5 foto e planimetrie (max 2MB per file)
        </p>
        <p className="text-secondary small mb-0">
          Formati accettati: JPG, PNG, WEBP per foto &bull; PDF per planimetrie tecniche
        </p>
        <input
          ref={inputRef}
          type="file"
          className="d-none"
          multiple
          accept="image/jpeg,image/png,image/webp,application/pdf"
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
                      {item.mediaType === 'PHOTO' ? 'Foto' : 'Planimetria'} &bull;{' '}
                      {(item.file.size / 1024).toFixed(0)} KB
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