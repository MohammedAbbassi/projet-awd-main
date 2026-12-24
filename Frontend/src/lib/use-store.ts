"use client";

import { useEffect, useState } from "react";
import useSWR from "swr";
import { fetcher } from "./api";
import type { Store } from "./types";

const ACTIVE_STORE_KEY = "tijara.activeStore";

export function useStores() {
  return useSWR<Store[]>("/stores", fetcher, { revalidateOnFocus: false });
}

/** Keeps the selected store consistent across pages, defaulting to the first one. */
export function useActiveStore() {
  const { data, error, isLoading, mutate } = useStores();
  const [id, setId] = useState<number | null>(null);

  useEffect(() => {
    if (!data || data.length === 0) return;
    if (data.some((store) => store.id === id)) return;
    const saved = Number(window.localStorage.getItem(ACTIVE_STORE_KEY));
    const candidate = data.find((store) => store.id === saved) ?? data[0];
    setId(candidate.id);
    window.localStorage.setItem(ACTIVE_STORE_KEY, String(candidate.id));
  }, [data, id]);

  function select(next: number) {
    setId(next);
    window.localStorage.setItem(ACTIVE_STORE_KEY, String(next));
  }

  return {
    stores: data ?? [],
    store: data?.find((store) => store.id === id) ?? data?.[0] ?? null,
    select,
    isLoading,
    error,
    mutate,
  };
}
