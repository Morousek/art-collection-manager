import { useState, useEffect } from 'react'
import type React from 'react'

export type ToastVariant = 'default' | 'success' | 'error' | 'info'

export interface ToastOptions {
  title?: string
  description: React.ReactNode
  variant?: ToastVariant
  duration?: number
}

interface ToastItem extends ToastOptions {
  id: string
}

type Listener = (toast: ToastItem) => void

const listeners = new Set<Listener>()

export function toast(options: ToastOptions) {
  const item: ToastItem = {
    id: Math.random().toString(36).slice(2),
    variant: 'default',
    duration: 4000,
    ...options,
  }
  listeners.forEach((fn) => fn(item))
}

// Used only by the Toaster component
export function useToastStore() {
  const [toasts, setToasts] = useState<ToastItem[]>([])

  useEffect(() => {
    const listener: Listener = (item) => {
      setToasts((prev) => [...prev, item])
    }
    listeners.add(listener)
    return () => {
      listeners.delete(listener)
    }
  }, [])

  const dismiss = (id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id))
  }

  return { toasts, dismiss }
}
