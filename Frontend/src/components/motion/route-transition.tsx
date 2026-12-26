"use client";

import { usePathname } from "next/navigation";
import type { ReactNode } from "react";

/** Keys the tree on pathname so each route paints in with the house wipe. */
export function RouteTransition({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  return (
    <div key={pathname} className="page-enter">
      {children}
    </div>
  );
}
