export interface PhotoVariants {
  original: string
  thumb: string
  md: string
  lg: string
}

export interface ItemPhoto {
  id: string
  originalName: string
  contentType: string
  sizeBytes: number
  position: number
  variants: PhotoVariants
}
