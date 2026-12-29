"use client";

import * as React from "react";
import { cn } from "@/lib/utils";

/**
 * Magnetic wrapper. Uses a transform on the inner span so layout never shifts.
 * Disabled for coarse pointers and reduced-motion users.
 */
export function Magnetic({
  children,
  className,
  strength = 7,
}: {
  children: React.ReactNode;
  className?: string;
  strength?: number;
}) {
  const hostRef = React.useRef<HTMLSpanElement>(null);
  const innerRef = React.useRef<HTMLSpanElement>(null);
  const [enabled, setEnabled] = React.useState(false);

  React.useEffect(() => {
    const fine = window.matchMedia("(pointer: fine)").matches;
    const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    setEnabled(fine && !reduce);
  }, []);

  function onMove(event: React.PointerEvent<HTMLSpanElement>) {
    if (!enabled || !hostRef.current || !innerRef.current) return;
    const rect = hostRef.current.getBoundingClientRect();
    const x = (event.clientX - rect.left) / rect.width - 0.5;
    const y = (event.clientY - rect.top) / rect.height - 0.5;
    innerRef.current.style.transform = `translate3d(${(x * strength).toFixed(2)}px, ${(
      y * strength
    ).toFixed(2)}px, 0)`;
  }

  function onLeave() {
    if (!innerRef.current) return;
    innerRef.current.style.transform = "translate3d(0, 0, 0)";
  }

  return (
    <span
      ref={hostRef}
      onPointerMove={onMove}
      onPointerLeave={onLeave}
      className={cn("inline-block", className)}
    >
      <span
        ref={innerRef}
        className="inline-block transition-transform duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] will-change-transform"
      >
        {children}
      </span>
    </span>
  );
}
