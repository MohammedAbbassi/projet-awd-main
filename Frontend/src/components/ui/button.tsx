"use client";

import * as React from "react";
import { Slot } from "@radix-ui/react-slot";
import { cn } from "@/lib/utils";

type Variant = "solid" | "outline" | "ghost" | "clay" | "danger";
type Size = "sm" | "md" | "lg";

const base =
  "inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-full font-medium transition-all duration-200 disabled:pointer-events-none disabled:opacity-45 active:scale-[0.99] select-none";

const variants: Record<Variant, string> = {
  solid: "bg-white text-[#060908] border border-white hover:bg-[#e8f5f0]",
  outline: "border border-white/25 bg-white/[0.06] text-white hover:border-white/50 hover:bg-white/[0.12]",
  ghost: "text-white/75 hover:bg-white/[0.08] hover:text-white border border-transparent",
  clay: "bg-[#008060] text-white border border-[#008060] hover:bg-[#10b981] hover:border-[#10b981]",
  danger: "border border-red-400/35 bg-red-500/10 text-red-300 hover:bg-red-500 hover:text-white",
};

const sizes: Record<Size, string> = {
  sm: "h-8 px-3.5 text-[12px]",
  md: "h-10 px-4.5 text-[13px]",
  lg: "h-12 px-6 text-[13.5px] font-semibold",
};

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: Size;
  loading?: boolean;
  asChild?: boolean;
}

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(function Button(
  { className, variant = "solid", size = "md", loading, disabled, children, asChild, ...props },
  ref,
) {
  const shared = {
    ref,
    className: cn(base, variants[variant], sizes[size], className),
    "aria-busy": loading || undefined,
    ...props,
  };

  if (asChild) {
    return <Slot {...shared}>{children}</Slot>;
  }

  return (
    <button {...shared} disabled={disabled || loading}>
      {loading ? (
        <span
          aria-hidden
          className="size-3.5 animate-spin rounded-full border-2 border-current border-t-transparent"
        />
      ) : null}
      {children}
    </button>
  );
});

export function IconButton({
  className,
  label,
  children,
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & { label: string }) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className={cn(
        "inline-flex size-8 items-center justify-center rounded-lg border border-transparent text-white/55 transition-colors hover:border-white/15 hover:bg-white/[0.08] hover:text-white",
        className,
      )}
      {...props}
    >
      {children}
    </button>
  );
}
