"use client";

import * as React from "react";
import * as SelectPrimitive from "@radix-ui/react-select";
import { Check, ChevronDown } from "lucide-react";
import { cn } from "@/lib/utils";

export interface SelectOption {
  value: string;
  label: string;
}

export const Select = SelectPrimitive.Root;

export function SelectField({
  value,
  onValueChange,
  options,
  placeholder = "Sélectionner",
  className,
  name,
  disabled,
  "aria-label": ariaLabel,
}: {
  value?: string;
  onValueChange?: (value: string) => void;
  options: SelectOption[];
  placeholder?: string;
  className?: string;
  name?: string;
  disabled?: boolean;
  "aria-label"?: string;
}) {
  return (
    <SelectPrimitive.Root value={value} onValueChange={onValueChange} name={name} disabled={disabled}>
      <SelectPrimitive.Trigger
        aria-label={ariaLabel}
        className={cn(
          "flex h-10 w-full items-center justify-between gap-2 rounded-xl border border-white/15 bg-white/[0.06] px-3.5 text-left text-[13px] text-white transition-colors hover:border-white/30 data-[placeholder]:text-white/40 focus:border-[#34d399] focus:outline-none disabled:opacity-50",
          className,
        )}
      >
        <SelectPrimitive.Value placeholder={placeholder} />
        <SelectPrimitive.Icon>
          <ChevronDown className="size-3.5 text-white/50" strokeWidth={1.7} />
        </SelectPrimitive.Icon>
      </SelectPrimitive.Trigger>
      <SelectPrimitive.Portal>
        <SelectPrimitive.Content
          position="popper"
          sideOffset={6}
          className="app-portal z-[85] max-h-72 min-w-[var(--radix-select-trigger-width)] overflow-hidden rounded-2xl border border-white/15 bg-[#0e1614]/95 text-white shadow-[0_24px_60px_-24px_rgba(0,0,0,0.85)] backdrop-blur-2xl"
        >
          <SelectPrimitive.Viewport className="p-1.5">
            {options.map((option) => (
              <SelectPrimitive.Item
                key={option.value}
                value={option.value}
                className="relative flex cursor-pointer select-none items-center gap-2 rounded-xl px-3 py-2 text-[13px] text-white/85 outline-none data-[highlighted]:bg-white/[0.1] data-[highlighted]:text-white data-[disabled]:opacity-40"
              >
                <SelectPrimitive.ItemText>{option.label}</SelectPrimitive.ItemText>
                <SelectPrimitive.ItemIndicator className="ml-auto">
                  <Check className="size-3.5 text-[#34d399]" strokeWidth={2.2} />
                </SelectPrimitive.ItemIndicator>
              </SelectPrimitive.Item>
            ))}
          </SelectPrimitive.Viewport>
        </SelectPrimitive.Content>
      </SelectPrimitive.Portal>
    </SelectPrimitive.Root>
  );
}
