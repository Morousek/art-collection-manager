export interface ItemDocument {
  id: string
  title: string
  fileName: string
  mimeType: string
  fileSize: number
  note: string | null
  fileUrl: string
  createdAt: string
  updatedAt: string
}
