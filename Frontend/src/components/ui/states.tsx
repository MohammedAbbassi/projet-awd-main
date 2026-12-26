"use client";

import * as React from "react";
import { TriangleAlert, ArrowLeft, ArrowRight, Inbox, RotateCcw } from "lucide-react";
import { Button } from "./button";
import { cn } from "@/lib/utils";

export function EmptyState({
  title,
  description,
  action,
  icon,
  className,
}: {
  title: string;
  description?: string;
  action?: React.ReactNode;
  icon?: React.ReactNode;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "flex flex-col items-center justify-center gap-4 rounded-2xl border border-dashed border-white/15 px-6 py-16 text-center",
        className,
      )}
    >
      <div className="flex size-12 items-center justify-center rounded-2xl bg-white/[0.06] text-white/55">
        {icon ?? <Inbox className="size-5" strokeWidth={1.6} />}
      </div>
      <div className="space-y-1.5">
        <p className="font-display text-[20px] font-semibold leading-tight text-white">{title}</p>
        {description ? (
          <p className="mx-auto max-w-sm text-[13px] leading-relaxed text-white/55">{description}</p>
        ) : null}
      </div>
      {action}
    </div>
  );
}

export function ErrorState({
  message,
  onRetry,
  className,
}: {
  message: string;
  onRetry?: () => void;
  className?: string;
}) {
  return (
    <div
      role="alert"
      className={cn(
        "flex flex-col gap-4 rounded-2xl border border-red-400/25 bg-red-500/10 px-5 py-4 sm:flex-row sm:items-center sm:justify-between",
        className,
      )}
    >
      <div className="flex items-start gap-3">
        <TriangleAlert className="mt-0.5 size-4 shrink-0 text-red-300" strokeWidth={1.7} />
        <div>
          <p className="text-[13px] font-medium text-white">La requête n&apos;a pas abouti</p>
          <p className="mt-1 text-[12px] leading-relaxed text-white/65">{message}</p>
        </div>
      </div>
      {onRetry ? (
        <Button variant="outline" size="sm" onClick={onRetry}>
          <RotateCcw className="size-3.5" strokeWidth={1.6} />
          Réessayer
        </Button>
      ) : null}
    </div>
  );
}

export function Skeleton({ className }: { className?: string }) {
  return (
    <div
      aria-hidden
      className={cn("animate-pulse rounded-lg bg-white/[0.08]", className)}
    />
  );
}

export function TableSkeleton({ rows = 6, columns = 5 }: { rows?: number; columns?: number }) {
  return (
    <div className="border-t border-white/10" aria-label="Chargement" role="status">
      {Array.from({ length: rows }).map((_, rowIndex) => (
        <div
          key={rowIndex}
          className="grid gap-4 border-b border-white/[0.06] px-4 py-4"
          style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}
        >
          {Array.from({ length: columns }).map((__, columnIndex) => (
            <Skeleton
              key={columnIndex}
              className={cn("h-3.5", columnIndex === 0 ? "w-4/5" : "w-3/5")}
            />
          ))}
        </div>
      ))}
    </div>
  );
}

export function Pagination({
  page,
  totalPages,
  totalElements,
  onPage,
  className,
}: {
  page: number;
  totalPages: number;
  totalElements: number;
  onPage: (page: number) => void;
  className?: string;
}) {
  const safeTotal = Math.max(totalPages, 1);
  return (
    <div
      className={cn(
        "flex flex-wrap items-center justify-between gap-4 border-t border-white/10 px-4 py-3",
        className,
      )}
    >
      <p className="text-[12px] text-white/50">
        {totalElements} entrée{totalElements === 1 ? "" : "s"} · page {page + 1} / {safeTotal}
      </p>
      <div className="flex items-center gap-2">
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPage(page - 1)}
          disabled={page <= 0}
          aria-label="Page précédente"
        >
          <ArrowLeft className="size-3.5" strokeWidth={1.6} />
          Préc.
        </Button>
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPage(page + 1)}
          disabled={page + 1 >= safeTotal}
          aria-label="Page suivante"
        >
          Suiv.
          <ArrowRight className="size-3.5" strokeWidth={1.6} />
        </Button>
      </div>
    </div>
  );
}
