import { useCallback, useEffect, useState } from "react";
import { api } from "./api.js";

/** Loads one API path and lets the page reload it after a change. */
export function useLoad(path, initial = []) {
  const [data, setData] = useState(initial);
  const [error, setError] = useState("");

  const reload = useCallback(async () => {
    try {
      setData(await api(path));
      setError("");
    } catch (e) {
      setError(e.message);
    }
  }, [path]);

  useEffect(() => {
    reload();
  }, [reload]);

  return { data, error, reload };
}
