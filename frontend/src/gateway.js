import { useState, useEffect, useSyncExternalStore } from "react";
let session = JSON.parse(sessionStorage.getItem("bookstore") || "null"),
  refreshing;
const listeners = new Set();
export function save(value) {
  session = value;
  if (value) sessionStorage.setItem("bookstore", JSON.stringify(value));
  else sessionStorage.removeItem("bookstore");
  listeners.forEach((fn) => fn());
}
function subscribe(fn) {
  listeners.add(fn);
  return () => listeners.delete(fn);
}
export const useSession = () => useSyncExternalStore(subscribe, () => session);
async function request(path, method, data, token, extra = {}) {
  const response = await fetch("/api/v1" + path, {
    method,
    headers: {
      ...extra,
      ...(token && { Authorization: "Bearer " + token }),
      ...(data && { "Content-Type": "application/json" }),
    },
    body: JSON.stringify(data),
  });
  const json = await response.json().catch(() => null);
  if (
    !response.ok ||
    json?.success === false ||
    (!json && response.status !== 204)
  ) {
    const fields =
      response.status === 400 && json?.data
        ? Object.values(json.data)
            .filter((v) => typeof v === "string")
            .join(". ")
        : "";
    throw Object.assign(
      new Error(
        fields ||
          json?.message ||
          (response.status === 403
            ? "Không có quyền truy cập. Kiểm tra tài khoản và cấu hình CORS."
            : "") ||
          "Không kết nối được máy chủ. Vui lòng thử lại.",
      ),
      { status: response.status },
    );
  }
  return json?.data;
}
function renew(old) {
  if (!refreshing || refreshing.old !== old) {
    const promise = request("/auth/refresh", "POST", {
      refreshToken: old.refreshToken,
    })
      .then((next) => {
        if (session === old) save(next);
        return next;
      })
      .catch((e) => {
        if (session === old && [400, 401, 403].includes(e.status)) save(null);
        throw e;
      });
    refreshing = { old, promise };
    promise.then(clear, clear);
    function clear() {
      if (refreshing?.old === old) refreshing = null;
    }
  }
  return refreshing.promise;
}
export async function api(path, method = "GET", data, extra = {}) {
  const old = session;
  if (path.startsWith("/auth/") && path != "/auth/logout")
    return request(path, method, data);
  try {
    return await request(path, method, data, old?.accessToken, extra);
  } catch (error) {
    if (!old || error.status !== 401 || path === "/auth/logout") throw error;
    if (old === session) await renew(old);
    if (!session || session.user.id !== old.user.id) throw error;
    return request(path, method, data, session.accessToken, extra);
  }
}
export async function logout() {
  const old = session;
  try {
    if (old)
      await api("/auth/logout", "POST", { refreshToken: old.refreshToken });
  } finally {
    save(null);
  }
}
export function useData(path, version = 0) {
  const [state, set] = useState({});
  const [retry, bump] = useState(0);
  const key = JSON.stringify([path, version, retry]);
  useEffect(() => {
    let current = true;
    if (path)
      api(path).then(
        (data) => {
          if (current) set({ key, data });
        },
        (error) => {
          if (current) set({ key, error });
        },
      );
    return () => {
      current = false;
    };
  }, [key, path]);
  return {
    ...(state.key === key ? state : {}),
    retry: () => bump((n) => n + 1),
  };
}
