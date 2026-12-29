"use client";

import type { ReactNode } from "react";
import { SWRConfig } from "swr";
import { Toaster } from "sonner";
import { AuthProvider } from "@/lib/auth";
import { fetcher } from "@/lib/api";

export function Providers({ children }: { children: ReactNode }) {
  return (
    <SWRConfig
      value={{
        fetcher,
        revalidateOnFocus: false,
        shouldRetryOnError: false,
        keepPreviousData: true,
      }}
    >
      <AuthProvider>
        {children}
        <Toaster
          position="bottom-right"
          toastOptions={{
            style: {
              background: "#0f1715",
              color: "#ffffff",
              border: "1px solid rgba(255,255,255,0.14)",
              borderRadius: "14px",
              fontFamily: "var(--font-sans)",
              fontSize: "13px",
              backdropFilter: "blur(16px)",
            },
            className: "tijara-toast",
          }}
        />
      </AuthProvider>
    </SWRConfig>
  );
}
