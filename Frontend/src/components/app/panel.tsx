import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

export function Panel({
  title,
  label,
  action,
  children,
  className,
  bodyClassName,
}: {
  title?: string;
  label?: string;
  action?: ReactNode;
  children: ReactNode;
  className?: string;
  bodyClassName?: string;
}) {
  return (
    <section
      className={cn(
        "overflow-hidden rounded-2xl border border-white/12 bg-[#0f1715]/70 shadow-[inset_0_1px_0_rgba(255,255,255,0.08),0_20px_50px_-28px_rgba(0,0,0,0.65)] backdrop-blur-xl",
        className,
      )}
    >
      {title || label || action ? (
        <header className="flex items-end justify-between gap-4 border-b border-white/10 px-5 py-4">
          <div>
            {label ? (
              <p className="mb-1 text-[10.5px] font-medium uppercase tracking-[0.08em] text-[#6ee7b7]/80">
                {label}
              </p>
            ) : null}
            {title ? (
              <h2 className="text-[15.5px] font-semibold leading-tight text-white">{title}</h2>
            ) : null}
          </div>
          {action}
        </header>
      ) : null}
      <div className={cn(bodyClassName)}>{children}</div>
    </section>
  );
}

export function TableShell({
  children,
  minWidth = 720,
  className,
}: {
  children: ReactNode;
  minWidth?: number;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "w-full overflow-x-auto rounded-2xl border border-white/10 bg-[#0d1412]/60 backdrop-blur-xl",
        className,
      )}
    >
      <table className="app-table w-full" style={{ minWidth }}>
        {children}
      </table>
    </div>
  );
}

export function Th({ children, className }: { children?: ReactNode; className?: string }) {
  return <th className={className}>{children}</th>;
}

export function Td({ children, className }: { children?: ReactNode; className?: string }) {
  return <td className={className}>{children}</td>;
}

export function Meter({ value, max, className }: { value: number; max: number; className?: string }) {
  const ratio = max <= 0 ? 0 : Math.min(1, value / max);
  return (
    <div className={cn("h-1.5 w-full overflow-hidden rounded-full bg-white/10", className)}>
      <div
        className="h-full rounded-full bg-gradient-to-r from-[#008060] to-[#34d399] transition-[width] duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]"
        style={{ width: `${Math.max(ratio * 100, value > 0 ? 3 : 0)}%` }}
      />
    </div>
  );
}
