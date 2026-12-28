import { useEffect, useRef, useState } from 'react'
import { getChunks, type Chunk, type Citation } from './api'

type Props = { citation: Citation; onClose: () => void }

/** Shows the cited document's passages, with the cited one highlighted. */
export function SourcePanel({ citation, onClose }: Props) {
  const [chunks, setChunks] = useState<Chunk[]>([])
  const [error, setError] = useState('')
  const highlighted = useRef<HTMLElement>(null)

  useEffect(() => {
    // If the user opens another document first, ignore this older response.
    let outdated = false
    setChunks([])
    setError('')
    getChunks(citation.documentId)
      .then((loaded) => !outdated && setChunks(loaded))
      .catch((e: Error) => !outdated && setError(e.message))
    return () => {
      outdated = true
    }
  }, [citation.documentId])

  // Scroll to the highlight once the passages have loaded, or when another one is opened.
  useEffect(() => {
    highlighted.current?.scrollIntoView({ block: 'center' })
  }, [chunks, citation.id])

  return (
    <aside className="source" aria-label="Source">
      <header>
        <h2>{citation.filename}</h2>
        <button onClick={onClose}>Close</button>
      </header>
      {error && <p role="alert">{error}</p>}
      {chunks.map((chunk) => (
        <section key={chunk.id}>
          <h3>Page {chunk.pageNumber}</h3>
          {chunk.id === citation.id ? <mark ref={highlighted}>{chunk.content}</mark> : <p>{chunk.content}</p>}
        </section>
      ))}
    </aside>
  )
}
