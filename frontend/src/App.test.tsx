import { cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import * as api from './api'
import { App } from './App'

// Replace every function in api.ts with a fake, so no backend is needed.
vi.mock('./api')

const citation = { id: 7, documentId: 1, filename: 'guide.pdf', pageNumber: 2, content: 'Open 9 to 5.' }

beforeEach(() => {
  // jsdom has no scrolling. Like recent Chrome versions, this fake returns a promise.
  Element.prototype.scrollIntoView = () => Promise.resolve() as never
  vi.mocked(api.listDocuments).mockResolvedValue([{ id: 1, filename: 'guide.pdf', chunkCount: 2 }])
  vi.mocked(api.getChunks).mockResolvedValue([
    { id: 6, chunkIndex: 0, pageNumber: 1, content: 'Welcome.' },
    { id: 7, chunkIndex: 1, pageNumber: 2, content: 'Open 9 to 5.' },
  ])
})

afterEach(() => {
  cleanup()
  vi.resetAllMocks()
})

async function askQuestion(question: string) {
  render(<App />)
  await userEvent.type(screen.getByLabelText('Question'), question)
  await userEvent.click(screen.getByRole('button', { name: 'Ask' }))
}

test('clicking a citation highlights only the cited passage', async () => {
  vi.mocked(api.ask).mockResolvedValue({ answered: true, answer: 'From 9 to 5', citations: [citation] })

  await askQuestion('When are you open?')
  expect(await screen.findByText('From 9 to 5')).toBeTruthy()
  await userEvent.click(screen.getByRole('button', { name: '[1] guide.pdf, page 2' }))

  expect((await screen.findByText('Open 9 to 5.')).tagName).toBe('MARK')
  expect(screen.getByText('Welcome.').tagName).toBe('P')
})

test("shows I don't know without citations", async () => {
  vi.mocked(api.ask).mockResolvedValue({ answered: false, answer: "I don't know", citations: [] })

  await askQuestion('Capital of France?')

  expect(await screen.findByText("I don't know")).toBeTruthy()
  expect(screen.queryByRole('button', { name: /^\[1\]/ })).toBeNull()
})

test('shows an error and lets the user ask again', async () => {
  vi.mocked(api.ask).mockRejectedValue(new Error('Over the limit'))

  await askQuestion('Hello?')

  expect((await screen.findByRole('alert')).textContent).toBe('Over the limit')
  await userEvent.type(screen.getByLabelText('Question'), 'Again')
  expect(screen.getByRole('button', { name: 'Ask' }).hasAttribute('disabled')).toBe(false)
})
