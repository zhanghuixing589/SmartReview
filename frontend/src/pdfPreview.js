import { markRaw } from 'vue'

export async function createPdfDocumentSource(blob) {
  return {
    data: new Uint8Array(await blob.arrayBuffer())
  }
}

export function keepPdfDocumentRaw(doc) {
  return markRaw(doc)
}
