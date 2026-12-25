'use client';

import React, { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';

export type ToastKind = 'success' | 'error' | 'warning' | 'info';

export interface ToastMessage {
  id: number;
  kind: ToastKind;
  title: string;
  detail?: string;
  validationErrors?: Record<string, string> | null;
}

interface ToastActionsValue {
  show: (
    kind: ToastKind,
    title: string,
    detail?: string,
    validationErrors?: Record<string, string> | null,
    durationMs?: number
  ) => void;
  success: (title: string, detail?: string) => void;
  error: (title: string, detail?: string, validationErrors?: Record<string, string> | null) => void;
  warning: (title: string, detail?: string) => void;
  info: (title: string, detail?: string) => void;
  dismiss: (id: number) => void;
}

const ToastStateContext = createContext<ToastMessage[] | null>(null);
const ToastActionsContext = createContext<ToastActionsValue | null>(null);

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const nextId = useRef(1);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const dismiss = useCallback((id: number) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const show = useCallback(
    (
      kind: ToastKind,
      title: string,
      detail?: string,
      validationErrors?: Record<string, string> | null,
      durationMs = 5500
    ) => {
      const id = nextId.current++;
      setToasts((prev) => [...prev, { id, kind, title, detail, validationErrors }]);
      if (durationMs > 0) {
        setTimeout(() => dismiss(id), durationMs);
      }
    },
    [dismiss]
  );

  const success = useCallback(
    (title: string, detail?: string) => show('success', title, detail, null, 4500),
    [show]
  );
  const error = useCallback(
    (title: string, detail?: string, validationErrors?: Record<string, string> | null) =>
      show('error', title, detail, validationErrors, 7500),
    [show]
  );
  const warning = useCallback(
    (title: string, detail?: string) => show('warning', title, detail, null, 6000),
    [show]
  );
  const info = useCallback(
    (title: string, detail?: string) => show('info', title, detail, null, 4500),
    [show]
  );

  const actions = useMemo<ToastActionsValue>(
    () => ({ show, success, error, warning, info, dismiss }),
    [show, success, error, warning, info, dismiss]
  );

  return (
    <ToastActionsContext.Provider value={actions}>
      <ToastStateContext.Provider value={toasts}>{children}</ToastStateContext.Provider>
    </ToastActionsContext.Provider>
  );
}

export function useToast(): ToastActionsValue {
  const ctx = useContext(ToastActionsContext);
  if (!ctx) {
    throw new Error('useToast doit etre utilise a l interieur de ToastProvider');
  }
  return ctx;
}

export function useToastList(): ToastMessage[] {
  const ctx = useContext(ToastStateContext);
  if (!ctx) {
    throw new Error('useToastList doit etre utilise a l interieur de ToastProvider');
  }
  return ctx;
}
