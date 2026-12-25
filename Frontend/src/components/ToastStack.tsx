'use client';

import React from 'react';
import { useToast, useToastList } from '@/lib/toast-context';

export function ToastStack() {
  const toasts = useToastList();
  const { dismiss } = useToast();

  return (
    <div className="toast-stack" aria-live="polite">
      {toasts.map((toast) => (
        <div key={toast.id} className={`toast toast-${toast.kind}`}>
          <div className="toast-body">
            <div className="toast-title">{toast.title}</div>
            {toast.detail ? <div className="toast-detail">{toast.detail}</div> : null}
            {toast.validationErrors ? (
              <ul className="toast-errors">
                {Object.entries(toast.validationErrors).map(([field, msg]) => (
                  <li key={field}>
                    <strong>{field}:</strong> {msg}
                  </li>
                ))}
              </ul>
            ) : null}
          </div>
          <button
            type="button"
            className="toast-close"
            onClick={() => dismiss(toast.id)}
            aria-label="Fermer"
          >
            &times;
          </button>
        </div>
      ))}
    </div>
  );
}
