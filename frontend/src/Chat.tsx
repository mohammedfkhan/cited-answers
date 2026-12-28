import { useEffect, useRef, useState, type FormEvent } from 'react'
import { ask, type Answer, type Citation } from './api'

type Message = { question: string; answer?: Answer; error?: string }

type Props = { openCitation: Citation | null; onOpenCitation: (citation: Citation) => void }

export function Chat({ openCitation, onOpenCitation }: Props) {
  const [messages, setMessages] = useState<Message[]>([])
  const [question, setQuestion] = useState('')
  const [waiting, setWaiting] = useState(false)
  const endOfChat = useRef<HTMLDivElement>(null)

  // The braces matter: React would treat a returned value as a cleanup function.
  useEffect(() => {
    endOfChat.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  async function submit(event: FormEvent) {
    event.preventDefault() // stops the browser from reloading the page
    const asked = question.trim()
    if (!asked || waiting) return

    setQuestion('')
    setWaiting(true)
    // Show the question right away, then replace that message when the answer arrives.
    setMessages((previous) => [...previous, { question: asked }])
    let result: Message
    try {
      result = { question: asked, answer: await ask(asked) }
    } catch (e) {
      result = { question: asked, error: (e as Error).message }
    }
    setMessages((previous) => [...previous.slice(0, -1), result])
    setWaiting(false)
  }

  return (
    <main className="chat">
      <div className="messages" aria-live="polite">
        {messages.length === 0 && (
          <p className="empty">
            Upload a document, then ask a question about it. Each question is answered on its own, without memory of
            earlier ones.
          </p>
        )}
        {messages.map((message, index) => (
          <article key={index}>
            <h2>{message.question}</h2>
            {message.error && <p role="alert">{message.error}</p>}
            {!message.answer && !message.error && <p className="hint">Searching your documents…</p>}
            {message.answer && <p>{message.answer.answer}</p>}
            {message.answer && !message.answer.answered && (
              <p className="hint">Your documents don't seem to contain the answer.</p>
            )}
            <div className="citations">
              {message.answer?.citations.map((citation, position) => (
                <button
                  key={citation.id}
                  onClick={() => onOpenCitation(citation)}
                  aria-pressed={openCitation?.id === citation.id}
                >
                  [{position + 1}] {citation.filename}, page {citation.pageNumber}
                </button>
              ))}
            </div>
          </article>
        ))}
        <div ref={endOfChat} />
      </div>
      <form onSubmit={submit}>
        <input
          value={question}
          onChange={(event) => setQuestion(event.target.value)}
          placeholder="Ask about your documents"
          aria-label="Question"
          maxLength={1000}
        />
        <button disabled={waiting || !question.trim()}>Ask</button>
      </form>
    </main>
  )
}
