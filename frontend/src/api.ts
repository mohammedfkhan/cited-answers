// Every call to the backend goes through this file. The types match its JSON.

export type DocumentSummary = { id: number; filename: string; chunkCount: number }

export type Chunk = { id: number; chunkIndex: number; pageNumber: number; content: string }

export type Citation = {
  id: number
  documentId: number
  filename: string
  pageNumber: number
  content: string
}

export type Answer = { answered: boolean; answer: string; citations: Citation[] }

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, options)
  if (!response.ok) {
    // The backend puts a readable message in "detail".
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail ?? 'Something went wrong. Is the backend running?')
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

export const listDocuments = () => request<DocumentSummary[]>('/api/documents')

export const getChunks = (documentId: number) => request<Chunk[]>(`/api/documents/${documentId}/chunks`)

export const deleteDocument = (documentId: number) =>
  request<void>(`/api/documents/${documentId}`, { method: 'DELETE' })

export function uploadDocument(file: File) {
  const body = new FormData()
  body.append('file', file)
  return request<unknown>('/api/documents', { method: 'POST', body })
}

export const ask = (question: string) =>
  request<Answer>('/api/ask', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question }),
  })
