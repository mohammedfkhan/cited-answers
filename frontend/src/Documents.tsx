import { useEffect, useState, type ChangeEvent } from 'react'
import { deleteDocument, listDocuments, uploadDocument, type DocumentSummary } from './api'

type Props = { onDelete: (documentId: number) => void }

export function Documents({ onDelete }: Props) {
  const [documents, setDocuments] = useState<DocumentSummary[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  /** Runs an action (if any), then reloads the list so it always matches the database. */
  async function runAndReload(action?: () => Promise<unknown>) {
    setBusy(true)
    setError('')
    try {
      await action?.()
      setDocuments(await listDocuments())
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  // The empty list means: load once, when the component first appears.
  useEffect(() => {
    runAndReload()
  }, [])

  function upload(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = '' // lets the user pick the same file again
    if (file) runAndReload(() => uploadDocument(file))
  }

  function remove(document: DocumentSummary) {
    if (!window.confirm(`Delete ${document.filename}?`)) return
    runAndReload(async () => {
      await deleteDocument(document.id)
      onDelete(document.id)
    })
  }

  return (
    <aside className="documents">
      <h1>Cited Answers</h1>
      <label className={busy ? 'upload busy' : 'upload'}>
        {busy ? 'Working…' : 'Upload a document'}
        <input type="file" accept=".pdf,.txt" onChange={upload} disabled={busy} />
      </label>
      <p className="hint">PDF or text, up to 10 MB. Text is sent to Google Gemini.</p>
      {error && <p role="alert">{error}</p>}
      <ul>
        {documents.map((document) => (
          <li key={document.id}>
            <span title={document.filename}>{document.filename}</span>
            <button onClick={() => remove(document)} disabled={busy} aria-label={`Delete ${document.filename}`}>
              Delete
            </button>
          </li>
        ))}
      </ul>
    </aside>
  )
}
