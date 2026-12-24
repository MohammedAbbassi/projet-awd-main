import { cn, slaClass, titleCase } from "@/lib/utils";

export function StatusBadge({
  status,
  className,
  dot = true,
}: {
  status: string;
  className?: string;
  dot?: boolean;
}) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full border border-current/20 bg-current/10 px-2.5 py-0.5 text-[11px] font-medium",
        slaClass(status),
        className,
      )}
    >
      {dot ? <span aria-hidden className="size-1.5 rounded-full bg-current" /> : null}
      {titleCase(status)}
    </span>
  );
}

export function Chip({
  children,
  tone = "neutral",
  className,
}: {
  children: React.ReactNode;
  tone?: "neutral" | "clay" | "ink" | "outline";
  className?: string;
}) {
  const tones = {
    neutral: "bg-white/[0.08] text-white/90 border-white/15",
    clay: "bg-[#008060]/25 text-[#6ee7b7] border-[#34d399]/30",
    ink: "bg-white text-[#060908] border-white",
    outline: "bg-transparent text-white/65 border-white/15",
  } as const;
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-medium",
        tones[tone],
        className,
      )}
    >
      {children}
    </span>
  );
}
