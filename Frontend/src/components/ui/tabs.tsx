"use client";

import * as React from "react";
import * as TabsPrimitive from "@radix-ui/react-tabs";
import { cn } from "@/lib/utils";

export const Tabs = TabsPrimitive.Root;

export function TabsList({
  className,
  children,
}: {
  className?: string;
  children: React.ReactNode;
}) {
  return (
    <TabsPrimitive.List
      className={cn(
        "no-scrollbar inline-flex w-fit max-w-full items-center gap-1 overflow-x-auto rounded-full border border-white/12 bg-white/[0.05] p-1 backdrop-blur-md",
        className,
      )}
    >
      {children}
    </TabsPrimitive.List>
  );
}

export function TabsTrigger({
  value,
  children,
  count,
}: {
  value: string;
  children: React.ReactNode;
  count?: number;
}) {
  return (
    <TabsPrimitive.Trigger
      value={value}
      className={cn(
        "group flex items-center gap-2 whitespace-nowrap rounded-full px-4 py-2 text-[12.5px] font-medium text-white/60 transition-all hover:text-white data-[state=active]:bg-white data-[state=active]:text-[#060908] data-[state=active]:shadow-sm",
      )}
    >
      {children}
      {typeof count === "number" ? (
        <span className="num rounded-full bg-white/10 px-1.5 py-0.5 text-[11px] font-medium text-white/75 group-data-[state=active]:bg-[#060908]/10 group-data-[state=active]:text-[#060908]">
          {count}
        </span>
      ) : null}
    </TabsPrimitive.Trigger>
  );
}

export function TabsContent({
  value,
  children,
  className,
}: {
  value: string;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <TabsPrimitive.Content value={value} className={cn("focus:outline-none", className)}>
      {children}
    </TabsPrimitive.Content>
  );
}
