"use client";

import * as React from "react";
import { cn, formatCompact, formatNumber } from "@/lib/utils";

interface Point {
  label: string;
  value: number;
}

function smoothPath(points: [number, number][]): string {
  if (points.length === 0) return "";
  if (points.length === 1) return `M ${points[0][0]} ${points[0][1]}`;
  let d = `M ${points[0][0]} ${points[0][1]}`;
  for (let i = 0; i < points.length - 1; i += 1) {
    const p0 = points[i - 1] ?? points[i];
    const p1 = points[i];
    const p2 = points[i + 1];
    const p3 = points[i + 2] ?? p2;
    const c1x = p1[0] + (p2[0] - p0[0]) / 6;
    const c1y = p1[1] + (p2[1] - p0[1]) / 6;
    const c2x = p2[0] - (p3[0] - p1[0]) / 6;
    const c2y = p2[1] - (p3[1] - p1[1]) / 6;
    d += ` C ${c1x.toFixed(2)} ${c1y.toFixed(2)}, ${c2x.toFixed(2)} ${c2y.toFixed(2)}, ${p2[0].toFixed(2)} ${p2[1].toFixed(2)}`;
  }
  return d;
}

export function AreaChart({
  data,
  height = 260,
  formatValue = formatCompact,
  className,
  id,
}: {
  data: Point[];
  height?: number;
  formatValue?: (value: number) => string;
  className?: string;
  id: string;
}) {
  const [hover, setHover] = React.useState<number | null>(null);
  const W = 900;
  const H = height;
  const pad = { left: 54, right: 18, top: 22, bottom: 34 };

  const values = data.map((point) => point.value);
  const max = Math.max(...values, 1);
  const plotW = W - pad.left - pad.right;
  const plotH = H - pad.top - pad.bottom;

  const coords: [number, number][] = data.map((point, index) => {
    const x = pad.left + (data.length === 1 ? plotW / 2 : (index / (data.length - 1)) * plotW);
    const y = pad.top + plotH - (point.value / max) * plotH;
    return [x, y];
  });

  const line = smoothPath(coords);
  const area =
    coords.length > 0
      ? `${line} L ${coords[coords.length - 1][0]} ${pad.top + plotH} L ${coords[0][0]} ${pad.top + plotH} Z`
      : "";

  const gridLines = [0, 0.25, 0.5, 0.75, 1];

  function onMove(event: React.MouseEvent<SVGRectElement>) {
    const rect = event.currentTarget.getBoundingClientRect();
    const ratio = (event.clientX - rect.left) / rect.width;
    const x = ratio * plotW;
    const index = data.length <= 1 ? 0 : Math.round((x / plotW) * (data.length - 1));
    setHover(Math.min(Math.max(index, 0), data.length - 1));
  }

  const labelStep = Math.max(1, Math.ceil(data.length / 7));
  const active = hover !== null ? data[hover] : null;

  return (
    <div className={cn("w-full", className)}>
      <svg
        viewBox={`0 0 ${W} ${H}`}
        className="h-auto w-full"
        role="img"
        aria-label={`Série chronologique, ${data.length} points`}
      >
        <defs>
          <linearGradient id={`fill-${id}`} x1="0" x2="0" y1="0" y2="1">
            <stop offset="0%" stopColor="#34d399" stopOpacity="0.32" />
            <stop offset="100%" stopColor="#008060" stopOpacity="0.02" />
          </linearGradient>
        </defs>

        {gridLines.map((ratio) => {
          const y = pad.top + plotH * ratio;
          return (
            <g key={ratio}>
              <line
                x1={pad.left}
                x2={W - pad.right}
                y1={y}
                y2={y}
                stroke="rgba(255,255,255,0.1)"
                strokeWidth="1"
                strokeDasharray={ratio === 1 ? undefined : "2 5"}
              />
              <text
                x={pad.left - 10}
                y={y + 3.5}
                textAnchor="end"
                fill="rgba(255,255,255,0.48)"
                fontSize="10.5"
                fontFamily="var(--font-sans)"
              >
                {formatValue(max * (1 - ratio))}
              </text>
            </g>
          );
        })}

        {area ? <path d={area} fill={`url(#fill-${id})`} /> : null}
        {line ? <path d={line} fill="none" stroke="#34d399" strokeWidth="2.5" strokeLinecap="round" /> : null}

        {coords.map(([x], index) =>
          index % labelStep === 0 || index === coords.length - 1 ? (
            <text
              key={data[index].label + index}
              x={x}
              y={H - 12}
              textAnchor="middle"
              fill="rgba(255,255,255,0.5)"
              fontSize="10.5"
              fontFamily="var(--font-sans)"
            >
              {data[index].label}
            </text>
          ) : null,
        )}

        {hover !== null && coords[hover] ? (
          <g pointerEvents="none">
            <line
              x1={coords[hover][0]}
              x2={coords[hover][0]}
              y1={pad.top}
              y2={pad.top + plotH}
              stroke="#ffffff"
              strokeWidth="1"
              strokeDasharray="3 3"
              opacity="0.3"
            />
            <circle cx={coords[hover][0]} cy={coords[hover][1]} r="4.5" fill="#34d399" stroke="#060908" strokeWidth="2" />
          </g>
        ) : null}

        <rect
          x={pad.left}
          y={pad.top}
          width={plotW}
          height={plotH}
          fill="transparent"
          onMouseMove={onMove}
          onMouseLeave={() => setHover(null)}
        />
      </svg>

      <div className="mt-2 flex h-5 items-center justify-between font-sans text-[12px] tabular-nums text-white/55">
        <span>{active ? active.label : "Survolez la courbe"}</span>
        <span className="num text-white">{active ? formatNumber(active.value) : "—"}</span>
      </div>
    </div>
  );
}

