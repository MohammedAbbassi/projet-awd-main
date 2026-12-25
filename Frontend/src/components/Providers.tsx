'use client';

import React from 'react';
import { AuthProvider } from '@/lib/auth-context';
import { ToastProvider } from '@/lib/toast-context';
import { ToastStack } from './ToastStack';

export function Providers({ children }: { children: React.ReactNode }) {
  return (
    <ToastProvider>
      <AuthProvider>
        <ToastStack />
        {children}
      </AuthProvider>
    </ToastProvider>
  );
}
