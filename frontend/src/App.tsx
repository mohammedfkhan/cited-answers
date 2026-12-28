import { useState } from 'react'
import type { Citation } from './api'
import { Chat } from './Chat'
import { Documents } from './Documents'
import { SourcePanel } from './SourcePanel'

export function App() {
  // Shared state lives here: Chat sets the open citation and SourcePanel shows it.
  const [openCitation, setOpenCitation] = useState<Citation | null>(null)

  return (
    <div className="app">
      <Documents onDelete={(id) => openCitation?.documentId === id && setOpenCitation(null)} />
      <Chat openCitation={openCitation} onOpenCitation={setOpenCitation} />
      {openCitation && <SourcePanel citation={openCitation} onClose={() => setOpenCitation(null)} />}
    </div>
  )
}
