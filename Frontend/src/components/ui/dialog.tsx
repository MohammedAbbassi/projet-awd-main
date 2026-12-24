"use client";

import * as React from "react";
import * as DialogPrimitive from "@radix-ui/react-dialog";
import { X } from "lucide-react";
import { cn } from "@/lib/utils";

export const Dialog = DialogPrimitive.Root;
export const DialogTrigger = DialogPrimitive.Trigger;
export const DialogClose = DialogPrimitive.Close;

export function DialogContent({
  className,
  children,
  variant = "center",
  title,
  description,
  ...props
}: React.ComponentPropsWithoutRef<typeof DialogPrimitive.Content> & {
  variant?: "center" | "right";
  title: string;
  description?: string;
}) {
  return (
    <DialogPrimitive.Portal>
      <DialogPrimitive.Overlay className="fixed inset-0 z-[70] bg-black/65 backdrop-blur-sm data-[state=open]:animate-[fadeIn_.2s_ease-out]" />
      <DialogPrimitive.Content
        className={cn(
          "app-portal fixed z-[71] flex flex-col border-white/15 bg-[#0e1614]/95 text-white shadow-[0_40px_120px_-30px_rgba(0,0,0,0.85),inset_0_1px_0_rgba(255,255,255,0.12)] backdrop-blur-2xl focus:outline-none",
          variant === "center" &&
            "left-1/2 top-1/2 max-h-[90dvh] w-[calc(100vw-2rem)] max-w-xl -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-3xl border",
          variant === "right" &&
            "right-0 top-0 h-dvh w-full max-w-md overflow-y-auto border-l",
          className,
        )}
        {...props}
      >
        <div className="flex items-start justify-between gap-6 border-b border-white/10 px-6 py-5">
          <div>
            <DialogPrimitive.Title className="font-display text-[22px] font-semibold leading-tight text-white">
              {title}
            </DialogPrimitive.Title>
            {description ? (
              <DialogPrimitive.Description className="mt-1.5 text-[13px] leading-relaxed text-white/60">
                {description}
              </DialogPrimitive.Description>
            ) : null}
          </div>
          <DialogPrimitive.Close
            aria-label="Fermer"
            className="-mr-1 -mt-1 flex size-8 shrink-0 items-center justify-center rounded-full border border-white/12 bg-white/[0.05] text-white/65 transition-colors hover:bg-white/[0.12] hover:text-white"
          >
            <X className="size-4" strokeWidth={1.7} />
          </DialogPrimitive.Close>
        </div>
        <div className="px-6 py-6">{children}</div>
      </DialogPrimitive.Content>
    </DialogPrimitive.Portal>
  );
}

export function DialogFooter({ children }: { children: React.ReactNode }) {
  return (
    <div className="mt-7 flex flex-wrap items-center justify-end gap-3 border-t border-white/10 pt-5">
      {children}
    </div>
  );
}
