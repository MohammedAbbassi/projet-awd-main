import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

export function PageHeader({
  eyebrow,
  title,
  description,
  actions,
  meta,
  className,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  actions?: ReactNode;
  meta?: ReactNode;
  className?: string;
}) {
  return (
    <header className={cn("mb-8 border-b border-white/10 pb-6", className)}>
      <div className="flex flex-col gap-5 md:flex-row md:items-end md:justify-between">
        <div className="min-w-0">
          {eyebrow ? (
            <p className="mb-2 text-[11.5px] font-medium uppercase tracking-[0.08em] text-[#6ee7b7]">
              {eyebrow}
            </p>
          ) : null}
          <h1 className="display-lg text-white">{title}</h1>
          {description ? (
            <p className="mt-2.5 max-w-2xl text-[14.5px] leading-relaxed text-white/65">
              {description}
            </p>
          ) : null}
        </div>
        {actions ? <div className="flex shrink-0 flex-wrap items-center gap-2.5">{actions}</div> : null}
      </div>
      {meta ? <div className="mt-6">{meta}</div> : null}
    </header>
  );
}

export function SectionTitle({
  label,
  title,
  action,
  className,
}: {
  label: string;
  title: string;
  action?: ReactNode;
  className?: string;
}) {
  return (
    <div className={cn("mb-4 flex items-end justify-between gap-4", className)}>
      <div>
        <p className="mb-1 text-[11px] font-medium uppercase tracking-[0.08em] text-[#6ee7b7]/80">
          {label}
        </p>
        <h2 className="display-md text-white">{title}</h2>
      </div>
      {action}
    </div>
  );
}
