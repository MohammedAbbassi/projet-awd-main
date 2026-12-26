import * as React from "react";
import { cn } from "@/lib/utils";

export function Field({
  label,
  hint,
  error,
  htmlFor,
  required,
  children,
  className,
}: {
  label: string;
  hint?: string;
  error?: string;
  htmlFor?: string;
  required?: boolean;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <div className={cn("space-y-2", className)}>
      <div className="flex items-baseline justify-between gap-3">
        <label htmlFor={htmlFor} className="text-[12.5px] font-medium text-white/85">
          {label}
          {required ? <span className="ml-1 text-[#34d399]">*</span> : null}
        </label>
        {hint ? <span className="text-[11px] text-white/45">{hint}</span> : null}
      </div>
      {children}
      {error ? (
        <p role="alert" className="text-[12px] text-red-300">
          {error}
        </p>
      ) : null}
    </div>
  );
}

export const Input = React.forwardRef<HTMLInputElement, React.InputHTMLAttributes<HTMLInputElement>>(
  function Input({ className, ...props }, ref) {
    return <input ref={ref} className={cn("app-input h-10 rounded-xl", className)} {...props} />;
  },
);

export const Textarea = React.forwardRef<
  HTMLTextAreaElement,
  React.TextareaHTMLAttributes<HTMLTextAreaElement>
>(function Textarea({ className, ...props }, ref) {
  return <textarea ref={ref} className={cn("app-input min-h-24 resize-y rounded-xl", className)} {...props} />;
});

export function FormError({ message }: { message?: string | null }) {
  if (!message) return null;
  return (
    <div
      role="alert"
      className="rounded-xl border border-red-400/35 bg-red-500/10 px-3.5 py-2.5 text-[12.5px] leading-relaxed text-red-200"
    >
      {message}
    </div>
  );
}