export function BarChart({
  data,
  height = 180,
  formatValue = formatCompact,
  className,
}: {
  data: Point[];
  height?: number;
  formatValue?: (value: number) => string;
  className?: string;
}) {
  const max = Math.max(...data.map((point) => point.value), 1);
  return (
    <div className={cn("w-full", className)}>
      <div className="flex items-end gap-2" style={{ height }}>
        {data.map((point, index) => (
          <div key={point.label + index} className="group relative flex h-full flex-1 flex-col justify-end">
            <div
              className="w-full rounded-t-md bg-gradient-to-t from-[#008060] to-[#34d399] transition-opacity duration-200 group-hover:opacity-100 opacity-85"
              style={{ height: `${Math.max(3, (point.value / max) * 100)}%` }}
            />
            <span className="pointer-events-none absolute -top-7 left-1/2 hidden -translate-x-1/2 whitespace-nowrap rounded-md border border-white/15 bg-[#0e1614] px-2 py-0.5 font-sans text-[11px] tabular-nums text-white shadow-md group-hover:block">
              {formatValue(point.value)}
            </span>
          </div>
        ))}
      </div>
      <div className="mt-2 flex justify-between border-t border-white/10 pt-2 font-sans text-[11px] tabular-nums text-white/55">
        <span>{data[0]?.label ?? "—"}</span>
        <span>{data[data.length - 1]?.label ?? "—"}</span>
      </div>
    </div>
  );
}

export function BarList({
  items,
  formatValue = formatCompact,
  className,
}: {
  items: { label: string; value: number; hint?: string }[];
  formatValue?: (value: number) => string;
  className?: string;
}) {
  const max = Math.max(...items.map((item) => item.value), 1);
  return (
    <ul className={cn("space-y-3.5", className)}>
      {items.map((item) => (
        <li key={item.label}>
          <div className="mb-1.5 flex items-baseline justify-between gap-3">
            <span className="text-[13px] text-white/90">{item.label}</span>
            <span className="num font-sans text-[12px] tabular-nums text-white/65">
              {formatValue(item.value)}
              {item.hint ? <span className="ml-2 text-[10px] text-white/45">{item.hint}</span> : null}
            </span>
          </div>
          <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
            <div
              className="h-full rounded-full bg-gradient-to-r from-[#008060] to-[#34d399] transition-[width] duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]"
              style={{ width: `${Math.max(2, (item.value / max) * 100)}%` }}
            />
          </div>
        </li>
      ))}
    </ul>
  );
}
