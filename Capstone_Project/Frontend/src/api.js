import { DEMO } from "./demo.js";

// Every call goes through the API gateway (/api). The JWT is added to each request.
export const session = {
  get: () => JSON.parse(sessionStorage.getItem("bank-user") || "null"),
  set: (user) => sessionStorage.setItem("bank-user", JSON.stringify(user)),
  clear: () => sessionStorage.removeItem("bank-user"),
};

export async function api(path, { method = "GET", body } = {}) {
  const user = session.get();
  if (DEMO) return (await import("./demoApi.js")).demoApi(path, { method, body }, user);
  const response = await fetch("/api" + path, {
    method,
    headers: {
      ...(body && { "Content-Type": "application/json" }),
      ...(user && { Authorization: "Bearer " + user.token }),
    },
    body: body && JSON.stringify(body),
  });
  if (response.status === 401 && user) {
    session.clear(); // token expired
    window.location.assign("/login");
  }
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    // a proxy or gateway error page is not JSON
  }
  if (!response.ok) throw new Error(data?.message || "Request failed (" + response.status + ")");
  return data;
}

export const rupees = (amount) =>
  new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" }).format(amount ?? 0);

export const when = (time) => new Date(time).toLocaleString("en-IN");
