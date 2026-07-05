import assert from 'node:assert/strict'
import test from 'node:test'
import { reactive } from 'vue'
import { createPdfDocumentSource, keepPdfDocumentRaw } from './pdfPreview.js'

test('converts a PDF blob into a PDF.js data source', async () => {
  const bytes = new Uint8Array([0x25, 0x50, 0x44, 0x46])
  const blob = new Blob([bytes], { type: 'application/pdf' })

  const source = await createPdfDocumentSource(blob)

  assert.ok(source.data instanceof Uint8Array)
  assert.deepEqual(Array.from(source.data), Array.from(bytes))
  assert.equal('url' in source, false)
})

test('keeps PDF.js objects out of Vue reactive proxies', () => {
  class PdfLikeObject {
    #pageCount = 1

    getPageCount() {
      return this.#pageCount
    }
  }

  const state = reactive({ doc: null })
  state.doc = keepPdfDocumentRaw(new PdfLikeObject())

  assert.equal(state.doc.getPageCount(), 1)
})
